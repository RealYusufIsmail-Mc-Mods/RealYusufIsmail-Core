import io.github.realyusufismail.yusufcore.light.LightEngine;
import io.github.realyusufismail.yusufcore.light.LightSource;
import io.github.realyusufismail.yusufcore.light.LightSpace;

import java.util.Arrays;
import java.util.Random;

public class Benchmark {
    private static final int LIGHTS = 8;
    private static final int WARM_UP = 400;
    private static final int RUNS = 1000;
    private static final int SIZE = 64;

    public static void main(String[] args) {
        Grid open = new Grid();
        Grid cave = cave();
        for (int round = 0; round < 2; round++) {
            boolean report = round == 1;
            for (Grid space : new Grid[]{open, cave}) {
                String name = space == open ? "open" : "cave";
                run(space, name + " (a) none moving", 0, 0, report);
                run(space, name + " (b) moving within a block", 0.2, 0, report);
                run(space, name + " (c) changing block", 0, 1, report);
            }
        }
        reads(new LightEngine(open), "no lights");
        for (Grid space : new Grid[]{open, cave}) {
            LightEngine engine = new LightEngine(space);
            lights(engine);
            engine.update(0);
            reads(engine, space == open ? "open, 8 lights" : "cave, 8 lights");
        }
    }

    private static void run(Grid space, String name, double wobble, int blocks, boolean report) {
        LightEngine engine = new LightEngine(space);
        LightSource[] sources = lights(engine);
        engine.update(0);
        long[] times = new long[RUNS];
        long time = 0;
        for (int i = -WARM_UP; i < RUNS; i++) {
            for (int light = 0; light < LIGHTS; light++) {
                move(sources[light], light, (i & 1) * (wobble + blocks));
            }
            time += LightEngine.UPDATE_MILLIS;
            long start = System.nanoTime();
            engine.update(time);
            long taken = System.nanoTime() - start;
            if (i >= 0) {
                times[i] = taken;
            }
        }
        if (report) {
            Arrays.sort(times);
            System.out.printf("%-32s median %.3f ms, 95th %.3f ms, worst %.3f ms%n",
                    name, times[RUNS / 2] / 1e6, times[RUNS * 95 / 100] / 1e6, times[RUNS - 1] / 1e6);
        }
    }

    private static LightSource[] lights(LightEngine engine) {
        LightSource[] sources = new LightSource[LIGHTS];
        for (int light = 0; light < LIGHTS; light++) {
            sources[light] = new LightSource(LightEngine.MAX_RADIUS, 15, 0xFFFFFF, 0, 0);
            move(sources[light], light, 0);
            engine.start(sources[light]);
        }
        return sources;
    }

    private static void move(LightSource source, int light, double along) {
        double x = lightX(light) + 0.4 + along;
        double y = lightY(light) + 0.5;
        double z = lightZ(light) + 0.5;
        source.move(x, y, z, x, y, z);
    }

    private static int lightX(int light) {
        return light % 4 * 9;
    }

    private static int lightY(int light) {
        return light % 3;
    }

    private static int lightZ(int light) {
        return light / 4 * 11;
    }

    private static Grid cave() {
        Grid grid = new Grid();
        Random random = new Random(34);
        int step = 4;
        int points = SIZE / step;
        float[][][] noise = new float[points][points][points];
        for (float[][] plane : noise) {
            for (float[] row : plane) {
                for (int i = 0; i < points; i++) {
                    row[i] = random.nextFloat();
                }
            }
        }
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                for (int z = 0; z < SIZE; z++) {
                    float value = 0;
                    for (int corner = 0; corner < 8; corner++) {
                        float part = 1;
                        int[] at = {x, y, z};
                        int[] point = new int[3];
                        for (int axis = 0; axis < 3; axis++) {
                            int high = corner >> axis & 1;
                            float fraction = at[axis] % step / (float) step;
                            part *= high == 1 ? fraction : 1 - fraction;
                            point[axis] = (at[axis] / step + high) % points;
                        }
                        value += part * noise[point[0]][point[1]][point[2]];
                    }
                    if (value > 0.52f) {
                        grid.set(x, y, z, LightSpace.CLOSED);
                    } else if (random.nextInt(20) == 0) {
                        grid.set(x, y, z, LightSpace.SHAPED);
                    }
                }
            }
        }
        for (int light = 0; light < LIGHTS; light++) {
            grid.set(lightX(light), lightY(light), lightZ(light), 0);
            grid.set(lightX(light) + 1, lightY(light), lightZ(light), 0);
        }
        return grid;
    }

    private static void reads(LightEngine engine, String name) {
        Random random = new Random(34);
        int[] positions = new int[3_000_000];
        for (int i = 0; i < positions.length; i += 3) {
            positions[i] = random.nextInt(56) - 14;
            positions[i + 1] = random.nextInt(31) - 14;
            positions[i + 2] = random.nextInt(40) - 14;
        }
        long best = Long.MAX_VALUE;
        float total = 0;
        int lit = 0;
        for (int round = 0; round < 20; round++) {
            total = 0;
            lit = 0;
            long start = System.nanoTime();
            for (int i = 0; i < positions.length; i += 3) {
                float level = engine.level(positions[i], positions[i + 1], positions[i + 2]);
                total += level;
                if (level > 0) {
                    lit++;
                }
            }
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.printf("a million level reads, %-16s %.2f ms (%d%% lit, mean level %.1f)%n",
                name, best / 1e6, lit / 10_000, total / 1e6);
    }

    private static final class Grid implements LightSpace {
        private final int[] blocks = new int[SIZE * SIZE * SIZE];

        void set(int x, int y, int z, int block) {
            blocks[index(x, y, z)] = block;
        }

        private static int index(int x, int y, int z) {
            return (x & SIZE - 1) + SIZE * ((z & SIZE - 1) + SIZE * (y & SIZE - 1));
        }

        @Override
        public int block(int x, int y, int z) {
            return blocks[index(x, y, z)];
        }

        @Override
        public boolean facesBlock(int x, int y, int z, int dx, int dy, int dz) {
            return dy != 0;
        }
    }
}
