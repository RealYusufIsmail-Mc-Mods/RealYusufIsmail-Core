package io.github.realyusufismail.yusufcore.light;

import java.util.function.Supplier;

/**
 * A light at a moving spot until a set time.
 *
 * @param at    where it is now, or null once there is nothing to follow, which ends the light early
 * @param until when it ends, from {@code Util.getMillis()}
 */
public record TimedGlow(Supplier<LightSpot> at, long until) implements LightGlow {
    @Override
    public boolean shines(long now) {
        return now < until && at.get() != null;
    }

    @Override
    public LightSpot spot(long now) {
        return at.get();
    }
}
