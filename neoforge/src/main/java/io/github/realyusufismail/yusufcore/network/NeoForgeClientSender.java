package io.github.realyusufismail.yusufcore.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

final class NeoForgeClientSender {
    private NeoForgeClientSender() {
    }

    static boolean send(CustomPacketPayload payload) {
        ClientPacketListener listener = Minecraft.getInstance().getConnection();
        if (listener == null || !listener.hasChannel(payload.type().id())) {
            return false;
        }
        PacketDistributor.sendToServer(payload);
        return true;
    }
}
