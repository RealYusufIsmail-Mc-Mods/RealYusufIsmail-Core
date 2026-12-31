package io.github.realyusufismail.yusufcore.light;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;

/**
 * @param light  where the light is
 * @param anchor a point in open air near it, so a light inside a wall lights the near side only
 */
public record LightSpot(Vec3 light, Vec3 anchor) {
    public LightSpot {
        Objects.requireNonNull(light, "light");
        Objects.requireNonNull(anchor, "anchor");
    }

    LightSpot centred() {
        return new LightSpot(Vec3.atCenterOf(BlockPos.containing(light)), Vec3.atCenterOf(BlockPos.containing(anchor)));
    }
}
