package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = YusufCore.MOD_ID, dist = Dist.CLIENT)
public class YusufCoreNeoForgeClient {
    public YusufCoreNeoForgeClient() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientPlayerData.clear());
    }
}
