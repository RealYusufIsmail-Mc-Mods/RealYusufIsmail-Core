package io.github.realyusufismail.yusufcore.registry;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/** A registered entry. */
public interface RegistryObject<T> extends Supplier<T> {
    ResourceKey<T> getResourceKey();

    default ResourceLocation getId() {
        return getResourceKey().location();
    }

    /** The registered value. On NeoForge and Forge this fails before registration has happened. */
    @Override
    T get();

    Holder<T> asHolder();
}
