package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;

import java.util.Objects;

/**
 * What a light looks like. It cannot change: each method which sets something returns a new style. Start with
 * {@link #of}, for example {@code LightStyle.of(0xFF8A2A).radius(10).flickering()}.
 */
public final class LightStyle {
    private final int radius;
    private final int strength;
    private final int colour;
    private final int fadeInMillis;
    private final int fadeOutMillis;
    private final boolean flickers;

    private LightStyle(int radius, int strength, int colour, int fadeInMillis, int fadeOutMillis,
                       boolean flickers) {
        this.radius = check("radius", radius, 1, LightEngine.MAX_RADIUS);
        this.strength = check("strength", strength, 1, 15);
        this.colour = check("colour", colour, 0, 0xFFFFFF);
        this.fadeInMillis = check("fade in", fadeInMillis, 0, Integer.MAX_VALUE);
        this.fadeOutMillis = check("fade out", fadeOutMillis, 0, Integer.MAX_VALUE);
        this.flickers = flickers;
    }

    /**
     * A light of this colour, {@code 0xRRGGBB}, with radius 14, strength 14, a fade in of 200 ms and out of
     * 400 ms, and no flicker.
     */
    public static LightStyle of(int colour) {
        return new LightStyle(LightEngine.MAX_RADIUS, 14, colour, 200, 400, false);
    }

    /** In blocks, from 1 to 14. */
    public LightStyle radius(int radius) {
        return new LightStyle(radius, strength, colour, fadeInMillis, fadeOutMillis, flickers);
    }

    /** The light level at the light, from 1 to 15. */
    public LightStyle strength(int strength) {
        return new LightStyle(radius, strength, colour, fadeInMillis, fadeOutMillis, flickers);
    }

    /** {@code 0xRRGGBB}. */
    public LightStyle colour(int colour) {
        return new LightStyle(radius, strength, colour, fadeInMillis, fadeOutMillis, flickers);
    }

    public LightStyle fade(int inMillis, int outMillis) {
        return new LightStyle(radius, strength, colour, inMillis, outMillis, flickers);
    }

    /** Flickers slightly, in its colour only. */
    public LightStyle flickering() {
        return new LightStyle(radius, strength, colour, fadeInMillis, fadeOutMillis, true);
    }

    public int radius() {
        return radius;
    }

    public int strength() {
        return strength;
    }

    public int colour() {
        return colour;
    }

    public int fadeInMillis() {
        return fadeInMillis;
    }

    public int fadeOutMillis() {
        return fadeOutMillis;
    }

    public boolean flickers() {
        return flickers;
    }

    @ApiStatus.Internal
    public LightSource source() {
        LightSource source = new LightSource(radius, strength, colour, fadeInMillis, fadeOutMillis);
        source.flickers = flickers;
        return source;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof LightStyle style && radius == style.radius && strength == style.strength
                && colour == style.colour && fadeInMillis == style.fadeInMillis
                && fadeOutMillis == style.fadeOutMillis && flickers == style.flickers;
    }

    @Override
    public int hashCode() {
        return Objects.hash(radius, strength, colour, fadeInMillis, fadeOutMillis, flickers);
    }

    @Override
    public String toString() {
        return "LightStyle[radius=" + radius + ", strength=" + strength + ", colour=" + String.format("%06X", colour)
                + ", fade=" + fadeInMillis + "/" + fadeOutMillis + (flickers ? ", flickering]" : "]");
    }

    private static int check(String name, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException("A light's " + name + " is from " + min + " to " + max + ", not " + value);
        }
        return value;
    }
}
