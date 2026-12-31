package io.github.realyusufismail.yusufcore.light;

import java.util.Arrays;

final class LightFlood {
    private static final int STRAIGHT = 1000;
    private static final int[] STEP_COSTS = {STRAIGHT, 1414, 1732};
    private static final int BUCKETS = 24;
    private static final int UNKNOWN = -2;

    private static final int CENTRE = LightEngine.MAX_RADIUS + 1;
    private static final int SIDE = 2 * CENTRE + 1;
    private static final int CELLS = SIDE * SIDE * SIDE;
    private static final int MIDDLE = CENTRE + SIDE * (CENTRE + SIDE * CENTRE);

    static final byte[] DX = new byte[CELLS];
    static final byte[] DY = new byte[CELLS];
    static final byte[] DZ = new byte[CELLS];
    private static final int[] OPEN = new int[CELLS];
    // the shortest straight line to the cell from anywhere the light can be within its block
    private static final int[] NEAREST = new int[CELLS];

    private static final int[] STEPS = new int[26];
    private static final int[] COSTS = new int[26];
    private static final int[][] STEP_XYZ = new int[26][];
    private static final int[][] SQUEEZED = new int[26][];

    static {
        for (int cell = 0; cell < CELLS; cell++) {
            int x = cell % SIDE - CENTRE;
            int z = cell / SIDE % SIDE - CENTRE;
            int y = cell / (SIDE * SIDE) - CENTRE;
            DX[cell] = (byte) x;
            DY[cell] = (byte) y;
            DZ[cell] = (byte) z;
            int high = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
            int low = Math.min(Math.abs(x), Math.min(Math.abs(y), Math.abs(z)));
            int middle = Math.abs(x) + Math.abs(y) + Math.abs(z) - high - low;
            OPEN[cell] = low * STEP_COSTS[2] + (middle - low) * STEP_COSTS[1] + (high - middle) * STRAIGHT;
            double nearX = Math.max(0, Math.abs(x) - 0.5);
            double nearY = Math.max(0, Math.abs(y) - 0.5);
            double nearZ = Math.max(0, Math.abs(z) - 0.5);
            NEAREST[cell] = (int) (Math.sqrt(nearX * nearX + nearY * nearY + nearZ * nearZ) * STRAIGHT);
        }
        int n = 0;
        for (int y = -1; y <= 1; y++) {
            for (int z = -1; z <= 1; z++) {
                for (int x = -1; x <= 1; x++) {
                    int axes = Math.abs(x) + Math.abs(y) + Math.abs(z);
                    if (axes == 0) {
                        continue;
                    }
                    STEPS[n] = x + SIDE * (z + SIDE * y);
                    COSTS[n] = STEP_COSTS[axes - 1];
                    STEP_XYZ[n] = new int[]{x, y, z};
                    SQUEEZED[n] = axes == 1 ? null : between(x, y * SIDE * SIDE, z * SIDE);
                    n++;
                }
            }
        }
    }

    private final int[] info = new int[CELLS];
    private final int[] spent = new int[CELLS];
    private final int[][] buckets = new int[BUCKETS][CELLS];
    private final int[] sizes = new int[BUCKETS];

    private LightSpace space;
    private int blockX, blockY, blockZ;

    // the cells of the square or cube that a diagonal step crosses, without the two it starts and ends in
    private static int[] between(int x, int y, int z) {
        return Arrays.stream(new int[]{x, y, z, x + y, x + z, y + z})
                .filter(offset -> offset != 0 && offset != x + y + z)
                .distinct()
                .toArray();
    }

    // Follows the line from the anchor to the position and stops short of anything that blocks light
    static boolean place(LightSpace space, LightSource source) {
        int x = (int) Math.floor(source.anchorX);
        int y = (int) Math.floor(source.anchorY);
        int z = (int) Math.floor(source.anchorZ);
        int block = space.block(x, y, z);
        if (block == LightSpace.CLOSED) {
            return false;
        }
        double dx = source.x - source.anchorX;
        double dy = source.y - source.anchorY;
        double dz = source.z - source.anchorZ;
        double nextX = dx == 0 ? Double.MAX_VALUE : (x + (dx > 0 ? 1 : 0) - source.anchorX) / dx;
        double nextY = dy == 0 ? Double.MAX_VALUE : (y + (dy > 0 ? 1 : 0) - source.anchorY) / dy;
        double nextZ = dz == 0 ? Double.MAX_VALUE : (z + (dz > 0 ? 1 : 0) - source.anchorZ) / dz;
        double along = 1;
        double crossing;
        while ((crossing = Math.min(nextX, Math.min(nextY, nextZ))) <= 1) {
            int stepX = 0;
            int stepY = 0;
            int stepZ = 0;
            if (crossing == nextX) {
                stepX = dx > 0 ? 1 : -1;
                nextX += Math.abs(1 / dx);
            } else if (crossing == nextY) {
                stepY = dy > 0 ? 1 : -1;
                nextY += Math.abs(1 / dy);
            } else {
                stepZ = dz > 0 ? 1 : -1;
                nextZ += Math.abs(1 / dz);
            }
            int next = space.block(x + stepX, y + stepY, z + stepZ);
            if (next == LightSpace.CLOSED || ((block | next) & LightSpace.SHAPED) != 0
                    && space.facesBlock(x, y, z, stepX, stepY, stepZ)) {
                along = Math.max(0, crossing - 1e-4);
                break;
            }
            x += stepX;
            y += stepY;
            z += stepZ;
            block = next;
        }
        source.lightX = source.anchorX + dx * along;
        source.lightY = source.anchorY + dy * along;
        source.lightZ = source.anchorZ + dz * along;
        source.blockX = x;
        source.blockY = y;
        source.blockZ = z;
        return true;
    }

