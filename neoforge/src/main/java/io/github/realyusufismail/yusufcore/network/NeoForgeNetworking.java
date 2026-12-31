package io.github.realyusufismail.yusufcore.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class NeoForgeNetworking implements NetworkPlatform {
    private static final String VERSION = "1";

    /** Registers every mod's packets as optional, so a client without them can join. */
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(VERSION).optional();
        Packets.registered().forEach(registration -> register(registrar, registration));
    }

    // NeoForge runs both kinds of handler on the main thread.
    private static <T extends CustomPacketPayload> void register(PayloadRegistrar registrar,
            PacketRegistration<T> registration) {
        if (registration.toServer()) {
            registrar.playToServer(registration.type(), registration.codec(),
                    (payload, context) -> registration.receive(payload, (ServerPlayer) context.player()));
        } else {
            registrar.playToClient(registration.type(), registration.codec(),
                    (payload, context) -> ClientPackets.receive(payload));
        }
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        // Fake players have a connection that was never opened.
        return player.connection != null && player.connection.getConnection().isConnected()
                && player.connection.hasChannel(type.id());
    }

    @Override
    public void send(ServerPlayer player, CustomPacketPayload payload) {
        PacketDistributor.sendToPlayer(player, payload);
    }

    @Override
    public boolean sendToServer(CustomPacketPayload payload) {
        // In a class of its own, so a server never loads the client classes.
        return NeoForgeClientSender.send(payload);
    }
}
