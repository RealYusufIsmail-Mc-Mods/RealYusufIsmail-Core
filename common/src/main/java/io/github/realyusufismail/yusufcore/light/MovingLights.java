package io.github.realyusufismail.yusufcore.light;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Every mod's lights, of which the nearest {@value #MAX_LIGHTS} to the camera are drawn. Only those hold a
 * {@link LightSource}, which is large. Keys are usually {@link LightKey}s. A light whose {@link LightGlow}
 * throws is dropped, and its key is ignored until {@link #clear()}.
 */
@ApiStatus.Internal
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

    /** How many lights hold a source. */
    public int sources() {
        return (int) lights.values().stream().filter(light -> light.source != null).count();
    }

    /** A light with the same key and an equal style carries on with the new glow. */
    public void put(Object key, LightStyle style, LightGlow glow) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(glow, "glow");
        if (failed.contains(key)) {
            return;
        }
        Light light = lights.get(key);
        if (light != null && light.style.equals(style)) {
            light.glow = glow;
            light.removed = false;
            return;
        }
        Light replaced = lights.put(key, new Light(key, style, glow));
        if (replaced != null) {
            replaced.end();
        }
    }

    /** Fades the light out, as if its glow had stopped shining. */
    public void remove(Object key) {
        Light light = lights.get(key);
        if (light != null) {
            light.removed = true;
        }
    }

    public void clear() {
        lights.values().forEach(Light::end);
        lights.clear();
        failed.clear();
    }

    public void frame(LightEngine engine, long now, Vec3 camera, boolean blockCentres) {
        if (lights.isEmpty()) {
            return;
        }
        List<Light> wanted = ask(now, blockCentres);
        wanted.sort(Comparator.comparingDouble(light -> light.spot.light().distanceToSqr(camera)));
        // those leaving first, so there are never more sources than are drawn
        for (int i = MAX_LIGHTS; i < wanted.size(); i++) {
            wanted.get(i).drop();
        }
        for (Light light : wanted.subList(0, Math.min(MAX_LIGHTS, wanted.size()))) {
            if (light.source == null) {
                light.source = light.style.source();
            }
            Vec3 position = light.spot.light();
            Vec3 anchor = light.spot.anchor();
            light.source.move(position.x, position.y, position.z, anchor.x, anchor.y, anchor.z);
            if (!light.stopped) {
                if (!light.on) {
                    engine.start(light.source);
                    light.on = true;
                }
            } else if (light.on) {
                light.source.stop();
                light.on = false;
            }
        }
    }

    /** A frame with nothing drawn: lights which finish are still forgotten and none holds a source. */
    public void rest(long now) {
        if (!lights.isEmpty()) {
            ask(now, false);
            lights.values().forEach(Light::drop);
        }
    }

    // asks every glow, forgets the lights which are over and returns those which could be drawn
    private List<Light> ask(long now, boolean blockCentres) {
        List<Light> wanted = new ArrayList<>();
        // a glow may add, replace or clear lights, so this goes over a copy and never looks a key up again
        for (Light light : new ArrayList<>(lights.values())) {
            if (light.gone) {
                continue;
            }
            boolean shines;
            LightSpot spot;
            try {
                shines = !light.removed && light.glow.shines(now);
                spot = light.glow.spot(now);
            } catch (Exception | LinkageError | AssertionError e) {
                light.end();
                failed.add(light.key);
                LightFailures.report(light.key instanceof LightKey named ? named.owner() : light.key, e);
                continue;
            }
            if (light.gone) {
                continue;
            }
            if (spot != null) {
                light.spot = blockCentres ? spot.centred() : spot;
            }
            if (shines) {
                light.stopped = false;
            } else if (!light.stopped) {
                light.stopped = true;
                light.stoppedAt = now;
            } else if (now - light.stoppedAt > 2L * light.style.fadeOutMillis()) {
                light.end();
                continue;
            }
            if (light.spot != null && (shines || light.source != null)) {
                wanted.add(light);
            }
        }
        // by identity: a key which changed since it was put can't be looked up
        lights.values().removeIf(light -> light.gone);
        wanted.removeIf(light -> light.gone);
        return wanted;
    }

    private static final class Light {
        private final Object key;
        private final LightStyle style;
        private LightGlow glow;
        private LightSource source;
        private LightSpot spot;
        private boolean on;
        private boolean removed;
        private boolean stopped;
        private boolean gone;
        private long stoppedAt;

        private Light(Object key, LightStyle style, LightGlow glow) {
            this.key = key;
            this.style = style;
            this.glow = glow;
        }

        private void drop() {
            if (source != null) {
                source.drop();
                source = null;
            }
            on = false;
        }

        private void end() {
            gone = true;
            drop();
        }
    }
}
