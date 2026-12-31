package io.github.realyusufismail.yusufcore.mixin.client;

import io.github.realyusufismail.yusufcore.client.light.LightRendering;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class LevelRendererMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void yusufcore$moveLights(DeltaTracker deltaTracker, boolean renderBlockOutline, Camera camera,
                                      GameRenderer gameRenderer, LightTexture lightTexture,
                                      Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        LightRendering.frame((LevelRenderer) (Object) this, camera);
    }

    // every loader draws this layer once a frame, after the solid blocks and entities
    @Inject(method = "renderSectionLayer", at = @At("HEAD"))
    private void yusufcore$colourLights(RenderType type, double x, double y, double z,
                                        Matrix4f frustumMatrix, Matrix4f projectionMatrix, CallbackInfo ci) {
        if (type == RenderType.translucent()) {
            LightRendering.tint(x, y, z, frustumMatrix, projectionMatrix);
        }
    }

    @ModifyVariable(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;"
            + "Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)I",
            at = @At("STORE"), ordinal = 1)
    private static int yusufcore$addLight(int blockLight, BlockAndTintGetter level, BlockState state,
                                          BlockPos pos) {
        return LightRendering.blockLight(blockLight, pos);
    }

    @Inject(method = "blockChanged", at = @At("HEAD"))
    private void yusufcore$spreadLightAgain(BlockGetter changed, BlockPos pos, BlockState oldState,
                                            BlockState newState, int flags, CallbackInfo ci) {
        LightRendering.blockChanged(changed, pos);
    }

    @Inject(method = "onChunkLoaded", at = @At("HEAD"))
    private void yusufcore$spreadLightIntoChunk(ChunkPos pos, CallbackInfo ci) {
        LightRendering.chunkChanged(level, pos);
    }

    @Inject(method = "allChanged", at = @At("HEAD"))
    private void yusufcore$rebuildLights(CallbackInfo ci) {
        LightRendering.rebuild();
    }

    @Inject(method = "setLevel", at = @At("HEAD"))
    private void yusufcore$leaveLevel(ClientLevel newLevel, CallbackInfo ci) {
        LightRendering.levelChanged();
    }
}
