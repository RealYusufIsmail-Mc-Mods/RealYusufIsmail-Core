package io.github.realyusufismail.yusufcore.light;

import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * A light that flies in a straight line and goes out when it arrives, for something with no entity to follow.
 */
public final class TravellingGlow implements MovingLights.Glow {
    private static final int SHORTEST_MILLIS = 100;

    private final Supplier<Vec3> from;
    private final Vec3 anchor;
    private final Vec3 end;
    private final long firedAt;
    private final double blocksPerMilli;
    private Vec3 start;

    /**
     * @param from   where the light starts, read once when it is first needed
     * @param anchor a point in open air near the start, so a start inside a wall lights the near side only
     * @param firedAt when it left, from {@code Util.getMillis()}
     */
    public TravellingGlow(Supplier<Vec3> from, Vec3 anchor, Vec3 end, long firedAt, double blocksPerSecond) {
        if (!(blocksPerSecond > 0)) {
            throw new IllegalArgumentException("Speed must be above 0, not " + blocksPerSecond);
        }
        this.from = from;
        this.anchor = anchor;
        this.end = end;
        this.firedAt = firedAt;
        this.blocksPerMilli = blocksPerSecond / 1000;
    }

    @Override
    public boolean shines(long now) {
        return now - firedAt < Math.max(SHORTEST_MILLIS, start().distanceTo(end) / blocksPerMilli);
    }

    @Override
    public MovingLights.Spot spot(long now) {
        double length = start().distanceTo(end);
        double along = length == 0 ? 1 : Math.min(1, (now - firedAt) * blocksPerMilli / length);
        return new MovingLights.Spot(start().lerp(end, along), anchor);
    }

    private Vec3 start() {
        if (start == null) {
            start = from.get();
        }
        return start;
    }
}
