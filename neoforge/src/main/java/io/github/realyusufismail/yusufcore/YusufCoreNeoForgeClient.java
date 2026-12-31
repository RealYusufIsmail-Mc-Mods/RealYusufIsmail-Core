package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = YusufCore.MOD_ID, dist = Dist.CLIENT)
public class YusufCoreNeoForgeClient {
    public YusufCoreNeoForgeClient() {
        // Logging in is on the main thread, before any packet the server sends after its login packet.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> ClientPlayerData.clear());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientPlayerData.clear());
    }
}
