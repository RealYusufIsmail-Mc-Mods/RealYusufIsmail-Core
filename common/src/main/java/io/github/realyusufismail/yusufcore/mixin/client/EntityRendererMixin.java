package io.github.realyusufismail.yusufcore.mixin.client;

import io.github.realyusufismail.yusufcore.client.light.LightRendering;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin<T extends Entity> {
    @Unique
    private int yusufcore$light;

    @Inject(method = "getPackedLightCoords", at = @At("HEAD"))
    private void yusufcore$findLight(T entity, float partialTick, CallbackInfoReturnable<Integer> cir) {
        yusufcore$light = LightRendering.entityLight(entity, partialTick);
    }

    @ModifyArg(method = "getPackedLightCoords", index = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
    private int yusufcore$addLight(int blockLight) {
        return Math.max(blockLight, yusufcore$light);
    }
}
