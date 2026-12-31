package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class LightColour {
    private static final float STRONGEST = 2;
    private static final float LEAST_AMBIENT = 3;
    private static final float NIGHT_SKY = 0.1f;
    private static final float DAY_SKY = 6;

    private LightColour() {
    }

    // what a surface lit by this light alone is multiplied by, about as bright as before
    public static float[] multiplier(int colour) {
        float red = (colour >> 16 & 0xFF) / 255f;
        float green = (colour >> 8 & 0xFF) / 255f;
        float blue = (colour & 0xFF) / 255f;
        float brightness = 0.2126f * red + 0.7152f * green + 0.0722f * blue;
        float brightest = Math.max(red, Math.max(green, blue));
        // black has no colour to show, so it leaves the surface as it is
        if (brightest == 0) {
            return new float[]{1, 1, 1};
        }
        float gain = Math.min(1 / brightness, STRONGEST / brightest);
        return new float[]{red * gain, green * gain, blue * gain};
    }

    public static float ambient(int blockLight, int skyLight, float daylight, float nightVision) {
        float light = blockLight + skyLight * (NIGHT_SKY + (DAY_SKY - NIGHT_SKY) * daylight);
        return LEAST_AMBIENT + Math.max(light, 15 * DAY_SKY * nightVision);
    }

    // the shader does the same for each pixel
    public static float[] weights(float[] own, float[] ambient) {
        float total = 0;
        float around = 0;
        for (int i = 0; i < own.length; i++) {
            total += own[i];
            around += own[i] * ambient[i];
        }
        float[] weights = new float[own.length];
        for (int i = 0; i < own.length && total > 0; i++) {
            weights[i] = own[i] / (total + around / total);
        }
        return weights;
    }

    // three slow waves that never quite repeat, at most 0.05 either way
    public static float flicker(long now, int seed) {
        double seconds = now / 1000.0 + seed * 1.7;
        return (float) (0.025 * Math.sin(seconds * 2.3) + 0.015 * Math.sin(seconds * 5.1)
                + 0.01 * Math.sin(seconds * 8.9));
    }
}
