package io.github.realyusufismail.yusufcore.player;

import io.github.realyusufismail.yusufcore.YusufCore;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** The core's own packet: one value of one player. */
public record SyncDataPayload(UUID player, ResourceLocation data, byte[] value) implements CustomPacketPayload {
    public static final Type<SyncDataPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YusufCore.MOD_ID, "player_data"));
    public static final StreamCodec<FriendlyByteBuf, SyncDataPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, SyncDataPayload::player,
            ResourceLocation.STREAM_CODEC, SyncDataPayload::data,
            ByteBufCodecs.BYTE_ARRAY, SyncDataPayload::value,
            SyncDataPayload::new);

    @Override
    public Type<SyncDataPayload> type() {
        return TYPE;
    }
}