    void flood(LightSpace space, LightSource source) {
        this.space = space;
        blockX = source.blockX;
        blockY = source.blockY;
        blockZ = source.blockZ;
        int reach = source.reach;
        int limit = (int) (source.radius * STRAIGHT);

        Arrays.fill(info, LightSpace.CLOSED);
        for (int y = -reach; y <= reach; y++) {
            for (int z = -reach; z <= reach; z++) {
                int row = MIDDLE - reach + SIDE * (z + SIDE * y);
                Arrays.fill(info, row, row + 2 * reach + 1, UNKNOWN);
            }
        }
        Arrays.fill(spent, Integer.MAX_VALUE);
        spent[MIDDLE] = 0;
        look(MIDDLE);
        buckets[0][0] = MIDDLE;
        sizes[0] = 1;

        int count = 0;
        // no step costs less than a bucket is wide, so a bucket is final when its turn comes
        for (int bucket = 0; bucket < BUCKETS; bucket++) {
            for (int i = 0; i < sizes[bucket]; i++) {
                int cell = buckets[bucket][i];
                if (spent[cell] / STRAIGHT != bucket) {
                    continue;
                }
                source.cells[count] = cell;
                source.detours[count++] = (spent[cell] - OPEN[cell]) / (float) STRAIGHT;
                spread(cell, limit);
            }
            sizes[bucket] = 0;
        }
        source.reached = count;
        source.closed = closed(reach);
    }

    // a new array each time, because the fields already handed out keep the old one
    private boolean[] closed(int reach) {
        int side = 2 * reach + 1;
        boolean[] closed = new boolean[side * side * side];
        for (int i = 0; i < closed.length; i++) {
            int x = i % side - reach;
            int z = i / side % side - reach;
            int y = i / (side * side) - reach;
            closed[i] = info[MIDDLE + x + SIDE * (z + SIDE * y)] == LightSpace.CLOSED;
        }
        return closed;
    }

    private void spread(int cell, int limit) {
        int base = spent[cell];
        for (int n = 0; n < STEPS.length; n++) {
            int next = cell + STEPS[n];
            int cost = base + COSTS[n];
            if (cost >= spent[next]) {
                continue;
            }
            int block = look(next);
            if (block == LightSpace.CLOSED) {
                // nothing is cheaper than 0, so this cell is turned away by the first test from now on
                spent[next] = 0;
                continue;
            }
            cost += (block & LightSpace.COST) * STRAIGHT;
            if (cost >= spent[next] || cost - OPEN[next] + NEAREST[next] >= limit || !passes(cell, n, block)) {
                continue;
            }
            int bucket = cost / STRAIGHT;
            if (bucket != spent[next] / STRAIGHT) {
                buckets[bucket][sizes[bucket]++] = next;
            }
            spent[next] = cost;
        }
    }

    // A diagonal step needs every cell around it to be fully open. CLOSED has all bits set, so the SHAPED test covers it
    private boolean passes(int cell, int n, int nextBlock) {
        boolean shaped = ((info[cell] | nextBlock) & LightSpace.SHAPED) != 0;
        if (SQUEEZED[n] != null) {
            if (shaped) {
                return false;
            }
            for (int offset : SQUEEZED[n]) {
                if ((look(cell + offset) & LightSpace.SHAPED) != 0) {
                    return false;
                }
            }
            return true;
        }
        if (!shaped) {
            return true;
        }
        int[] step = STEP_XYZ[n];
        return !space.facesBlock(blockX + DX[cell], blockY + DY[cell], blockZ + DZ[cell], step[0], step[1], step[2]);
    }

    private int look(int cell) {
        int block = info[cell];
        if (block == UNKNOWN) {
            block = space.block(blockX + DX[cell], blockY + DY[cell], blockZ + DZ[cell]);
            info[cell] = block;
        }
        return block;
    }
}
