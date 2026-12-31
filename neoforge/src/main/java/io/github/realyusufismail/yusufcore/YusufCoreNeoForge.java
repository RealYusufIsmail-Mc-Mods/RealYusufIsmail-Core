package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.github.realyusufismail.yusufcore.network.NeoForgeNetworking;
import io.github.realyusufismail.yusufcore.player.PlayerSync;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@Mod(YusufCore.MOD_ID)
public class YusufCoreNeoForge {
    public YusufCoreNeoForge(IEventBus modBus) {
        YusufCore.init();
        // Every mod has been constructed by the time payloads are registered.
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            YusufCore.finishLoading();
            NeoForgeNetworking.register(event);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> PlayerSync.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                PlayerSync.playerLeft((ServerPlayer) event.getEntity()));
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
                DataLoaders.registered().values().forEach(event::addListener));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                Cooldowns.forgetPlayer(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Cooldowns.forgetEveryone());
    }
}
