package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.player.ClientPlayerData;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;

/** Loaded on the client only. */
final class YusufCoreForgeClient {
    private YusufCoreForgeClient() {
    }

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientPlayerData.clear());
    }
}
