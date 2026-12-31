package io.github.realyusufismail.yusufcoretest;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

public class YusufCoreTestFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        YusufCoreTest.init();
        ServerPlayerEvents.COPY_FROM.register((old, player, alive) -> YusufCoreTest.onRespawn(player));
    }
}
