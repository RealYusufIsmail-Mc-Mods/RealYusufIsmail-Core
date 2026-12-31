package io.github.realyusufismail.yusufcore.mixin;

import io.github.realyusufismail.yusufcore.player.PlayerData;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
    // Respawn makes a new player. keepEverything is true when coming back from the End. At the head, because
    // loaders tell mods about the copy inside this method and what a mod sets then must stay.
    @Inject(method = "restoreFrom", at = @At("HEAD"))
    private void yusufcore$copyPlayerData(ServerPlayer old, boolean keepEverything, CallbackInfo ci) {
        PlayerData.of((ServerPlayer) (Object) this).copyFrom(PlayerData.of(old), keepEverything);
    }
}
