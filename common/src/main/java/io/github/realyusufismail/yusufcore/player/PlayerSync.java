package io.github.realyusufismail.yusufcore.player;

import io.github.realyusufismail.yusufcore.YusufCore;
import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * For the core's loader modules: sends changed player data at the end of each server tick. Each client gets
 * a value when it differs from what that client last got, and everything again after it or the player
 * joins, respawns or changes dimension, and when it starts seeing the player.
 */
public final class PlayerSync {
    // A packet to the client holds 1 MiB at most, and Forge drops a player sent more. This leaves room for
    // the player's id and the data's id, which can be 32767 characters.
    private static final int MAX_VALUE_BYTES = 1_000_000;

    private PlayerSync() {
    }

    /** Called by the core's common init. */
    public static void registerPackets() {
        Packets.toClient(SyncDataPayload.TYPE, SyncDataPayload.CODEC);
        Packets.toClient(ForgetPlayerPayload.TYPE, ForgetPlayerPayload.CODEC);
        ClientPackets.handle(SyncDataPayload.TYPE, ClientPlayerData::accept);
        ClientPackets.handle(ForgetPlayerPayload.TYPE, payload -> ClientPlayerData.forget(payload.player()));
    }

    public static void tick(MinecraftServer server) {
        List<PlayerDataType<?>> types = PlayerDataType.synced();
        if (types.isEmpty()) {
            return;
        }
        boolean anyForEveryone = types.stream().anyMatch(PlayerDataType::syncsToEveryone);
        for (ServerPlayer subject : server.getPlayerList().getPlayers()) {
            sync(subject, types, anyForEveryone);
        }
    }

    /** A player left the server, so clients can drop what they have on them. */
    public static void playerLeft(ServerPlayer leaver) {
        ForgetPlayerPayload payload = new ForgetPlayerPayload(leaver.getUUID());
        for (ServerPlayer player : leaver.server.getPlayerList().getPlayers()) {
            if (player != leaver) {
                Packets.sendToPlayer(player, payload);
            }
        }
    }

    private static void sync(ServerPlayer subject, List<PlayerDataType<?>> types, boolean anyForEveryone) {
        PlayerData data = PlayerData.of(subject);
        // By identity: a respawned player is equal to the old one, but its client needs everything again.
        Set<ServerPlayer> watchers = Collections.newSetFromMap(new IdentityHashMap<>());
        watchers.add(subject);
        if (anyForEveryone) {
            watchers.addAll(Packets.trackers(subject));
        }
        data.sent.keySet().retainAll(watchers);

        Map<PlayerDataType<?>, Object> current = new HashMap<>();
        for (PlayerDataType<?> type : types) {
            current.put(type, data.get(type));
        }
        Map<PlayerDataType<?>, SyncDataPayload> payloads = new HashMap<>();
        for (ServerPlayer watcher : watchers) {
            if (!Packets.canSend(watcher, SyncDataPayload.TYPE)) {
                continue;
            }
            Sent sent = data.sent.get(watcher);
            if (sent == null || !sent.stillIn(subject, watcher)) {
                sent = Sent.nothing(subject, watcher);
                data.sent.put(watcher, sent);
            }
            for (PlayerDataType<?> type : types) {
                Object value = current.get(type);
                if ((watcher != subject && !type.syncsToEveryone()) || value.equals(sent.values.get(type))) {
                    continue;
                }
                // Encoded once for all watchers. Null is remembered too, so the error is logged once.
                if (!payloads.containsKey(type)) {
                    payloads.put(type, encode(type, value, subject));
                }
                SyncDataPayload payload = payloads.get(type);
                if (payload != null) {
                    Packets.sendToPlayer(watcher, payload);
                }
                // Recorded even if it was not sent, so it is not tried again until it changes.
                sent.values.put(type, value);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> @Nullable SyncDataPayload encode(PlayerDataType<T> type, Object value, ServerPlayer subject) {
        RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), subject.registryAccess());
        try {
            type.syncCodec().encode(buf, (T) value);
            if (buf.readableBytes() > MAX_VALUE_BYTES) {
                YusufCore.LOGGER.error("Not sending {} of {}: it is {} bytes and the limit is {}", type.id(),
                        subject.getGameProfile().getName(), buf.readableBytes(), MAX_VALUE_BYTES);
                return null;
            }
            return new SyncDataPayload(subject.getUUID(), type.id(), ByteBufUtil.getBytes(buf));
        } catch (RuntimeException e) {
            YusufCore.LOGGER.error("Could not send {} of {}", type.id(), subject.getGameProfile().getName(), e);
            return null;
        } finally {
            buf.release();
        }
    }

    /** What one client has been sent about one player, and where they both were. */
    record Sent(ResourceKey<Level> subjectLevel, ResourceKey<Level> watcherLevel,
            Map<PlayerDataType<?>, Object> values) {
        static Sent nothing(ServerPlayer subject, ServerPlayer watcher) {
            return new Sent(subject.level().dimension(), watcher.level().dimension(), new HashMap<>());
        }

        boolean stillIn(ServerPlayer subject, ServerPlayer watcher) {
            return subjectLevel == subject.level().dimension() && watcherLevel == watcher.level().dimension();
        }
    }
}
