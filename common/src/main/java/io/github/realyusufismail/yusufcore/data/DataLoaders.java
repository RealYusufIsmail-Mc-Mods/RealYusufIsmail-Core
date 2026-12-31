package io.github.realyusufismail.yusufcore.data;

import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/** Every mod's data loaders. The core hooks them into server data reloading on each loader. */
public final class DataLoaders {
    private static final Map<ResourceLocation, JsonDataLoader<?>> LOADERS = new LinkedHashMap<>();
    private static final List<BiConsumer<ResourceLocation, JsonDataLoader<?>>> LISTENERS = new ArrayList<>();

    private DataLoaders() {
    }

    /**
     * Adds a loader. Call this from your common init.
     *
     * @param id a name for the loader in your own namespace
     * @throws IllegalStateException if the id is already taken
     */
    public static synchronized void register(ResourceLocation id, JsonDataLoader<?> loader) {
        if (LOADERS.putIfAbsent(id, loader) != null) {
            throw new IllegalStateException("A data loader called " + id
                    + " is already registered. Register each loader once, under your own mod id.");
        }
        LISTENERS.forEach(listener -> listener.accept(id, loader));
    }

    /** For the core's loader modules: the loaders registered so far. */
    public static synchronized Map<ResourceLocation, JsonDataLoader<?>> registered() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(LOADERS));
    }

    /** For the core's loader modules: sees every loader, whether it was registered before or after this call. */
    public static synchronized void onRegister(BiConsumer<ResourceLocation, JsonDataLoader<?>> listener) {
        LOADERS.forEach(listener);
        LISTENERS.add(listener);
    }
}
