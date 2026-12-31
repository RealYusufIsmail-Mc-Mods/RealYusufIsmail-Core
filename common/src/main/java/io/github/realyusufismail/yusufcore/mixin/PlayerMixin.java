package io.github.realyusufismail.yusufcore.mixin;

import io.github.realyusufismail.yusufcore.player.PlayerData;
import io.github.realyusufismail.yusufcore.player.PlayerDataHolder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public class PlayerMixin implements PlayerDataHolder {
    @Unique
    private final PlayerData yusufcore$playerData = new PlayerData();

    @Override
    public PlayerData yusufcore$playerData() {
        return yusufcore$playerData;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void yusufcore$save(CompoundTag tag, CallbackInfo ci) {
        yusufcore$playerData.save(tag, (Player) (Object) this);
    }

    // At the head, so a mod converting an old save at the tail can set values that stay.
    @Inject(method = "readAdditionalSaveData", at = @At("HEAD"))
    private void yusufcore$load(CompoundTag tag, CallbackInfo ci) {
        yusufcore$playerData.load(tag, (Player) (Object) this);
    }
}
