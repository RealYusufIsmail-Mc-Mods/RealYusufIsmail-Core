package io.github.realyusufismail.yusufcoretest;

import com.mojang.authlib.GameProfile;
import com.mojang.serialization.Codec;
import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.PacketRegistration;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.ForgetPlayerPayload;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import io.github.realyusufismail.yusufcore.player.SyncDataPayload;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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

    /** Fails for a packet that has no example here, so none is left untested. */
    public static void everyPacketCanBeReadBack(GameTestHelper helper) {
        UUID player = UUID.randomUUID();
        Map<ResourceLocation, CustomPacketPayload> examples = Stream.of(new YusufCoreTest.Ping(7),
                        new YusufCoreTest.OtherPing("hello"), new YusufCoreTest.Pong("there"),
                        new SyncDataPayload(player, YusufCoreTest.COINS.id(), new byte[] {1, 2, 3}),
                        new ForgetPlayerPayload(player))
                .collect(Collectors.toMap(example -> example.type().id(), Function.identity()));
        List<PacketRegistration<?>> registered = Packets.registered();
        helper.assertTrue(registered.stream().map(packet -> packet.type().id()).collect(Collectors.toSet())
                .equals(examples.keySet()), "examples for " + examples.keySet() + " but registered " + registered);
        registered.forEach(packet -> readBack(helper, packet, examples.get(packet.type().id())));
    }

    // Compares what is written, because a payload that holds an array never equals its copy.
    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> void readBack(GameTestHelper helper, PacketRegistration<T> packet,
            CustomPacketPayload example) {
        RegistryFriendlyByteBuf sent = buffer(helper);
        packet.codec().encode(sent, (T) example);
        byte[] before = ByteBufUtil.getBytes(sent);
        T received = packet.codec().decode(sent);
        helper.assertTrue(sent.readableBytes() == 0, "bytes left over after reading " + example);
        RegistryFriendlyByteBuf again = buffer(helper);
        packet.codec().encode(again, received);
        helper.assertTrue(Arrays.equals(before, ByteBufUtil.getBytes(again)), example + " was read as " + received);
    }

    private static RegistryFriendlyByteBuf buffer(GameTestHelper helper) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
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
