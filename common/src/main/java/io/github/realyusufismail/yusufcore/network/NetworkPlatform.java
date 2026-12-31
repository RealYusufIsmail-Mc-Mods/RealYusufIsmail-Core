package io.github.realyusufismail.yusufcore.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** For the core's loader modules: how each loader sends. Mods use {@link Packets}. */
public interface NetworkPlatform {
    /** False if the player has no connection or their client cannot receive this packet. */
    boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type);

    /** Only called after {@link #canSend} said yes. */
    void send(ServerPlayer player, CustomPacketPayload payload);

    /** Client only. False if not connected, or the server cannot receive this packet. */
    boolean sendToServer(CustomPacketPayload payload);
}
