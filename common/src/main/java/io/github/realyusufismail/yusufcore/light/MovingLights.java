package io.github.realyusufismail.yusufcore.light;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Every mod's lights, of which the nearest {@value #MAX_LIGHTS} to the camera are drawn. Keys are usually
 * {@link LightKey}s. A light whose {@link Glow} throws is dropped, and its key is ignored until {@link #clear()}.
 */
public final class MovingLights {
    public static final int MAX_LIGHTS = 16;

    private final Map<Object, Light> lights = new HashMap<>();
    private final Set<Object> failed = new HashSet<>();

    public boolean contains(Object key) {
        return lights.containsKey(key);
    }

    public int size() {
        return lights.size();
    }

    public void put(Object key, LightStyle style, Glow glow) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(glow, "glow");
        if (failed.contains(key)) {
            return;
        }
        Light replaced = lights.put(key, new Light(key, style, glow));
        if (replaced != null) {
            replaced.source.drop();
        }
    }

    public void clear() {
        lights.clear();
        failed.clear();
    }

    public void frame(LightEngine engine, long now, Vec3 camera, boolean blockCentres) {
        if (lights.isEmpty()) {
            return;
        }
        List<Light> wanted = new ArrayList<>();
        // a copy, so that a glow which adds or drops lights can't break the loop
        for (Object key : List.copyOf(lights.keySet())) {
            Light light = lights.get(key);
            boolean shines;
            try {
                shines = light.glow.shines(now);
                Spot spot = light.glow.spot(now);
                if (spot != null) {
                    light.spot = blockCentres ? spot.centred() : spot;
                }
            } catch (Exception | LinkageError | AssertionError e) {
                light.source.drop();
                lights.remove(key);
                failed.add(key);
                LightFailures.report(key instanceof LightKey named ? named.owner() : key, e);
                continue;
            }
            if (shines) {
                light.stopped = false;
            } else if (!light.stopped) {
                light.stopped = true;
                light.stoppedAt = now;
            } else if (now - light.stoppedAt > 2L * light.fadeOutMillis) {
                light.source.drop();
                lights.remove(key);
                continue;
            }
            if (light.spot != null && (shines || light.inEngine)) {
                wanted.add(light);
            }
        }
        wanted.removeIf(light -> lights.get(light.key) != light);
        wanted.sort(Comparator.comparingDouble(light -> light.spot.light().distanceToSqr(camera)));
        for (int i = 0; i < wanted.size(); i++) {
            Light light = wanted.get(i);
            if (i >= MAX_LIGHTS) {
                light.source.drop();
                light.inEngine = false;
                light.on = false;
                continue;
            }
            Vec3 position = light.spot.light();
            Vec3 anchor = light.spot.anchor();
            light.source.move(position.x, position.y, position.z, anchor.x, anchor.y, anchor.z);
            if (!light.stopped) {
                if (!light.on) {
                    engine.start(light.source);
                    light.on = true;
                    light.inEngine = true;
                }
            } else if (light.on) {
                light.source.stop();
                light.on = false;
            }
        }
    }

    /** Where a light is and how long it lasts, asked once a frame. */
    public interface Glow {
        /** False starts the light's fade out. */
        boolean shines(long now);

        // null leaves the light where it was
        Spot spot(long now);
    }

    /**
     * @param light  where the light is
     * @param anchor a point in open air near it, so a light inside a wall lights the near side only
     */
    public record Spot(Vec3 light, Vec3 anchor) {
        public Spot {
            Objects.requireNonNull(light, "light");
            Objects.requireNonNull(anchor, "anchor");
        }

        private Spot centred() {
            return new Spot(Vec3.atCenterOf(BlockPos.containing(light)), Vec3.atCenterOf(BlockPos.containing(anchor)));
        }
    }

    private static final class Light {
        private final Object key;
        private final LightSource source;
        private final Glow glow;
        private final int fadeOutMillis;
        private Spot spot;
        private boolean on;
        private boolean inEngine;
        private boolean stopped;
        private long stoppedAt;

        private Light(Object key, LightStyle style, Glow glow) {
            this.key = key;
            this.source = style.source();
            this.glow = glow;
            this.fadeOutMillis = style.fadeOutMillis();
        }
    }
}
