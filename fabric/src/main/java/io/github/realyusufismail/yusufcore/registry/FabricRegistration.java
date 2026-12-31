package io.github.realyusufismail.yusufcore.registry;

import net.fabricmc.fabric.api.object.builder.v1.world.poi.PointOfInterestHelper;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Fabric registers each entry as soon as it is declared, so there is nothing to attach. */
public class FabricRegistration implements RegistrationProvider.Factory {
    @Override
    public <T> RegistrationProvider<T> create(ResourceKey<? extends Registry<T>> registryKey, String modId) {
        return new Provider<>(registryKey, modId);
    }

    private static class Provider<T> implements RegistrationProvider<T> {
        private final ResourceKey<? extends Registry<T>> registryKey;
        private final String modId;
        private final List<RegistryObject<T>> entries = new ArrayList<>();

        private Provider(ResourceKey<? extends Registry<T>> registryKey, String modId) {
            this.registryKey = registryKey;
            this.modId = modId;
        }

        @Override
        @SuppressWarnings("unchecked")
        public <I extends T> RegistryObject<I> register(String name, Supplier<? extends I> supplier) {
            ResourceKey<T> key = ResourceKey.create(registryKey, ResourceLocation.fromNamespaceAndPath(modId, name));
            Holder<T> holder = register(key, supplier.get());
            RegistryObject<I> object = new RegistryObject<>() {
                @Override
                public ResourceKey<I> getResourceKey() {
                    return (ResourceKey<I>) key;
                }

                @Override
                public I get() {
                    return (I) holder.value();
                }

                @Override
                public Holder<I> asHolder() {
                    return (Holder<I>) holder;
                }
            };
            entries.add((RegistryObject<T>) object);
            return object;
        }

        @SuppressWarnings("unchecked")
        private Holder<T> register(ResourceKey<T> key, T value) {
            Registry<T> registry = (Registry<T>) BuiltInRegistries.REGISTRY.get(registryKey.location());
            if (registryKey.location().equals(Registries.POINT_OF_INTEREST_TYPE.location())) {
                PoiType poi = (PoiType) value;
                PointOfInterestHelper.register(key.location(), poi.maxTickets(), poi.validRange(), poi.matchingStates());
                return registry.getHolderOrThrow(key);
            }
            return Registry.registerForHolder(registry, key, value);
        }

        @Override
        public Collection<RegistryObject<T>> getEntries() {
            return Collections.unmodifiableList(entries);
        }
    }
}
