package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.registry.NeoForgeRegistration;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(YusufCoreTest.MOD_ID)
public class YusufCoreTestNeoForge {
    /** Declared by a second mod id that is never attached to a bus, so it must never be registered. */
    static final ResourceLocation UNATTACHED_ITEM =
            ResourceLocation.fromNamespaceAndPath("yusufcoretest_unattached", "item");

    public YusufCoreTestNeoForge(IEventBus modBus) {
        YusufCoreTest.init();
        NeoForge.EVENT_BUS.addListener((PlayerEvent.Clone event) -> YusufCoreTest.onRespawn(event.getEntity()));
        RegistrationProvider.get(Registries.ITEM, UNATTACHED_ITEM.getNamespace())
                .register(UNATTACHED_ITEM.getPath(), () -> new Item(new Item.Properties()));
        NeoForgeRegistration.register(YusufCoreTest.MOD_ID, modBus);
    }
}
