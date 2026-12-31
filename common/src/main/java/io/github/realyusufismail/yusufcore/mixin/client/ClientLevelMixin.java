package io.github.realyusufismail.yusufcore.mixin.client;

import io.github.realyusufismail.yusufcore.client.light.LightRendering;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ClientLevelMixin {
    @Inject(method = "unload", at = @At("TAIL"))
    private void yusufcore$takeLightOutOfChunk(LevelChunk chunk, CallbackInfo ci) {
        LightRendering.chunkChanged((ClientLevel) (Object) this, chunk.getPos());
    }
}
