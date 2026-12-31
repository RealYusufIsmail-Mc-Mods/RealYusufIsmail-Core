package io.github.realyusufismail.yusufcore.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;

/**
 * For the core's loader modules: one packet a mod declared.
 *
 * @param serverHandler what runs on the server, or null for a packet that goes to the client
 */
public record PacketRegistration<T extends CustomPacketPayload>(
        CustomPacketPayload.Type<T> type,
        StreamCodec<RegistryFriendlyByteBuf, T> codec,
        @Nullable BiConsumer<T, ServerPlayer> serverHandler) {

    public boolean toServer() {
        return serverHandler != null;
    }

    /** Runs the server handler. Call it on the server thread. */
    public void receive(T payload, ServerPlayer sender) {
        serverHandler.accept(payload, sender);
    }
}
