package io.github.realyusufismail.yusufcore.network;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class FabricNetworking implements NetworkPlatform {
    /** Tells Fabric about a packet, on both sides. */
    public static <T extends CustomPacketPayload> void register(PacketRegistration<T> registration) {
        if (registration.toServer()) {
            PayloadTypeRegistry.playC2S().register(registration.type(), registration.codec());
            ServerPlayNetworking.registerGlobalReceiver(registration.type(),
                    (payload, context) -> registration.receive(payload, context.player()));
        } else {
            PayloadTypeRegistry.playS2C().register(registration.type(), registration.codec());
        }
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return player.connection != null && ServerPlayNetworking.canSend(player, type);
    }

    @Override
    public void send(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    @Override
    public boolean sendToServer(CustomPacketPayload payload) {
        // In a class of its own, so a server never loads the client classes.
        return FabricClientSender.send(payload);
    }
}
