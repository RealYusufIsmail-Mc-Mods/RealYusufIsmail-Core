package io.github.realyusufismail.yusufcore.light;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;
import java.util.function.Supplier;

/**
 * A light that follows an entity and goes out when the entity is gone.
 *
 * @param entity   the entity, or null once it is gone
 * @param position where on the entity the light is
 */
public record EntityGlow(Supplier<? extends Entity> entity, Function<? super Entity, Vec3> position)
        implements MovingLights.Glow {
    @Override
    public boolean shines(long now) {
        return entity.get() != null;
    }

    @Override
    public MovingLights.Spot spot(long now) {
        Entity found = entity.get();
        if (found == null) {
            return null;
        }
        Vec3 at = position.apply(found);
        return new MovingLights.Spot(at, at);
    }
}
