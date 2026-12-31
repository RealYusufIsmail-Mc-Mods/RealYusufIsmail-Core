package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.network.Packets;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.ChannelAttributes;
import net.neoforged.neoforge.network.registration.NetworkChannel;
import net.neoforged.neoforge.network.registration.NetworkPayloadSetup;

import java.util.Map;
import java.util.stream.Collectors;

/** Sets what a NeoForge client and server agree on while connecting. */
public class NeoForgeTestClient implements TestClient {
    @Override
    public void installPackets(ServerPlayer player) {
        Map<ResourceLocation, NetworkChannel> channels = Packets.registered().stream()
                .map(registration -> new NetworkChannel(registration.type().id(), "1"))
                .collect(Collectors.toMap(NetworkChannel::id, channel -> channel));
        ChannelAttributes.setPayloadSetup(player.connection.getConnection(),
                new NetworkPayloadSetup(Map.of(ConnectionProtocol.PLAY, channels)));
    }
}
