package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.network.ForgeNetworking;
import io.github.realyusufismail.yusufcore.network.PacketRegistration;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ForgePayload;

import java.nio.charset.StandardCharsets;

/**
 * A Forge client announces its channels with minecraft:register, and Forge carries each payload in a
 * {@code ForgePayload}.
 */
public class ForgeTestClient implements TestClient {
    @Override
    public void installPackets(ServerPlayer player) {
        FriendlyByteBuf names = new FriendlyByteBuf(Unpooled.buffer());
        for (PacketRegistration<?> registration : Packets.registered()) {
            ResourceLocation id = registration.type().id();
            for (ResourceLocation name : new ResourceLocation[] {id, ForgeNetworking.channelName(id)}) {
                names.writeBytes(name.toString().getBytes(StandardCharsets.UTF_8));
                names.writeByte(0);
            }
        }
        player.connection.handleCustomPayload(new ServerboundCustomPayloadPacket(
                ForgePayload.create(ResourceLocation.withDefaultNamespace("register"), names)));
    }

    @Override
    public CustomPacketPayload wrap(CustomPacketPayload payload, RegistryAccess registries) {
        RegistryFriendlyByteBuf data = TestClient.buffer(registries);
        encode(registration(payload.type().id()), data, payload);
        return ForgePayload.create(payload.type().id(), data);
    }

    @Override
    public CustomPacketPayload unwrap(CustomPacketPayload wire, RegistryAccess registries) {
        ForgePayload forge = (ForgePayload) wire;
        return registration(forge.id()).codec().decode((RegistryFriendlyByteBuf) forge.data());
    }

    private static PacketRegistration<?> registration(ResourceLocation id) {
        return Packets.registered().stream()
                .filter(registration -> registration.type().id().equals(id))
                .findFirst()
                .orElseThrow();
    }

    @SuppressWarnings("unchecked")
    private static <T extends CustomPacketPayload> void encode(PacketRegistration<T> registration,
            RegistryFriendlyByteBuf buf, CustomPacketPayload payload) {
        registration.codec().encode(buf, (T) payload);
    }
}
