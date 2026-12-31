package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

@ApiStatus.Internal
public final class LightTint {
    private static final float EASE_MILLIS = 300;

    private final LightAtlas atlas = new LightAtlas();
    private final Map<Object, Float> ambient = new HashMap<>();
    private long last;

    public Frame frame(List<LightEngine.View> views, ToDoubleFunction<BlockPos> ambientAt, Vec3 camera, long now,
                       boolean flickering, Consumer<LightAtlas.Upload> upload) {
        int[] slots = atlas.place(views, upload);
        float eased = 1 - (float) Math.exp(-(now - last) / EASE_MILLIS);
        last = now;
        Map<Object, Float> seen = new HashMap<>();
        float[] lights = new float[4 * MovingLights.MAX_LIGHTS];
        float[] spreads = new float[4 * MovingLights.MAX_LIGHTS];
        float[] corners = new float[4 * MovingLights.MAX_LIGHTS];
        float[] tints = new float[4 * MovingLights.MAX_LIGHTS];
        float[] flickers = new float[MovingLights.MAX_LIGHTS];
        int count = 0;
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] < 0) {
                continue;
            }
            LightEngine.View view = views.get(i);
            LightEngine.Field field = view.field();
            int half = field.side() / 2;
            float target = (float) ambientAt.applyAsDouble(
                    new BlockPos(field.minX() + half, field.minY() + half, field.minZ() + half));
            Float before = ambient.get(view.key());
            float current = before == null ? target : before + (target - before) * eased;
            seen.put(view.key(), current);

            float[] multiplier = LightColour.multiplier(view.colour());
            put(lights, count, view.x() - camera.x, view.y() - camera.y, view.z() - camera.z, view.radius());
            put(spreads, count, field.lightX() - camera.x, field.lightY() - camera.y, field.lightZ() - camera.z,
                    field.peak());
            put(corners, count, field.minX() - camera.x, field.minY() - camera.y, field.minZ() - camera.z, slots[i]);
            put(tints, count, multiplier[0], multiplier[1], multiplier[2], current);
            flickers[count] = flickering && view.flickers() ? LightColour.flicker(now, slots[i]) : 0;
            count++;
        }
        ambient.clear();
        ambient.putAll(seen);
        return new Frame(count, lights, spreads, corners, tints, flickers);
    }

    public void clear() {
        atlas.clear();
        ambient.clear();
    }

    private static void put(float[] values, int light, double x, double y, double z, double w) {
        values[4 * light] = (float) x;
        values[4 * light + 1] = (float) y;
        values[4 * light + 2] = (float) z;
        values[4 * light + 3] = (float) w;
    }

    // four floats for each light in lights, spreads, corners and tints, laid out as the shader reads them
    public record Frame(int count, float[] lights, float[] spreads, float[] corners, float[] tints,
                        float[] flickers) {
    }
}
