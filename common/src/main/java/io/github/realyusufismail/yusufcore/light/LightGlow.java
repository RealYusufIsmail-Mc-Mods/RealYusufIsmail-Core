package io.github.realyusufismail.yusufcore.light;

/** Where a light is and how long it lasts, asked once a frame. */
public interface LightGlow {
    /** False starts the light's fade out. {@code now} is {@code Util.getMillis()}. */
    boolean shines(long now);

    /** Null leaves the light where it was. */
    LightSpot spot(long now);
}
