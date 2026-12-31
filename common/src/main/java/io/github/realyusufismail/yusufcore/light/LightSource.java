package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;

@ApiStatus.Internal
public final class LightSource {
    final float radius;
    final int reach;
    private final int colour;
    final int fadeInMillis;
    final int fadeOutMillis;

    int strength;
    double x, y, z;
    double anchorX, anchorY, anchorZ;
    boolean moved = true;
    boolean blocksChanged;
    boolean strengthChanged;
    boolean stopRequested;
    boolean dropped;

    boolean started;
    boolean stopping;
    boolean updated;
    long updatedAt;
    long fadeStart;
    float fadeFrom;
    float fade;

    boolean lit;
    double lightX, lightY, lightZ;
    int blockX, blockY, blockZ;
    final int[] cells;
    final float[] detours;
    int reached;
    boolean[] closed;
    boolean flickers;
    LightEngine.Field field;

    public LightSource(float radius, int strength, int colour, int fadeInMillis, int fadeOutMillis) {
        this.radius = Math.clamp(radius, 0, LightEngine.MAX_RADIUS);
        this.reach = (int) Math.ceil(this.radius);
        this.strength = Math.clamp(strength, 0, 15);
        this.colour = colour;
        this.fadeInMillis = Math.max(0, fadeInMillis);
        this.fadeOutMillis = Math.max(0, fadeOutMillis);
        int side = 2 * reach + 1;
        this.cells = new int[side * side * side];
        this.detours = new float[cells.length];
    }

    public void move(double x, double y, double z, double anchorX, double anchorY, double anchorZ) {
        if (x == this.x && y == this.y && z == this.z
                && anchorX == this.anchorX && anchorY == this.anchorY && anchorZ == this.anchorZ) {
            return;
        }
        this.x = x;
        this.y = y;
        this.z = z;
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.anchorZ = anchorZ;
        moved = true;
    }

    public void strength(int strength) {
        int clamped = Math.clamp(strength, 0, 15);
        if (clamped != this.strength) {
            this.strength = clamped;
            strengthChanged = true;
        }
    }

    public void stop() {
        stopRequested = true;
    }

    public void drop() {
        dropped = true;
    }

    public int colour() {
        return colour;
    }

    void restart() {
        dropped = false;
        stopRequested = false;
        stopping = false;
        started = false;
    }

    void reset() {
        restart();
        updated = false;
        fade = 0;
        moved = true;
        lit = false;
        field = null;
    }

    boolean dependsOn(int minX, int maxX, int minZ, int maxZ) {
        return depends(x, anchorX, blockX, minX, maxX) && depends(z, anchorZ, blockZ, minZ, maxZ);
    }

    boolean dependsOnHeight(int blockHeight) {
        return depends(y, anchorY, blockY, blockHeight, blockHeight);
    }

    // The line from the anchor to the position decides where the light sits, so it counts as well as the lit blocks
    private boolean depends(double position, double anchor, int block, int min, int max) {
        int low = (int) Math.floor(Math.min(position, anchor));
        int high = (int) Math.floor(Math.max(position, anchor));
        if (lit) {
            low = Math.min(low, block - reach);
            high = Math.max(high, block + reach);
        }
        return min <= high && max >= low;
    }
}
