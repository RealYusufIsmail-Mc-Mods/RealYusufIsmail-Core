package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.github.realyusufismail.yusufcore.data.JsonDataLoader;
import io.github.realyusufismail.yusufcore.network.FabricNetworking;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.PlayerSync;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

public class YusufCoreFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        YusufCore.init();
        // Other mods may initialise before or after the core, so this takes both.
        DataLoaders.onRegister((id, loader) -> ResourceManagerHelper.get(PackType.SERVER_DATA)
                .registerReloadListener(new Identified(id, loader)));
        Packets.onRegister(FabricNetworking::register);
        ServerTickEvents.END_SERVER_TICK.register(PlayerSync::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            Cooldowns.forgetPlayer(handler.getPlayer().getUUID());
            // Fabric can fire this on the network thread.
            server.execute(() -> PlayerSync.playerLeft(handler.getPlayer()));
        });
        // Fabric has no "all mods are loaded" event. This one comes after every mod's init.
        ServerLifecycleEvents.SERVER_STARTING.register(server -> YusufCore.finishLoading());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Cooldowns.forgetEveryone());
    }

    private record Identified(ResourceLocation id, JsonDataLoader<?> loader)
            implements IdentifiableResourceReloadListener {
        @Override
        public ResourceLocation getFabricId() {
            return id;
        }

        @Override
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
                ProfilerFiller preparationProfiler, ProfilerFiller applyProfiler,
                Executor preparationExecutor, Executor applyExecutor) {
            return loader.reload(barrier, manager, preparationProfiler, applyProfiler,
                    preparationExecutor, applyExecutor);
        }
    }
}
