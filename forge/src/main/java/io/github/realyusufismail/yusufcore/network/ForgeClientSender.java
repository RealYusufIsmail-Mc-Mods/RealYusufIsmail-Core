package io.github.realyusufismail.yusufcore.network;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.PacketDistributor;

final class ForgeClientSender {
    private ForgeClientSender() {
    }

    static boolean send(Channel<CustomPacketPayload> channel, CustomPacketPayload payload) {
        ClientPacketListener listener = Minecraft.getInstance().getConnection();
        if (channel == null || listener == null || !channel.isRemotePresent(listener.getConnection())) {
            return false;
        }
        channel.send(payload, PacketDistributor.SERVER.noArg());
        return true;
    }
}
