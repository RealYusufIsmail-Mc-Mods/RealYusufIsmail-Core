package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(YusufCore.MOD_ID)
public class YusufCoreNeoForge {
    public YusufCoreNeoForge() {
        YusufCore.init();
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent event) ->
                DataLoaders.registered().values().forEach(event::addListener));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) ->
                Cooldowns.forgetPlayer(event.getEntity().getUUID()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> Cooldowns.forgetEveryone());
    }
}
