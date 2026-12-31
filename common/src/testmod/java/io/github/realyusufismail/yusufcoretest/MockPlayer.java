package io.github.realyusufismail.yusufcoretest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * A player who really joins the server, over a connection that records what the server sends. This is
 * what {@code makeMockServerPlayerInLevel} does, done here to keep hold of the connection.
 */
final class MockPlayer {
    private final MinecraftServer server;
    private final TestClient client;
    private final RecordingConnection connection = new RecordingConnection();
    ServerPlayer player;

    private MockPlayer(GameTestHelper helper, UUID uuid, TestClient client) {
        this.server = helper.getLevel().getServer();
        this.client = client;
        CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(uuid, "core-test"), false);
        player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(), cookie.clientInformation());
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
    }

    /** A player whose client has the mods. */
    static MockPlayer join(GameTestHelper helper, TestClient client) {
        return join(helper, client, UUID.randomUUID());
    }

    static MockPlayer join(GameTestHelper helper, TestClient client, UUID uuid) {
        MockPlayer mock = new MockPlayer(helper, uuid, client);
        client.installPackets(mock.player);
        return mock;
    }

    /** A player on a vanilla client. */
    static MockPlayer joinWithoutMods(GameTestHelper helper, TestClient client) {
        return new MockPlayer(helper, UUID.randomUUID(), client);
    }

    void leave() {
        connection.disconnect(Component.literal("test over"));
        connection.handleDisconnection();
    }

    /** Respawns as the server does: after death, or with {@code alive} on the way back from the End. */
    void respawn(boolean alive) {
        player = server.getPlayerList().respawn(player, alive,
                alive ? Entity.RemovalReason.CHANGED_DIMENSION : Entity.RemovalReason.KILLED);
        player.connection.player = player;
    }

    boolean isStillConnected() {
        return connection.isConnected() && server.getPlayerList().getPlayer(player.getUUID()) == player;
    }

    void send(CustomPacketPayload payload) {
        client.send(player, payload);
    }

    /** Every payload of the core or the test mods sent since the last {@link #forgetPackets}. */
    List<CustomPacketPayload> received() {
        return List.copyOf(connection.packets).stream()
                .map(packet -> packet instanceof ClientboundCustomPayloadPacket custom
                        && custom.payload().type().id().getNamespace().startsWith("yusufcore")
                        ? client.read(custom, player.registryAccess()) : null)
                .filter(Objects::nonNull)
                .toList();
    }

    <T> List<T> received(Class<T> type) {
        return received().stream().filter(type::isInstance).map(type::cast).toList();
    }

    void forgetPackets() {
        connection.packets.clear();
    }

    private static final class RecordingConnection extends Connection {
        private final List<Packet<?>> packets = new ArrayList<>();

        private RecordingConnection() {
            super(PacketFlow.SERVERBOUND);
        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener listener, boolean flush) {
            packets.add(packet);
            super.send(packet, listener, flush);
        }
    }
}
