package io.github.realyusufismail.yusufcore.light;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;

/** A light's name: whose it is and what the owner calls it, so that two mods never replace each other's. */
@ApiStatus.Internal
public record LightKey(ResourceLocation owner, Object key) {
    public LightKey {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(key, "key");
    }
}
