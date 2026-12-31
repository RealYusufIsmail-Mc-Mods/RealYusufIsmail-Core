package io.github.realyusufismail.yusufcore.registry;

import io.github.realyusufismail.yusufcore.platform.Services;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

import java.util.Collection;
import java.util.function.Supplier;

/**
 * Registers one mod's entries into one registry, on any loader.
 *
 * <p>Create providers and register entries from your common init, then on NeoForge and Forge attach
 * them to your mod bus with {@code NeoForgeRegistration.register(modId, modBus)} or
 * {@code ForgeRegistration.register(modId, modBus)}. Fabric registers immediately.
 */
public interface RegistrationProvider<T> {
    /**
     * A provider for {@code modId}'s entries in a registry.
     *
     * @throws IllegalStateException on NeoForge and Forge, if {@code modId} is already attached to its bus
     */
    static <T> RegistrationProvider<T> get(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        return Factory.INSTANCE.create(registryKey, modId);
    }

    /** Registers {@code modId:name}. The result can be read once the loader has filled the registry. */
    <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier);

    /** Everything registered through this provider, in order. */
    Collection<RegistryObject<T>> getEntries();

    /** Implemented by each loader module. */
    interface Factory {
        Factory INSTANCE = Services.load(Factory.class);

        <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modId);
    }
}
