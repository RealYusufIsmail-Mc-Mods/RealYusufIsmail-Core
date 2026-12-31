package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.PacketRegistration;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public class YusufCoreFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Packets.onRegister(registration -> {
            if (!registration.toServer()) {
                receive(registration);
            }
        });
        // INIT is on the main thread, before this connection can handle any play packet.
        ClientPlayConnectionEvents.INIT.register((handler, client) -> ClientPlayerData.clear());
        // Cleared here and not on the main thread: Minecraft drops its waiting tasks as it disconnects.
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPlayerData.clear());
        // A client on a remote server never fires SERVER_STARTING.
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> YusufCore.finishLoading());
    }

    private static <T extends CustomPacketPayload> void receive(PacketRegistration<T> registration) {
        ClientPlayNetworking.registerGlobalReceiver(registration.type(),
                (payload, context) -> ClientPackets.receive(payload));
    }
}
