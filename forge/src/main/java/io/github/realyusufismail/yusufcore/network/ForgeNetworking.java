package io.github.realyusufismail.yusufcore.network;

import io.github.realyusufismail.yusufcore.YusufCore;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Each packet has an optional payload channel of its own. It travels under its own id, with no message
 * number, so which other mods or versions are installed cannot change how it is read.
 */
public class ForgeNetworking implements NetworkPlatform {
    private static final Map<ResourceLocation, Channel<CustomPacketPayload>> CHANNELS = new ConcurrentHashMap<>();

    /** Builds a channel for every mod's packets. Forge allows this only while loading. */
    public static void register() {
        Packets.registered().forEach(registration ->
                CHANNELS.put(registration.type().id(), build(registration)));
    }

    /** The channel's own name. Not the packet's id, which the channel registers as well. */
    public static ResourceLocation channelName(ResourceLocation id) {
        return ResourceLocation.fromNamespaceAndPath(YusufCore.MOD_ID, id.getNamespace() + "/" + id.getPath());
    }

    private static <T extends CustomPacketPayload> Channel<CustomPacketPayload> build(
            PacketRegistration<T> registration) {
        ResourceLocation id = registration.type().id();
        var play = ChannelBuilder
                .named(channelName(id))
                .optional()
                .payloadChannel()
                .play();
        if (registration.toServer()) {
            return play.serverbound()
                    .add(registration.type(), registration.codec(), (payload, context) -> {
                        context.enqueueWork(() -> registration.receive(payload, context.getSender()));
                        context.setPacketHandled(true);
                    })
                    .build();
        }
        return play.clientbound()
                .add(registration.type(), registration.codec(), (payload, context) -> {
                    context.enqueueWork(() -> ClientPackets.receive(payload));
                    context.setPacketHandled(true);
                })
                .build();
    }

    @Override
    public boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        Channel<CustomPacketPayload> channel = CHANNELS.get(type.id());
        // Fake players have a connection that was never opened.
        return channel != null && player.connection != null && player.connection.getConnection().isConnected()
                && channel.isRemotePresent(player.connection.getConnection());
    }

    @Override
    public void send(ServerPlayer player, CustomPacketPayload payload) {
        CHANNELS.get(payload.type().id()).send(payload, PacketDistributor.PLAYER.with(player));
    }

    @Override
    public boolean sendToServer(CustomPacketPayload payload) {
        // In a class of its own, so a server never loads the client classes.
        return ForgeClientSender.send(CHANNELS.get(payload.type().id()), payload);
    }
}
