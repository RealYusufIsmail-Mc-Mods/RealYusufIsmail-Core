package io.github.realyusufismail.yusufcoretest.mixin;

import io.github.realyusufismail.yusufcoretest.YusufCoreTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mod converting the save it wrote before it used the core. The low priority puts this ahead of the
 * core's own mixin at the same point, which is the order that would lose the converted value.
 */
@Mixin(value = Player.class, priority = 500)
public class LegacySaveMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void yusufcoretest$convert(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(YusufCoreTest.LEGACY_COINS)) {
            YusufCoreTest.COINS.set((Player) (Object) this, tag.getInt(YusufCoreTest.LEGACY_COINS));
        }
    }
}
