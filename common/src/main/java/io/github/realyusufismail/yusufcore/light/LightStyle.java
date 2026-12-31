package io.github.realyusufismail.yusufcore.light;

/**
 * What a light looks like. The radius is in blocks and at most {@link LightEngine#MAX_RADIUS}, the strength is
 * a light level from 0 to 15, and the colour is {@code 0xRRGGBB}. A flickering light flickers in its colour only.
 */
public record LightStyle(int radius, int strength, int colour, int fadeInMillis, int fadeOutMillis,
                         boolean flickers) {
    public LightSource source() {
        LightSource source = new LightSource(radius, strength, colour, fadeInMillis, fadeOutMillis);
        source.flickers = flickers;
        return source;
    }
}
