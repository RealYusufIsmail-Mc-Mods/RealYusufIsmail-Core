package io.github.realyusufismail.yusufcore.network;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

final class FabricClientSender {
    private FabricClientSender() {
    }

    static boolean send(CustomPacketPayload payload) {
        if (Minecraft.getInstance().getConnection() == null || !ClientPlayNetworking.canSend(payload.type())) {
            return false;
        }
        ClientPlayNetworking.send(payload);
        return true;
    }
}
