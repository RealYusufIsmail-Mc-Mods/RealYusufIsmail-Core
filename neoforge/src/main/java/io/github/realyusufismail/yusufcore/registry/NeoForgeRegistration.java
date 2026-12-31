package io.github.realyusufismail.yusufcore.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Keeps each mod's registers apart, so a mod's entries only ever go on its own event bus. Mods are
 * constructed in parallel, so access to the shared maps is synchronized.
 */
public class NeoForgeRegistration implements RegistrationProvider.Factory {
    private static final Map<String, List<DeferredRegister<?>>> REGISTERS = new HashMap<>();
    private static final Set<String> ATTACHED = new HashSet<>();

    /**
     * Attaches everything {@code modId} declared to its mod bus. Call it once from the mod's constructor,
     * after the common init that creates its providers.
     *
     * @throws IllegalStateException if this mod id was already attached
     */
    public static synchronized void register(String modId, IEventBus modBus) {
        if (!ATTACHED.add(modId)) {
            throw new IllegalStateException(modId + " is already attached to an event bus. Call "
                    + "NeoForgeRegistration.register once, from that mod's constructor, with its own mod id.");
        }
        REGISTERS.getOrDefault(modId, List.of()).forEach(register -> register.register(modBus));
    }

    @Override
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        synchronized (NeoForgeRegistration.class) {
            if (ATTACHED.contains(modId)) {
                throw new IllegalStateException("A RegistrationProvider for " + registryKey.location()
                        + " was created after " + modId + " was attached to its event bus, so its entries "
                        + "would never be registered. Create it in common init, before "
                        + "NeoForgeRegistration.register.");
            }
            DeferredRegister<T> register = DeferredRegister.create(registryKey, modId);
            REGISTERS.computeIfAbsent(modId, key -> new ArrayList<>()).add(register);
            return new Provider<>(register);
        }
    }

    private static class Provider<T> implements RegistrationProvider<T> {
        private final DeferredRegister<T> register;
        private final List<RegistryObject<T>> entries = new ArrayList<>();

        private Provider(DeferredRegister<T> register) {
            this.register = register;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
            DeferredHolder<T, I> holder = register.register(name, supplier);
            RegistryObject<I> object = new RegistryObject<>() {
                @Override
                public ResourceKey<I> getResourceKey() {
                    return (ResourceKey<I>) holder.getKey();
                }

                @Override
                public I get() {
                    return holder.get();
                }

                @Override
                public Holder<I> asHolder() {
                    return (Holder<I>) holder;
                }
            };
            entries.add((RegistryObject<T>) object);
            return object;
        }

        @Override
        public Collection<RegistryObject<T>> getEntries() {
            return Collections.unmodifiableList(entries);
        }
    }
}
