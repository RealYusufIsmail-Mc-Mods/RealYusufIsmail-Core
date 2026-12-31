package io.github.realyusufismail.yusufcore.player;

import io.github.realyusufismail.yusufcore.YusufCore;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** The core's own packet: a player left the server. */
public record ForgetPlayerPayload(UUID player) implements CustomPacketPayload {
    public static final Type<ForgetPlayerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(YusufCore.MOD_ID, "forget_player"));
    public static final StreamCodec<FriendlyByteBuf, ForgetPlayerPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, ForgetPlayerPayload::player,
            ForgetPlayerPayload::new);

    @Override
    public Type<ForgetPlayerPayload> type() {
        return TYPE;
    }
}
