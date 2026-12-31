package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.network.PacketRegistration;
import io.github.realyusufismail.yusufcore.network.Packets;
import net.fabricmc.fabric.impl.networking.RegistrationPayload;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.level.ServerPlayer;

/** A Fabric client announces the packets it can receive with minecraft:register. */
public class FabricTestClient implements TestClient {
    @Override
    public void installPackets(ServerPlayer player) {
        player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(new RegistrationPayload(
                RegistrationPayload.REGISTER,
                Packets.registered().stream()
                        .filter(registration -> !registration.toServer())
                        .map((PacketRegistration<?> registration) -> registration.type().id())
                        .toList())));
    }
}
