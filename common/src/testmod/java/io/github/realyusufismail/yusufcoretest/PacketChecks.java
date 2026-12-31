package io.github.realyusufismail.yusufcoretest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Packet checks every loader runs. */
public final class PacketChecks {
    private record Late() implements CustomPacketPayload {
        static final Type<Late> TYPE = new Type<>(YusufCoreTest.id("late"));

        @Override
        public Type<Late> type() {
            return TYPE;
        }
    }

    private PacketChecks() {
    }

    public static void registeringTwiceOrLateThrows(GameTestHelper helper) {
        StreamCodec<RegistryFriendlyByteBuf, Late> codec = StreamCodec.unit(new Late());
        expect(helper, "already registered", () ->
                Packets.toServer(YusufCoreTest.Ping.TYPE, YusufCoreTest.Ping.CODEC, (ping, player) -> {
                }));
        expect(helper, "already registered", () ->
                Packets.toClient(YusufCoreTest.Ping.TYPE, YusufCoreTest.Ping.CODEC));
        expect(helper, "already has a client handler", () ->
                ClientPackets.handle(YusufCoreTest.Pong.TYPE, pong -> {
                }));
        expect(helper, "too late", () -> Packets.toClient(Late.TYPE, codec));
        expect(helper, "too late", () -> Packets.toServer(Late.TYPE, codec, (late, player) -> {
        }));
        expect(helper, "already registered", () -> PlayerDataType
                .builder(YusufCoreTest.COINS.id(), Codec.INT, () -> 0)
                .register());
        expect(helper, "too late", () -> PlayerDataType
                .builder(YusufCoreTest.id("late"), Codec.INT, () -> 0)
                .register());

        ServerPlayer nobody = unconnected(helper);
        expect(helper, "Packets.toClient", () -> Packets.sendToPlayer(nobody, new YusufCoreTest.Ping(1)));
        expect(helper, "Packets.toClient", () -> Packets.sendToPlayer(nobody, new Late()));
        expect(helper, "Packets.toServer", () -> Packets.sendToServer(new YusufCoreTest.Pong("wrong way")));
    }

    /** Both mods' serverbound packets arrive through the loader, with the sender. */
    public static void serverboundPacketsReachTheirHandlers(GameTestHelper helper, TestClient client) {
        MockPlayer player = MockPlayer.join(helper, client);
        UUID uuid = player.player.getUUID();
        player.send(new YusufCoreTest.Ping(7));
        player.send(new YusufCoreTest.OtherPing("hello"));
        helper.succeedWhen(() -> {
            List<String> got = YusufCoreTest.SERVER_RECEIVED.stream()
                    .filter(entry -> entry.getKey().equals(uuid))
                    .map(Map.Entry::getValue)
                    .toList();
            helper.assertTrue(got.equals(List.of("ping 7", "other hello")), "the server handlers got " + got);
            player.leave();
        });
    }

    public static void clientboundPacketsOnlyReachClientsThatHaveThem(GameTestHelper helper, TestClient client) {
        MockPlayer modded = MockPlayer.join(helper, client);
        MockPlayer vanilla = MockPlayer.joinWithoutMods(helper, client);
        YusufCoreTest.Pong pong = new YusufCoreTest.Pong("to " + modded.player.getUUID());

        helper.assertTrue(Packets.sendToPlayer(modded.player, pong), "sending to a modded client said no");
        List<YusufCoreTest.Pong> got = modded.received(YusufCoreTest.Pong.class);
        helper.assertTrue(got.equals(List.of(pong)), "the modded client got " + got);
        ClientPackets.receive(got.getFirst());
        helper.assertTrue(YusufCoreTest.CLIENT_RECEIVED.contains(pong), "the client handler did not run");

        helper.assertFalse(Packets.sendToPlayer(vanilla.player, pong), "sending to a vanilla client said yes");
        Packets.sendToTracking(vanilla.player, pong);
        helper.assertTrue(vanilla.received(YusufCoreTest.Pong.class).isEmpty(), "a vanilla client was sent it");
        helper.assertTrue(vanilla.isStillConnected(), "the vanilla client was disconnected");

        ServerPlayer nobody = unconnected(helper);
        helper.assertFalse(Packets.sendToPlayer(nobody, pong), "a player with no connection was sent it");
        YusufCoreTest.COINS.set(nobody, 3);
        helper.assertTrue(YusufCoreTest.COINS.get(nobody) == 3, "data of an unconnected player");
        nobody.saveWithoutId(new CompoundTag());

        modded.leave();
        vanilla.leave();
    }

    static ServerPlayer unconnected(GameTestHelper helper) {
        return new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "nobody"), ClientInformation.createDefault());
    }

    private static void expect(GameTestHelper helper, String message, Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            helper.assertTrue(expected.getMessage().contains(message),
                    "expected '" + message + "' in: " + expected.getMessage());
            return;
        }
        helper.fail("expected an IllegalStateException saying '" + message + "'");
    }
}
