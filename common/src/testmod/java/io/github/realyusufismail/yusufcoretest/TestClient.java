package io.github.realyusufismail.yusufcoretest;

import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Stands in for the client of a mock player. Each loader says how a client tells the server it has the
 * mods; the rest goes through the loader's own packet codecs, as it would over the network.
 */
public interface TestClient {
    /** Tells the server this player's client has every packet. */
    void installPackets(ServerPlayer player);

    /** What goes on the wire for a payload a client sends. */
    default CustomPacketPayload wrap(CustomPacketPayload payload, RegistryAccess registries) {
        return payload;
    }

    /** What a client reads from a payload off the wire. */
    default CustomPacketPayload unwrap(CustomPacketPayload wire, RegistryAccess registries) {
        return wire;
    }

    default void send(ServerPlayer from, CustomPacketPayload payload) {
        RegistryFriendlyByteBuf buf = buffer(from.registryAccess());
        ServerboundCustomPayloadPacket.STREAM_CODEC.encode(buf,
                new ServerboundCustomPayloadPacket(wrap(payload, from.registryAccess())));
        from.connection.handleCustomPayload(ServerboundCustomPayloadPacket.STREAM_CODEC.decode(buf));
    }

    default CustomPacketPayload read(ClientboundCustomPayloadPacket packet, RegistryAccess registries) {
        RegistryFriendlyByteBuf buf = buffer(registries);
        ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.encode(buf, packet);
        return unwrap(ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC.decode(buf).payload(), registries);
    }

    static RegistryFriendlyByteBuf buffer(RegistryAccess registries) {
        return new RegistryFriendlyByteBuf(Unpooled.buffer(), registries);
    }
}
