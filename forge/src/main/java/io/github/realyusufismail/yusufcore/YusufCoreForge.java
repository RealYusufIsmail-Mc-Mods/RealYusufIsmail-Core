package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.github.realyusufismail.yusufcore.network.ForgeNetworking;
import io.github.realyusufismail.yusufcore.player.PlayerSync;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

@Mod(YusufCore.MOD_ID)
public class YusufCoreForge {
    public YusufCoreForge(FMLJavaModLoadingContext context) {
        YusufCore.init();
        // Every mod has been constructed by now, and Forge has not yet closed its channel list.
        context.getModEventBus().addListener((FMLLoadCompleteEvent event) -> {
            YusufCore.finishLoading();
            ForgeNetworking.register();
        });
        if (FMLEnvironment.dist == Dist.CLIENT) {
            YusufCoreForgeClient.init();
        }
        MinecraftForge.EVENT_BUS.addListener((TickEvent.ServerTickEvent.Post event) ->
                PlayerSync.tick(event.getServer()));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                PlayerSync.playerLeft((ServerPlayer) event.getEntity()));
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
                DataLoaders.registered().values().forEach(event::addListener));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                Cooldowns.forgetPlayer(event.getEntity().getUUID()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Cooldowns.forgetEveryone());
    }
}
