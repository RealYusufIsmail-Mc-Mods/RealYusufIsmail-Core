package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.registry.ForgeRegistration;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(YusufCoreTest.MOD_ID)
public class YusufCoreTestForge {
    /** Declared by a second mod id that is never attached to a bus, so it must never be registered. */
    static final ResourceLocation UNATTACHED_ITEM =
            ResourceLocation.fromNamespaceAndPath("yusufcoretest_unattached", "item");

    public YusufCoreTestForge(FMLJavaModLoadingContext context) {
        YusufCoreTest.init();
        RegistrationProvider.get(Registries.ITEM, UNATTACHED_ITEM.getNamespace())
                .register(UNATTACHED_ITEM.getPath(), () -> new Item(new Item.Properties()));
        ForgeRegistration.register(YusufCoreTest.MOD_ID, context.getModEventBus());
    }
}
