package io.github.realyusufismail.yusufcore.player;

import io.github.realyusufismail.yusufcore.YusufCore;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * For the core: what the server has told this client, by player id. It is not kept on the entity, so a
 * value can arrive before the player does and survives them respawning. Mods use {@link PlayerDataType#get}.
 */
public final class ClientPlayerData {
    private static final Map<UUID, Map<ResourceLocation, Received>> PLAYERS = new ConcurrentHashMap<>();

    private ClientPlayerData() {
    }

    static void accept(SyncDataPayload payload) {
        // Data of a mod this client does not have is ignored.
        if (PlayerDataType.find(payload.data()) != null) {
            PLAYERS.computeIfAbsent(payload.player(), key -> new ConcurrentHashMap<>())
                    .put(payload.data(), new Received(payload.value()));
        }
    }

    /** The value the server last sent, or the default. */
    @SuppressWarnings("unchecked")
    public static <T> T get(UUID player, PlayerDataType<T> type, RegistryAccess registries) {
        Received received = PLAYERS.getOrDefault(player, Map.of()).get(type.id());
        if (received == null || type.syncCodec() == null) {
            return type.createDefault();
        }
        if (!received.decoded) {
            received.decoded = true;
            RegistryFriendlyByteBuf buf =
                    new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(received.bytes), registries);
            try {
                received.value = type.syncCodec().decode(buf);
            } catch (RuntimeException e) {
                YusufCore.LOGGER.error("Could not read {} of player {} from the server", type.id(), player, e);
            }
        }
        return received.value == null ? type.createDefault() : (T) received.value;
    }

    static void forget(UUID player) {
        PLAYERS.remove(player);
    }

    /** For the core's loader modules: the client is joining or leaving a server. */
    public static void clear() {
        PLAYERS.clear();
    }

    private static final class Received {
        private final byte[] bytes;
        // Decoded when first read, which is when the registries are at hand.
        private boolean decoded;
        private Object value;

        private Received(byte[] bytes) {
            this.bytes = bytes;
        }
    }
}
