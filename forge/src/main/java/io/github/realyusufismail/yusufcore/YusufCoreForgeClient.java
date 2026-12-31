package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;

/** Loaded on the client only. */
final class YusufCoreForgeClient {
    private YusufCoreForgeClient() {
    }

    static void init() {
        // Logging in is on the main thread, before any packet the server sends after its login packet.
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> ClientPlayerData.clear());
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientPlayerData.clear());
    }
}
