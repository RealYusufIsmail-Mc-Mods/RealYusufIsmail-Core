package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

@Mod(YusufCore.MOD_ID)
public class YusufCoreForge {
    public YusufCoreForge() {
        YusufCore.init();
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
                DataLoaders.registered().values().forEach(event::addListener));
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                Cooldowns.forgetPlayer(event.getEntity().getUUID()));
        MinecraftForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Cooldowns.forgetEveryone());
    }
}
