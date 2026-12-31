package io.github.realyusufismail.yusufcore.fabric.mixin.client;

import io.github.realyusufismail.yusufcore.client.light.LightRendering;
import net.fabricmc.fabric.impl.client.indigo.renderer.aocalc.AoCalculator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(AoCalculator.class)
public class AoCalculatorMixin {
    // require 0: this is Fabric's internal class, so a change there should cost this light and not crash the game
    @ModifyVariable(method = "getLightmapCoordinates", at = @At("STORE"), ordinal = 1, remap = false, require = 0)
    private static int yusufcore$addLight(int blockLight, BlockAndTintGetter level, BlockState state,
                                          BlockPos pos) {
        return LightRendering.blockLight(blockLight, pos);
    }
}
