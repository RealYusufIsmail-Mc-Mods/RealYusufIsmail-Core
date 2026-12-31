package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.client.ClientSettings;
import io.github.realyusufismail.yusufcore.light.LevelLightSpace;
import io.github.realyusufismail.yusufcore.light.LightAtlas;
import io.github.realyusufismail.yusufcore.light.LightColour;
import io.github.realyusufismail.yusufcore.light.LightEngine;
import io.github.realyusufismail.yusufcore.light.LightKey;
import io.github.realyusufismail.yusufcore.light.LightSpot;
import io.github.realyusufismail.yusufcore.light.LightGlow;
import io.github.realyusufismail.yusufcore.light.LightFailures;
import io.github.realyusufismail.yusufcore.light.LightMode;
import io.github.realyusufismail.yusufcore.light.LightRegistry;
import io.github.realyusufismail.yusufcore.light.LightSource;
import io.github.realyusufismail.yusufcore.light.LightSpace;
import io.github.realyusufismail.yusufcore.light.LightStyle;
import io.github.realyusufismail.yusufcore.light.LightTint;
import io.github.realyusufismail.yusufcore.light.MovingLights;
import io.github.realyusufismail.yusufcore.light.TimedGlow;
import io.github.realyusufismail.yusufcore.light.TravellingGlow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.LongConsumer;
import java.util.function.LongPredicate;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** The light checks every loader runs, with two made up mods' lights where it matters. */
public final class LightChecks {
    private static final LightStyle LAMP = LightStyle.of(0xFFF2E0).fade(300, 400).flickering();
    private static final LightStyle SPARK = LightStyle.of(0xFF1E2E).radius(6).strength(10).fade(0, 150);
    private static final ResourceLocation FIRST = YusufCoreTest.id("light");
    private static final ResourceLocation SECOND = YusufCoreTest.secondId("light");

    private LightChecks() {
    }

    public static void lightStopsAtAWall(GameTestHelper helper) {
        MadeUpSpace space = new MadeUpSpace(pos -> pos.getX() == 3);
        LightEngine engine = new LightEngine(space);
        lamp(engine, 0.5, 0.5, 0.5, 12, 15);
        engine.update(0);

        helper.assertTrue(engine.level(2, 0, 0) > 0, "The near side of the wall is dark");
        helper.assertTrue(engine.level(4, 0, 0) == 0 && engine.level(6, 2, 1) == 0, "Light went through the wall");

        space.closed = pos -> pos.getX() == 3 && !pos.equals(new BlockPos(3, 0, 3));
        engine.blockChanged(3, 0, 3);
        engine.update(100);

        helper.assertTrue(engine.level(5, 0, 0) > 0, "Light did not come through the gap");
        helper.assertTrue(engine.level(5, 0, 0) < engine.level(-5, 0, 0),
                "Light through the gap is not weaker than in the open");
    }

    public static void lightDoesNotSqueezeBetweenEdges(GameTestHelper helper) {
        for (BlockPos across : List.of(new BlockPos(1, 0, 1), new BlockPos(1, 1, 0), new BlockPos(0, 1, 1),
                new BlockPos(-1, 0, -1), new BlockPos(1, 1, 1), new BlockPos(-1, -1, -1))) {
            helper.assertTrue(levelAcross(Set.of(BlockPos.ZERO, across), across) == 0,
                    "Light leaked diagonally to " + across.toShortString());
        }
        BlockPos across = new BlockPos(1, 0, 1);
        float roundTheCorner = levelAcross(Set.of(BlockPos.ZERO, new BlockPos(1, 0, 0), across), across);
        float inTheOpen = levelAcross(Set.of(BlockPos.ZERO, new BlockPos(1, 0, 0), new BlockPos(0, 0, 1), across), across);
        helper.assertTrue(roundTheCorner > 0 && roundTheCorner < inTheOpen,
                "Light cut the corner of a closed block: " + roundTheCorner + " and " + inTheOpen);
    }

    public static void lightFollowsVanillaBlocks(GameTestHelper helper) {
        List<BlockState> blocks = List.of(Blocks.AIR.defaultBlockState(), Blocks.GLASS.defaultBlockState(),
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true),
                Blocks.STONE_SLAB.defaultBlockState(),
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP),
                Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE),
                Blocks.STONE_STAIRS.defaultBlockState(), Blocks.TINTED_GLASS.defaultBlockState(),
                Blocks.STONE.defaultBlockState());
        BlockPos.betweenClosed(0, 1, 0, 6, 6, 6).forEach(pos -> helper.setBlock(pos.immutable(), Blocks.STONE));
        List<BlockPos> shafts = new ArrayList<>();
        LightEngine engine = new LightEngine(new LevelLightSpace(helper.getLevel()));
        for (int i = 0; i < blocks.size(); i++) {
            BlockPos shaft = new BlockPos(1 + i % 3 * 2, 0, 1 + i / 3 * 2);
            helper.setBlock(shaft.atY(5), Blocks.LIGHT);
            helper.setBlock(shaft.atY(4), Blocks.AIR);
            helper.setBlock(shaft.atY(3), blocks.get(i));
            helper.setBlock(shaft.atY(2), Blocks.AIR);
            BlockPos source = helper.absolutePos(shaft.atY(5));
            lamp(engine, source.getX() + 0.5, source.getY() + 0.5, source.getZ() + 0.5, 14, 15);
            shafts.add(helper.absolutePos(shaft));
        }
        engine.update(0);

        LevelLightSpace space = new LevelLightSpace(helper.getLevel());
        BlockPos far = helper.absolutePos(BlockPos.ZERO).offset(100000, 0, 0);
        helper.assertValueEqual(space.block(far.getX(), far.getY(), far.getZ()), LightSpace.CLOSED,
                "a block in an unloaded chunk");
        helper.assertTrue(space.facesBlock(far.getX(), far.getY(), far.getZ(), 1, 0, 0),
                "Light passes between unloaded blocks");
        helper.assertTrue(helper.getLevel().getChunkSource().getChunkNow(far.getX() >> 4, far.getZ() >> 4) == null,
                "Asking about a block loaded its chunk");

        int bottom = helper.absolutePos(new BlockPos(0, 2, 0)).getY();
        helper.assertValueEqual(engine.level(shafts.get(2).getX(), bottom, shafts.get(2).getZ()),
                engine.level(shafts.get(0).getX(), bottom, shafts.get(0).getZ()), "level under leaves and under air");
        helper.succeedWhen(() -> {
            for (int i = 0; i < blocks.size(); i++) {
                for (int y = bottom; y <= bottom + 1; y++) {
                    BlockPos pos = shafts.get(i).atY(y);
                    boolean vanilla = helper.getLevel().getBrightness(LightLayer.BLOCK, pos) > 0;
                    helper.assertTrue(engine.level(pos.getX(), y, pos.getZ()) > 0 == vanilla,
                            blocks.get(i) + " at " + (y - bottom) + " should be " + (vanilla ? "lit" : "dark"));
                }
            }
        });
    }

    public static void lightWeakensWithDistance(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        BlockPos middle = new BlockPos(-16, -1, -16);
        lamp(engine, -15.5, -0.5, -15.5, 10, 12);
        engine.update(0);

        helper.assertValueEqual(engine.level(middle.getX(), middle.getY(), middle.getZ()), 12f, "level at the light");
        float last = 12;
        for (int distance = 1; distance <= 12; distance++) {
            Set<Float> levels = new HashSet<>();
            for (Direction direction : Direction.values()) {
                BlockPos pos = middle.relative(direction, distance);
                levels.add(engine.level(pos.getX(), pos.getY(), pos.getZ()));
            }
            helper.assertValueEqual(levels.size(), 1, "different levels at distance " + distance);
            float level = levels.iterator().next();
            helper.assertTrue(distance < 10 ? level < last && level > 0 : level == 0,
                    "Level " + level + " at distance " + distance);
            last = level;
        }
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-12, -12, -12), middle.offset(12, 12, 12))) {
            float level = engine.level(pos.getX(), pos.getY(), pos.getZ());
            helper.assertTrue(level <= 12 && (level == 0 || pos.distSqr(middle) < 100),
                    "Level " + level + " at " + pos.toShortString());
        }
    }

    public static void lightFadesInAndOut(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = new LightSource(8, 14, 0xFFFFFF, 200, 400);
        source.move(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        engine.start(source);

        assertLevelAt(helper, engine, 1000, 0);
        assertLevelAt(helper, engine, 1100, 7);
        assertLevelAt(helper, engine, 1200, 14);
        assertLevelAt(helper, engine, 1300, 14);
        source.stop();
        assertLevelAt(helper, engine, 1400, 14);
        assertLevelAt(helper, engine, 1600, 7);
        helper.assertValueEqual(engine.sources(), 1, "lights while fading out");

        Set<LightEngine.Section> changed = engine.update(1800);

        helper.assertValueEqual(engine.sources(), 0, "lights after fading out");
        helper.assertTrue(engine.level(0, 0, 0) == 0, "The faded light still shines");
        helper.assertTrue(changed.contains(new LightEngine.Section(0, 0, 0)), "The darkened section was not reported");

        lamp(engine, 0.5, 0.5, 0.5, 8, 14);
        engine.update(2000);
        engine.clear();
        helper.assertTrue(engine.sources() == 0 && engine.level(0, 0, 0) == 0, "clear() left a light behind");
    }

    public static void unmovedLightDoesNoWork(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = lamp(engine, 0.5, 0.5, 0.5, 14, 15);
        helper.assertFalse(engine.update(0).isEmpty(), "A new light changed nothing");
        int floods = engine.floods();
        int distancePasses = engine.distancePasses();

        for (int time = 100; time <= 1000; time += 100) {
            source.move(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
            source.strength(15);
            helper.assertTrue(engine.update(time).isEmpty(), "An unmoved light reported changes");
        }

        helper.assertValueEqual(engine.floods(), floods, "floods");
        helper.assertValueEqual(engine.distancePasses(), distancePasses, "distance passes");
    }

    public static void movedLightFloodsOnlyInANewBlock(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = lamp(engine, 0.5, 0.5, 0.5, 10, 15);
        engine.update(0);
        float start = engine.level(5, 0, 0);

        source.move(0.6, 0.5, 0.5, 0.6, 0.5, 0.5);
        engine.update(100);

        float moved = engine.level(5, 0, 0);
        helper.assertValueEqual(engine.floods(), 1, "floods after moving within a block");
        helper.assertValueEqual(engine.distancePasses(), 2, "distance passes after moving within a block");
        helper.assertTrue(moved > start && moved - start < 0.5f, "The level went from " + start + " to " + moved);

        source.move(1.5, 0.5, 0.5, 1.5, 0.5, 0.5);
        engine.update(200);
        helper.assertValueEqual(engine.floods(), 2, "floods after moving to a new block");

        for (int i = 1; i <= 50; i++) {
            double x = 1.5 + i * 0.05;
            source.move(x, 0.5, 0.5, x, 0.5, 0.5);
            engine.update(200 + Math.min(i, 49));
        }
        helper.assertValueEqual(engine.distancePasses(), 3, "distance passes inside 50 ms");
        engine.update(250);
        helper.assertValueEqual(engine.distancePasses(), 4, "distance passes after 50 ms");

        LightEngine fresh = new LightEngine(new MadeUpSpace(pos -> false));
        lamp(fresh, 4.0, 0.5, 0.5, 10, 15);
        fresh.update(0);
        helper.assertValueEqual(engine.level(8, 0, 0), fresh.level(8, 0, 0), "level at the final position");
    }

    public static void changedBlockUpdatesNearbyLights(GameTestHelper helper) {
        MadeUpSpace space = new MadeUpSpace(pos -> false);
        LightEngine engine = new LightEngine(space);
        lamp(engine, 0.5, 0.5, 0.5, 8, 15);
        engine.update(0);
        float open = engine.level(4, 0, 0);
        space.closed = pos -> pos.getX() == 2;

        engine.blockChanged(100, 0, 0);
        helper.assertTrue(engine.update(100).isEmpty(), "A change far away updated the light");
        helper.assertValueEqual(engine.floods(), 1, "floods after a change far away");
        helper.assertValueEqual(engine.level(4, 0, 0), open, "level after a change far away");

        engine.blockChanged(2, 0, 0);
        helper.assertFalse(engine.update(200).isEmpty(), "A new wall changed nothing");
        helper.assertValueEqual(engine.floods(), 2, "floods after a change nearby");
        helper.assertValueEqual(engine.level(4, 0, 0), 0f, "level behind the new wall");
    }

    public static void loadedChunkUpdatesNearbyLights(GameTestHelper helper) {
        MadeUpSpace space = new MadeUpSpace(pos -> pos.getX() >= 16);
        LightEngine engine = new LightEngine(space);
        lamp(engine, 14.5, 100.5, 8.5, 8, 15);
        engine.update(0);
        space.closed = pos -> false;

        engine.chunkChanged(3, 0);
        engine.chunkChanged(1, 2);
        helper.assertTrue(engine.update(100).isEmpty(), "A chunk out of reach updated the light");
        engine.chunkChanged(1, 0);
        helper.assertFalse(engine.update(120).isEmpty(), "The loaded chunk stayed dark");
        helper.assertTrue(engine.level(18, 100, 8) > 0, "No light in the loaded chunk");
        helper.assertValueEqual(engine.floods(), 2, "floods after a loaded chunk");

        space.closed = pos -> pos.getX() == 16;
        engine.blockChanged(16, 100, 8);
        helper.assertTrue(engine.update(140).isEmpty(), "The light updated twice within 50 ms");
        helper.assertFalse(engine.update(170).isEmpty(), "A change within 50 ms was lost");
        helper.assertTrue(engine.level(18, 100, 8) == 0, "The light goes through the new wall");

        MadeUpSpace corridor = new MadeUpSpace(pos -> false);
        LightEngine far = new LightEngine(corridor);
        LightSource source = new LightSource(3, 15, 0xFFFFFF, 0, 0);
        source.move(8.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        far.start(source);
        far.update(0);
        corridor.closed = pos -> pos.getX() == 3;
        far.blockChanged(3, 0, 0);
        far.update(100);
        helper.assertTrue(far.level(8, 0, 0) == 0 && far.level(2, 0, 0) > 12, "A new wall didn't pull the light back");
    }

    public static void lightCanBeStartedAgain(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = new LightSource(8, 14, 0xFFFFFF, 200, 200);
        source.move(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        engine.start(source);
        engine.update(0);
        assertLevelAt(helper, engine, 200, 14);

        source.stop();
        engine.update(300);
        assertLevelAt(helper, engine, 400, 7);
        engine.start(source);
        engine.update(500);
        helper.assertValueEqual(engine.level(0, 0, 0), 7f, "level when started again half way through the fade");
        helper.assertValueEqual(engine.sources(), 1, "lights after starting one again");
        assertLevelAt(helper, engine, 600, 14);

        source.stop();
        engine.update(700);
        engine.update(900);
        helper.assertValueEqual(engine.sources(), 0, "lights after fading out");
        engine.start(source);
        assertLevelAt(helper, engine, 1000, 0);
        assertLevelAt(helper, engine, 1200, 14);

        engine.clear();
        engine.start(source);
        engine.update(1300);
        assertLevelAt(helper, engine, 1500, 14);
    }

    public static void lightStaysOnTheNearSideOfAWall(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> pos.getX() == 3));
        LightSource source = new LightSource(8, 15, 0xFFFFFF, 0, 0);
        engine.start(source);
        int time = 0;
        for (double tip : new double[]{3.5, 5.5}) {
            source.move(tip, 0.5, 0.5, 1.5, 0.5, 0.5);
            engine.update(time += 100);
            helper.assertTrue(engine.level(2, 0, 0) >= 14, "The near side is dim with the tip at " + tip);
            helper.assertTrue(engine.level(4, 0, 0) == 0 && engine.level(5, 0, 0) == 0,
                    "The far side is lit with the tip at " + tip);
        }

        MadeUpSpace space = new MadeUpSpace(pos -> false);
        space.sealedBelow = 0;
        LightEngine above = new LightEngine(space);
        LightSource light = new LightSource(8, 15, 0xFFFFFF, 0, 0);
        light.move(0.5, -1.5, 0.5, 0.5, 1.5, 0.5);
        above.start(light);
        above.update(0);
        helper.assertTrue(above.level(0, 0, 0) > 0 && above.level(0, -1, 0) == 0,
                "The light went through a closed face");
    }

    public static void lightReportsTheSectionsThatChanged(GameTestHelper helper) {
        MadeUpSpace space = new MadeUpSpace(pos -> pos.getX() == 3 && pos.getY() < 3);
        LightEngine engine = new LightEngine(space);
        LightSource big = lamp(engine, 0.5, 0.5, 0.5, 10, 15);
        LightSource other = lamp(engine, -14.5, -2.5, 1.5, 9, 12);
        LightSource small = new LightSource(2, 3, 0xFFFFFF, 0, 0);
        small.move(1.5, 0.5, 0.5, 1.5, 0.5, 0.5);

        assertChangedSections(helper, engine, 0, "new lights");
        big.move(0.55, 0.5, 0.5, 0.55, 0.5, 0.5);
        assertChangedSections(helper, engine, 100, "a small move");
        big.move(1.5, 1.5, 0.5, 1.5, 1.5, 0.5);
        assertChangedSections(helper, engine, 200, "a move to a new block");
        engine.start(small);
        helper.assertTrue(assertChangedSections(helper, engine, 300, "a hidden light").isEmpty(),
                "A light hidden by a brighter one reported changes");
        other.strength(5);
        assertChangedSections(helper, engine, 400, "a dimmer light");
        space.closed = pos -> pos.getY() == 2;
        engine.blockChanged(0, 2, 0);
        assertChangedSections(helper, engine, 500, "a new floor");
        big.move(40.5, 1.5, 0.5, 40.5, 1.5, 0.5);
        other.stop();
        assertChangedSections(helper, engine, 600, "a far move and a removed light");

        LightEngine border = new LightEngine(new MadeUpSpace(pos -> pos.getX() == 16));
        LightSource fading = new LightSource(6, 15, 0xFFFFFF, 200, 0);
        fading.move(14.5, 8.5, 8.5, 14.5, 8.5, 8.5);
        border.start(fading);
        border.update(0);
        for (int time = 50; time <= 200; time += 50) {
            helper.assertTrue(assertChangedSections(helper, border, time, "a fade step")
                    .contains(new LightEngine.Section(1, 0, 0)), "A wall across a section border was not reported");
        }
        helper.assertValueEqual(border.clear(),
                Set.of(new LightEngine.Section(0, 0, 0), new LightEngine.Section(1, 0, 0)), "sections to redraw after clearing");
    }

    public static void lightLevelsCanBeReadDuringUpdates(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = lamp(engine, 0.2, 0.5, 0.5, 8, 15);
        engine.update(0);
        List<BlockPos> probes = new ArrayList<>();
        BlockPos.betweenClosed(-4, -1, -4, 4, 1, 4).forEach(pos -> probes.add(pos.immutable()));
        float[] first = levels(engine, probes);
        source.move(0.8, 0.5, 0.5, 0.8, 0.5, 0.5);
        engine.update(50);
        float[] second = levels(engine, probes);
        helper.assertFalse(Arrays.equals(first, second), "Both positions look the same");

        AtomicInteger passes = new AtomicInteger();
        AtomicBoolean finished = new AtomicBoolean();
        AtomicReference<String> torn = new AtomicReference<>();
        Thread reader = new Thread(() -> {
            while (!finished.get() && torn.get() == null) {
                for (int i = 0; i < probes.size(); i++) {
                    BlockPos pos = probes.get(i);
                    float level = engine.level(pos.getX(), pos.getY(), pos.getZ());
                    if (level != first[i] && level != second[i]) {
                        torn.set(level + " at " + pos.toShortString() + ", not " + first[i] + " or " + second[i]);
                    }
                }
                passes.incrementAndGet();
            }
        });
        reader.start();
        long deadline = System.nanoTime() + 2_000_000_000L;
        int updates = 0;
        while ((updates < 500 || passes.get() < 500) && torn.get() == null && System.nanoTime() < deadline) {
            double x = updates++ % 2 == 0 ? 0.2 : 0.8;
            source.move(x, 0.5, 0.5, x, 0.5, 0.5);
            engine.update(50L * updates + 50);
        }
        finished.set(true);
        try {
            reader.join(1000);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }

        helper.assertTrue(torn.get() == null, "Read a half finished level: " + torn.get());
        helper.assertTrue(passes.get() > 0 && !reader.isAlive(), "The reader did not run");
    }

    public static void movingLightsKeepToTheLimit(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        for (int i = 0; i < 20; i++) {
            lights.put(i, LAMP, still(new Vec3(i * 40 + 0.5, 0.5, 0.5), now -> true));
        }
        Vec3 farEnd = new Vec3(19 * 40, 0, 0);

        frames(lights, engine, Vec3.ZERO, 0, 400);
        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn of 20");
        helper.assertTrue(engine.blockLevel(15 * 40, 0, 0) > 0, "The 16th nearest light is dark");
        helper.assertValueEqual(engine.blockLevel(16 * 40, 0, 0), 0, "light of the 17th nearest");

        frames(lights, engine, farEnd, 500, 900);
        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn from the other end");
        helper.assertTrue(engine.blockLevel(19 * 40, 0, 0) > 0, "The nearest light is dark");
        helper.assertValueEqual(engine.blockLevel(0, 0, 0), 0, "light of the one now furthest");

        lights.put("flash", SPARK,
                still(new Vec3(19 * 40 + 0.5, 0.5, 20.5), now -> now < 1100));
        frames(lights, engine, farEnd, 1000);
        helper.assertTrue(engine.blockLevel(19 * 40, 0, 20) > 0, "The flash did not light at once");
        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn with a flash");
        frames(lights, engine, farEnd, 1100, 1500, 1900);
        helper.assertValueEqual(lights.size(), 20, "lights kept after the flash faded");
        helper.assertValueEqual(engine.blockLevel(19 * 40, 0, 20), 0, "light left by the flash");

        lights.put(19, LAMP, still(new Vec3(19 * 40 + 0.5, 0.5, 40.5), now -> true));
        frames(lights, engine, farEnd, 1910, 1950);
        helper.assertValueEqual(engine.blockLevel(19 * 40, 0, 0), 0, "light left by the one that was replaced");
        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn after replacing one");

        frames(lights, engine, Vec3.ZERO, 2000, 2400);
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0, "A light did not come back");
        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn after coming back");
    }

    public static void travellingGlowFliesToItsTarget(GameTestHelper helper) {
        Vec3 tip = new Vec3(0.5, 1.5, 0.5);
        Vec3 end = tip.add(0, 0, 12);
        AtomicInteger tips = new AtomicInteger();
        TravellingGlow bolt = new TravellingGlow(() -> tip.add(tips.getAndIncrement(), 0, 0), tip, end, 1000, 40);

        helper.assertTrue(bolt.shines(1000), "The glow never shone");
        helper.assertValueEqual(bolt.spot(1000).light(), tip, "the glow as it leaves");
        helper.assertTrue(bolt.spot(1150).light().distanceTo(tip.add(0, 0, 6)) < 0.001,
                "The glow is not half way after 150 ms, it is at " + bolt.spot(1150).light());
        helper.assertValueEqual(bolt.spot(2000).light(), end, "the glow after it arrived");
        helper.assertTrue(bolt.shines(1290) && !bolt.shines(1310), "The glow did not go out on arrival");
        helper.assertValueEqual(tips.get(), 1, "times the start was read");

        TravellingGlow close = new TravellingGlow(() -> tip, tip, tip.add(0, 0, 0.5), 0, 40);
        helper.assertTrue(close.shines(90) && !close.shines(100), "A short flight is too short to see");
    }

    public static void colouredLightStaysOffWithOtherRenderers(GameTestHelper helper) {
        for (LightMode mode : List.of(LightMode.SMOOTH, LightMode.FAST)) {
            helper.assertTrue(mode.colours(id -> false), "No colour in " + mode);
            for (String mod : List.of("sodium", "embeddium", "rubidium", "iris", "oculus", "canvas", "vulkanmod")) {
                helper.assertFalse(mode.colours(mod::equals), "Colour with " + mod);
            }
        }
        helper.assertFalse(LightMode.OFF.colours(id -> false), "Colour with the light off");
    }

    public static void lightAtlasKeepsEachFieldInItsSlot(GameTestHelper helper) {
        LightEngine walled = new LightEngine(new MadeUpSpace(pos -> pos.getX() == 3));
        LightEngine open = new LightEngine(new MadeUpSpace(pos -> false));
        lamp(walled, 0.5, 0.5, 0.5, 6, 15);
        LightSource wide = lamp(open, 100.5, 0.5, 0.5, 14, 15);
        walled.update(0);
        open.update(0);
        List<LightEngine.View> views = new ArrayList<>(walled.views());
        views.addAll(open.views());

        LightAtlas atlas = new LightAtlas();
        byte[] texture = new byte[LightAtlas.WIDTH * LightAtlas.HEIGHT * LightAtlas.DEPTH * 2];
        int[] slots = atlas.place(views, upload -> write(helper, texture, upload));
        helper.assertTrue(slots.length == 2 && slots[0] >= 0 && slots[1] >= 0 && slots[0] != slots[1],
                "slots " + Arrays.toString(slots));

        for (int w = 0; w < LightAtlas.DEPTH; w++) {
            for (int v = 0; v < LightAtlas.HEIGHT; v++) {
                for (int u = 0; u < LightAtlas.WIDTH; u++) {
                    int texel = 2 * (u + LightAtlas.WIDTH * (v + LightAtlas.HEIGHT * w));
                    int x = u - LightAtlas.u(slots[0]) - 6;
                    int y = w - 6;
                    int z = v - LightAtlas.v(slots[0]) - 6;
                    LightEngine engine = walled;
                    if (Math.max(Math.max(x, y), z) > 6 || Math.min(x, z) < -6) {
                        engine = open;
                        x = u - LightAtlas.u(slots[1]) - 14 + 100;
                        y = w - 14;
                        z = v - LightAtlas.v(slots[1]) - 14;
                        if (x < 86 || x > 114 || Math.abs(y) > 14 || Math.abs(z) > 14) {
                            helper.assertTrue(texture[texel] == 0 && texture[texel + 1] == 0,
                                    "A texel outside every light was written at " + u + " " + v + " " + w);
                            continue;
                        }
                    }
                    int level = Math.round(engine.level(x, y, z) * 16);
                    helper.assertValueEqual(texture[texel] & 0xFF, level, "level at " + x + " " + y + " " + z);
                }
            }
        }
        int near = 2 * (LightAtlas.u(slots[0]) + 8 + LightAtlas.WIDTH * (LightAtlas.v(slots[0]) + 6
                + LightAtlas.HEIGHT * 6));
        helper.assertValueEqual(texture[near + 1] & 0xFF, 255, "open mark in front of the wall");
        helper.assertValueEqual(texture[near + 3] & 0xFF, 0, "open mark of the wall");

        List<LightAtlas.Upload> uploads = new ArrayList<>();
        atlas.place(views, uploads::add);
        helper.assertValueEqual(uploads.size(), 0, "uploads of fields that did not change");
        wide.move(100.8, 0.5, 0.5, 100.8, 0.5, 0.5);
        open.update(100);
        List<LightEngine.View> moved = new ArrayList<>(walled.views());
        moved.addAll(open.views());
        atlas.place(moved, uploads::add);
        helper.assertValueEqual(uploads.size(), 1, "uploads after one light moved");
        helper.assertValueEqual(uploads.getFirst().u(), LightAtlas.u(slots[1]), "slot of the moved light");
        helper.assertValueEqual(atlas.place(open.views(), uploads::add)[0], slots[1], "slot after the other light went");

        LightEngine crowd = new LightEngine(new MadeUpSpace(pos -> false));
        for (int i = 0; i <= MovingLights.MAX_LIGHTS; i++) {
            lamp(crowd, i * 40 + 0.5, 0.5, 0.5, 4, 15);
        }
        crowd.update(0);
        int[] all = new LightAtlas().place(crowd.views(), upload -> {
        });
        helper.assertValueEqual((int) Arrays.stream(all).filter(slot -> slot >= 0).distinct().count(),
                MovingLights.MAX_LIGHTS, "slots given out");
        helper.assertValueEqual(all[MovingLights.MAX_LIGHTS], -1, "slot of one light too many");
    }

    public static void lightTintWeighsTheLights(GameTestHelper helper) {
        float night = LightColour.ambient(0, 15, 0, 0);
        float noon = LightColour.ambient(0, 15, 1, 0);
        float cave = LightColour.ambient(0, 0, 0, 0);
        float torches = LightColour.ambient(12, 0, 0, 0);
        float alone = LightColour.weights(new float[]{12}, new float[]{night})[0];

        helper.assertTrue(alone > 0.6f && alone < 1, "A dark night gives weak colour: " + alone);
        float day = LightColour.weights(new float[]{12}, new float[]{noon})[0];
        helper.assertTrue(day > 0 && day < 0.25f, "Noon gives more than a hint of colour: " + day);
        helper.assertValueEqual(LightColour.ambient(0, 0, 0, 1), noon, "ambient light with Night Vision");
        helper.assertTrue(LightColour.weights(new float[]{12}, new float[]{torches})[0]
                < LightColour.weights(new float[]{12}, new float[]{cave})[0], "Torches do not weaken the colour");

        float[] two = LightColour.weights(new float[]{12, 6}, new float[]{night, night});
        helper.assertTrue(two[0] < alone && two[1] > 0 && two[0] + two[1] < 1
                && Math.abs(two[0] - 2 * two[1]) < 0.001f, "Two lights mix as " + Arrays.toString(two));
        float[] none = LightColour.weights(new float[]{0, 0}, new float[]{cave, cave});
        helper.assertTrue(cave > 0 && none[0] == 0 && none[1] == 0, "No light gives a tint");
    }

    public static void lightTintFollowsAMover(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = lamp(engine, 0.2, 0.5, 0.5, 8, 15);
        engine.update(0);
        LightTint tint = new LightTint();
        List<LightAtlas.Upload> uploads = new ArrayList<>();
        Vec3 camera = new Vec3(0, 0, -4);
        LightEngine.View before = engine.views().getFirst();
        LightTint.Frame first = tint.frame(engine.views(), pos -> 5, camera, 1000, false, uploads::add);

        source.move(0.8, 0.5, 0.5, 0.8, 0.5, 0.5);
        engine.update(10);
        LightEngine.View after = engine.views().getFirst();
        LightTint.Frame second = tint.frame(engine.views(), pos -> 40, camera, 1016, false, uploads::add);

        Object field = before.field();
        helper.assertTrue(field == after.field(), "The light spread again within one update");
        helper.assertValueEqual(before.x(), 0.2, "view before the move");
        helper.assertValueEqual(after.x(), 0.8, "view after the move");
        helper.assertValueEqual(first.count(), 1, "lights in the frame");
        helper.assertValueEqual(first.lights()[0], 0.2f, "tint before the move");
        helper.assertValueEqual(second.lights()[0], 0.8f, "tint after the move");
        helper.assertValueEqual(second.lights()[2], 4.5f, "tint from the camera");
        helper.assertValueEqual(second.spreads()[0], 0.2f, "where the light spread from");
        helper.assertValueEqual(second.corners()[0], -8f, "corner of the field");
        helper.assertValueEqual(uploads.size(), 1, "uploads of one field");

        helper.assertValueEqual(first.tints()[3], 5f, "ambient light at first");
        helper.assertTrue(second.tints()[3] > 5 && second.tints()[3] < 15,
                "The ambient light jumped to " + second.tints()[3]);
        float settled = tint.frame(engine.views(), pos -> 40, camera, 9000, false, uploads::add).tints()[3];
        helper.assertTrue(Math.abs(settled - 40) < 0.1f, "The ambient light settled at " + settled);
    }

    public static void stoppedLightLosesItsTint(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource source = new LightSource(8, 13, 0xFF1E2E, 0, 400);
        source.move(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
        engine.start(source);
        LightTint tint = new LightTint();

        engine.update(0);
        float full = strength(helper, tint, engine, 0);
        helper.assertValueEqual(full, 13f, "strength of the tint");
        source.stop();
        engine.update(100);
        engine.update(300);
        helper.assertValueEqual(strength(helper, tint, engine, 300), 6.5f, "strength half way out");
        engine.update(600);
        helper.assertValueEqual(engine.views().size(), 0, "views of a light that went out");
        helper.assertValueEqual(tint.frame(engine.views(), pos -> 5, Vec3.ZERO, 600, false, upload -> {
        }).count(), 0, "lights in the frame");
    }

    public static void onlySmoothFlickeringLightsFlicker(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        LightSource lamp = LAMP.source();
        LightSource flash = SPARK.source();
        for (LightSource source : List.of(lamp, flash)) {
            source.move(0.5, 0.5, 0.5, 0.5, 0.5, 0.5);
            engine.start(source);
        }
        engine.update(0);
        engine.update(1000);
        LightTint tint = new LightTint();

        float lowest = 0;
        float highest = 0;
        float previous = 0;
        for (long now = 1000; now < 21000; now += 16) {
            float[] flickers = tint.frame(engine.views(), pos -> 5, Vec3.ZERO, now, true, upload -> {
            }).flickers();
            helper.assertValueEqual(flickers[1], 0f, "flicker of a steady light");
            helper.assertTrue(now == 1000 || Math.abs(flickers[0] - previous) < 0.01f,
                    "The light flashed at " + now + " ms");
            previous = flickers[0];
            lowest = Math.min(lowest, previous);
            highest = Math.max(highest, previous);
        }
        helper.assertTrue(highest > 0.01f && lowest < -0.01f && highest <= 0.05f && lowest >= -0.05f,
                "The light flickers between " + lowest + " and " + highest);
        float still = tint.frame(engine.views(), pos -> 5, Vec3.ZERO, 1500, false, upload -> {
        }).flickers()[0];
        helper.assertValueEqual(still, 0f, "flicker in Fast");
    }

    public static void colouredLightTintsAWhiteWall(GameTestHelper helper) {
        float[] red = LightColour.multiplier(SPARK.colour());
        helper.assertTrue(red[0] > 1.5f && red[0] <= 2 && red[1] < 0.5f && red[2] < 0.5f,
                "Red does not turn a white wall red: " + Arrays.toString(red));
        float[] black = LightColour.multiplier(0);
        helper.assertTrue(black[0] == 1 && black[1] == 1 && black[2] == 1, "Black gives " + Arrays.toString(black));
    }

    public static void lightsOfTwoModsDoNotReplaceEachOther(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        lights.put(new LightKey(FIRST, "lamp"), LAMP, still(new Vec3(0.5, 0.5, 0.5), now -> true));
        lights.put(new LightKey(SECOND, "lamp"), LAMP, still(new Vec3(40.5, 0.5, 0.5), now -> true));
        frames(lights, engine, Vec3.ZERO, 0, 400);

        helper.assertValueEqual(lights.size(), 2, "lights of two mods with one key");
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0 && engine.blockLevel(40, 0, 0) > 0, "One of the two is dark");
        helper.assertTrue(lights.contains(new LightKey(FIRST, "lamp")), "A key was not found by an equal one");
    }

    public static void theNearestSixteenOfAllModsAreDrawn(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        // the first mod has the even places and the second the odd ones
        for (int i = 0; i < 20; i++) {
            lights.put(new LightKey(i % 2 == 0 ? FIRST : SECOND, i / 2), LAMP,
                    still(new Vec3(i * 40 + 0.5, 0.5, 0.5), now -> true));
        }
        frames(lights, engine, Vec3.ZERO, 0, 400);

        helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "lights drawn of 20");
        for (int i = 0; i < 20; i++) {
            helper.assertTrue(engine.blockLevel(i * 40, 0, 0) > 0 == i < MovingLights.MAX_LIGHTS,
                    "Light " + i + " from the camera is wrong");
        }
    }

    public static void aGlowThatThrowsIsDropped(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        AtomicInteger calls = new AtomicInteger();
        LightGlow broken = still(new Vec3(40.5, 0.5, 0.5), now -> {
            if (now < 500) {
                calls.set(0);
                return true;
            }
            calls.incrementAndGet();
            throw new IllegalStateException("the test glow was asked to throw");
        });
        LightKey key = new LightKey(FIRST, "broken");
        lights.put(key, LAMP, broken);
        lights.put(new LightKey(SECOND, "lamp"), LAMP, still(new Vec3(0.5, 0.5, 0.5), now -> true));
        frames(lights, engine, Vec3.ZERO, 0, 400);
        helper.assertTrue(engine.blockLevel(40, 0, 0) > 0, "The light was dark before it broke");

        frames(lights, engine, Vec3.ZERO, 500, 600);
        lights.put(key, LAMP, broken);
        frames(lights, engine, Vec3.ZERO, 700);

        helper.assertValueEqual(calls.get(), 1, "calls to a glow that threw");
        helper.assertFalse(lights.contains(key), "The broken light was kept");
        helper.assertValueEqual(engine.sources(), 1, "lights drawn after one broke");
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0 && engine.blockLevel(40, 0, 0) == 0,
                "The wrong light went out");
    }

    public static void aSourceThatThrowsIsDropped(GameTestHelper helper) {
        LightRegistry<ResourceLocation> registry = new LightRegistry<>();
        List<ResourceLocation> ran = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();
        registry.eachFrame(FIRST, owner -> {
            calls.incrementAndGet();
            throw new IllegalStateException("the test source was asked to throw");
        });
        registry.eachFrame(SECOND, ran::add);
        registry.run(owner -> owner);
        registry.run(owner -> owner);

        helper.assertValueEqual(calls.get(), 1, "calls to a source that threw");
        helper.assertValueEqual(ran, List.of(SECOND, SECOND), "owners the other source was given");
    }

    public static void aLightSourceIdIsTakenOnce(GameTestHelper helper) {
        LightRegistry<ResourceLocation> registry = new LightRegistry<>();
        registry.eachFrame(FIRST, owner -> {
        });
        registry.forEntities(SECOND, entity -> true, LAMP);

        GameTestChecks.expectIllegalState(helper, () -> registry.eachFrame(FIRST, owner -> {
        }));
        GameTestChecks.expectIllegalState(helper, () -> registry.forEntities(FIRST, entity -> true, LAMP));
        GameTestChecks.expectIllegalState(helper, () -> registry.eachFrame(SECOND, owner -> {
        }));
    }

    public static void entityRulesFollowMatchingEntities(GameTestHelper helper) {
        Entity pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(2, 2, 2));
        Entity cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(5, 2, 5));
        ServerLevel level = helper.getLevel();
        LightRegistry<ResourceLocation> registry = new LightRegistry<>();
        AtomicBoolean glowing = new AtomicBoolean(true);
        AtomicInteger asked = new AtomicInteger();
        AtomicInteger thrown = new AtomicInteger();
        registry.forEntities(FIRST, entity -> {
            thrown.incrementAndGet();
            throw new IllegalStateException("the test rule was asked to throw");
        }, LAMP);
        registry.forEntities(SECOND, entity -> {
            asked.incrementAndGet();
            return entity.getType() == EntityType.PIG && glowing.get();
        }, LAMP);
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        Vec3 camera = pig.position();
        // what the client does each frame
        LongConsumer frame = now -> {
            registry.light(List.of(pig, cow), lights, level::getEntity, Entity::position);
            frames(lights, engine, camera, now);
        };

        frame.accept(0);
        asked.set(0);
        frame.accept(400);
        helper.assertValueEqual(asked.get(), 2, "times a rule was asked in a frame with two entities");
        helper.assertValueEqual(thrown.get(), 1, "calls to a rule that threw");
        helper.assertValueEqual(lights.size(), 1, "lights for one pig and one cow");
        helper.assertTrue(lights.contains(new LightKey(SECOND, pig.getId())), "The pig has no light");
        BlockPos start = pig.blockPosition();
        helper.assertTrue(lit(engine, start), "The pig is dark");

        pig.setPos(pig.getX() + 40, pig.getY(), pig.getZ());
        frame.accept(500);
        frame.accept(900);
        helper.assertTrue(lit(engine, pig.blockPosition()), "The light did not follow the pig");
        helper.assertFalse(lit(engine, start), "The light stayed where the pig was");

        glowing.set(false);
        frame.accept(1000);
        frame.accept(2000);
        frame.accept(3000);
        helper.assertValueEqual(lights.size(), 0, "lights once the pig stopped matching");

        glowing.set(true);
        frame.accept(3100);
        frame.accept(3500);
        helper.assertTrue(lit(engine, pig.blockPosition()), "The light did not come back");
        pig.discard();
        for (long now : new long[]{3600, 4600, 5600}) {
            registry.light(List.of(cow), lights, level::getEntity, Entity::position);
            frames(lights, engine, camera, now);
        }
        helper.assertValueEqual(lights.size(), 0, "lights once the pig was gone");
    }

    public static void brokenLightCodeIsLoggedOnceAnOwner(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        ResourceLocation owner = YusufCoreTest.id("logged_once");
        int before = LightFailures.logged();
        lights.put(new LightKey(owner, 1), LAMP, still(Vec3.ZERO, now -> {
            throw new NoSuchMethodError("a mod built against another version");
        }));
        lights.put(new LightKey(owner, 2), LAMP, still(Vec3.ZERO, now -> {
            throw new IllegalStateException("the test glow was asked to throw");
        }));
        frames(lights, engine, Vec3.ZERO, 0, 100);

        helper.assertValueEqual(lights.size(), 0, "broken lights left");
        helper.assertValueEqual(LightFailures.logged() - before, 1, "failures logged for one owner");

        LightRegistry<ResourceLocation> registry = new LightRegistry<>();
        registry.eachFrame(YusufCoreTest.id("linkage"), id -> {
            throw new NoSuchFieldError("a mod built against another version");
        });
        registry.run(id -> id);
        registry.run(id -> id);
        helper.assertValueEqual(LightFailures.logged() - before, 2, "failures logged with a second owner");
    }

    public static void aKeyThatChangesDoesNotBreakTheFrame(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        List<String> key = new ArrayList<>(List.of("first"));
        lights.put(new LightKey(FIRST, key), LAMP, still(Vec3.ZERO, now -> now < 500));
        frames(lights, engine, Vec3.ZERO, 0, 400);
        key.add("changed");
        frames(lights, engine, Vec3.ZERO, 450);
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0, "A light with a changed key went out");

        frames(lights, engine, Vec3.ZERO, 500, 900, 1400, 1900);
        helper.assertValueEqual(lights.size(), 0, "lights left after it stopped shining");
        helper.assertValueEqual(engine.sources(), 0, "sources left after it stopped shining");
    }

    public static void aGlowCanClearAndAddLights(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        // every one clears, so whichever is asked first, the loop still holds others which are gone
        for (int i = 0; i < 4; i++) {
            lights.put(i, LAMP, still(new Vec3(i * 40, 0, 0), now -> {
                if (now == 500) {
                    lights.clear();
                    lights.put("new", LAMP, still(Vec3.ZERO, any -> true));
                }
                return true;
            }));
        }
        frames(lights, engine, Vec3.ZERO, 0, 400, 500);
        helper.assertValueEqual(lights.size(), 1, "lights after one cleared them all");
        frames(lights, engine, Vec3.ZERO, 600, 1000);
        helper.assertValueEqual(engine.sources(), 1, "sources after one cleared them all");
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0, "The light added during the frame is dark");
    }

    public static void puttingTheSameLightEveryFrameKeepsIt(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        for (long now = 0; now <= 400; now += 50) {
            lights.put("lamp", LightStyle.of(0xFFF2E0).fade(300, 400).flickering(),
                    still(new Vec3(0.5, 0.5, 0.5), any -> true));
            frames(lights, engine, Vec3.ZERO, now);
        }
        helper.assertValueEqual(engine.level(0, 0, 0), 14f, "strength of a light put every frame");
        helper.assertValueEqual(engine.floods(), 1, "floods of a light put every frame");

        lights.put("lamp", SPARK, still(new Vec3(0.5, 0.5, 0.5), any -> true));
        frames(lights, engine, Vec3.ZERO, 450);
        helper.assertValueEqual(engine.level(0, 0, 0), 10f, "strength after the style changed");
        helper.assertValueEqual(engine.sources(), 1, "sources after the style changed");
    }

    public static void onlyDrawnLightsHoldASource(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        for (int i = 0; i < 300; i++) {
            lights.put(i, LAMP, still(new Vec3(i * 40 + 0.5, 0.5, 0.5), now -> true));
        }
        for (int i = 0; i < 3; i++) {
            frames(lights, engine, new Vec3(i * 100 * 40, 0, 0), i * 1000, i * 1000 + 400);
            helper.assertValueEqual(lights.sources(), MovingLights.MAX_LIGHTS, "sources held for 300 lights");
            helper.assertValueEqual(engine.sources(), MovingLights.MAX_LIGHTS, "sources in the engine");
        }
    }

    public static void rebuildingKeepsTheLights(GameTestHelper helper) {
        MadeUpSpace space = new MadeUpSpace(pos -> false);
        LightEngine engine = new LightEngine(space);
        MovingLights lights = new MovingLights();
        lights.put("lamp", LAMP, still(new Vec3(0.5, 0.5, 0.5), now -> true));
        frames(lights, engine, Vec3.ZERO, 0, 400);

        space.closed = pos -> pos.getX() == 3;
        engine.rebuild();
        frames(lights, engine, Vec3.ZERO, 500);
        helper.assertValueEqual(engine.level(0, 0, 0), 14f, "strength after a rebuild, with no new fade in");
        helper.assertValueEqual(engine.blockLevel(5, 0, 0), 0, "light through the new wall");
        helper.assertValueEqual(lights.size(), 1, "lights after a rebuild");
    }

    public static void aRemovedLightFadesOut(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        LightGlow glow = still(new Vec3(0.5, 0.5, 0.5), now -> true);
        lights.put("lamp", LAMP, glow);
        lights.remove("nothing");
        frames(lights, engine, Vec3.ZERO, 0, 400);
        lights.remove("lamp");
        frames(lights, engine, Vec3.ZERO, 500, 700);
        helper.assertValueEqual(engine.level(0, 0, 0), 7f, "strength half way out");
        frames(lights, engine, Vec3.ZERO, 900, 1400);
        helper.assertFalse(lights.contains("lamp"), "The removed light was kept");
        helper.assertValueEqual(engine.sources(), 0, "sources after removing");
    }

    public static void lightsWaitWhileNothingIsDrawn(GameTestHelper helper) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> false));
        MovingLights lights = new MovingLights();
        lights.put("stays", LAMP, still(new Vec3(0.5, 0.5, 0.5), now -> true));
        lights.put("ends", LAMP, still(new Vec3(40.5, 0.5, 0.5), now -> now < 500));
        frames(lights, engine, Vec3.ZERO, 0, 400);
        engine.clear();
        lights.rest(450);
        lights.put("put while off", LAMP, still(new Vec3(80.5, 0.5, 0.5), now -> true));
        for (long now : new long[]{600, 1100, 1600}) {
            lights.rest(now);
        }

        helper.assertValueEqual(lights.size(), 2, "lights kept while nothing is drawn");
        helper.assertValueEqual(lights.sources(), 0, "sources while nothing is drawn");
        frames(lights, engine, Vec3.ZERO, 1700, 2100);
        helper.assertTrue(engine.blockLevel(0, 0, 0) > 0 && engine.blockLevel(80, 0, 0) > 0, "A light did not come back");
        helper.assertValueEqual(engine.blockLevel(40, 0, 0), 0, "light of the one that ended");
    }

    public static void aLightStyleIsCheckedAndCompared(GameTestHelper helper) {
        LightStyle style = LightStyle.of(0xFF8A2A).radius(10).strength(13).fade(200, 600).flickering();
        helper.assertTrue(style.equals(LightStyle.of(0).colour(0xFF8A2A).flickering().fade(200, 600).strength(13)
                .radius(10)) && style.hashCode() == style.radius(10).hashCode(), "Equal styles differ");
        helper.assertFalse(style.equals(style.strength(12)), "Different styles are equal");
        List<Runnable> wrong = List.of(() -> style.radius(0), () -> style.radius(15), () -> style.strength(0),
                () -> style.strength(16), () -> style.colour(-1), () -> style.colour(0x1000000),
                () -> style.fade(-1, 0), () -> style.fade(0, -1));
        for (Runnable change : wrong) {
            try {
                change.run();
                helper.fail("A value out of range was taken");
            } catch (IllegalArgumentException expected) {
            }
        }
    }

    public static void aSettingsFileThatCannotBeReadIsLeftAlone(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("yusufcore");
            Path file = folder.resolve("yusufcore-client.properties");
            String broken = "movingLight=\\uZZZZ";
            Files.writeString(file, broken);

            helper.assertTrue(LightMode.saveIfAbsent(file, LightMode.OFF), "Nothing was imported");
            LightMode.save(file, LightMode.FAST);
            ClientSettings.save(file, "other", "value");

            helper.assertValueEqual(Files.readString(file), broken, "the file that could not be read");
            helper.assertValueEqual(LightMode.load(file), LightMode.FAST, "mode kept in memory");
            helper.assertValueEqual(ClientSettings.get(file, "other"), Optional.of("value"), "key kept in memory");
            Files.delete(file);
            Files.delete(folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void anImportedModeNeverReplacesAChosenOne(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("yusufcore");
            Path file = folder.resolve("yusufcore-client.properties");
            helper.assertTrue(LightMode.saveIfAbsent(file, LightMode.OFF), "Nothing was imported");
            helper.assertFalse(LightMode.saveIfAbsent(file, LightMode.FAST), "A second import was taken");
            helper.assertValueEqual(LightMode.load(file), LightMode.OFF, "mode after two imports");
            Files.delete(file);
            Files.delete(folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void twoThreadsSavingSettingsKeepBoth(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("yusufcore");
            Path file = folder.resolve("yusufcore-client.properties");
            List<Thread> threads = new ArrayList<>();
            for (String key : List.of("first", "second")) {
                threads.add(new Thread(() -> {
                    for (int i = 0; i < 100; i++) {
                        ClientSettings.save(file, key + i, "value");
                    }
                }));
            }
            threads.forEach(Thread::start);
            for (Thread thread : threads) {
                thread.join(10_000);
            }

            helper.assertValueEqual(ClientSettings.load(file).size(), 200, "keys saved by two threads");
            try (Stream<Path> left = Files.list(folder)) {
                helper.assertValueEqual(left.toList(), List.of(file), "files in the folder");
            }
            Files.delete(file);
            Files.delete(folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    public static void aTimedGlowEndsOnTime(GameTestHelper helper) {
        AtomicReference<LightSpot> at = new AtomicReference<>(new LightSpot(Vec3.ZERO, Vec3.ZERO));
        TimedGlow glow = new TimedGlow(at::get, 100);

        helper.assertTrue(glow.shines(99) && !glow.shines(100), "The glow did not end on time");
        helper.assertTrue(glow.spot(0) == at.get(), "The glow is not at its spot");
        at.set(null);
        helper.assertTrue(!glow.shines(0) && glow.spot(0) == null, "A glow with nothing to follow still shines");
    }

    public static void theMovingLightSettingIsKept(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("yusufcore");
            Path file = folder.resolve("config").resolve("yusufcore-client.properties");
            helper.assertValueEqual(LightMode.load(file), LightMode.SMOOTH, "mode without a file");
            helper.assertFalse(LightMode.isSaved(file), "A mode was saved before anyone chose one");

            for (LightMode mode : LightMode.values()) {
                LightMode.save(file, mode);
                helper.assertValueEqual(LightMode.load(file), mode, "mode after saving " + mode);
                helper.assertTrue(LightMode.isSaved(file), "The saved mode was not found");
            }
            Files.writeString(file, "movingLight=sparkly");
            helper.assertValueEqual(LightMode.load(file), LightMode.SMOOTH, "mode from a file with a wrong word");
            Files.writeString(file, "movingLight=\\uZZZZ");
            helper.assertValueEqual(LightMode.load(file), LightMode.SMOOTH, "mode from a broken file");

            helper.assertValueEqual(LightMode.SMOOTH.next(), LightMode.FAST, "after smooth");
            helper.assertValueEqual(LightMode.FAST.next(), LightMode.OFF, "after fast");
            helper.assertValueEqual(LightMode.OFF.next(), LightMode.SMOOTH, "after off");

            Files.writeString(file, "other=kept");
            LightMode.save(file, LightMode.FAST);
            helper.assertValueEqual(ClientSettings.get(file, "other"), Optional.of("kept"), "another key");
            ClientSettings.save(file, "other", "changed");
            helper.assertValueEqual(LightMode.load(file), LightMode.FAST, "mode after saving another key");

            Files.delete(file);
            Files.delete(file.getParent());
            Files.delete(folder);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static boolean lit(LightEngine engine, BlockPos pos) {
        return engine.blockLevel(pos.getX(), pos.getY(), pos.getZ()) > 0;
    }

    private static LightSource lamp(LightEngine engine, double x, double y, double z, float radius, int strength) {
        LightSource source = new LightSource(radius, strength, 0xFFFFFF, 0, 0);
        source.move(x, y, z, x, y, z);
        engine.start(source);
        return source;
    }

    private static float levelAcross(Set<BlockPos> open, BlockPos target) {
        LightEngine engine = new LightEngine(new MadeUpSpace(pos -> !open.contains(pos)));
        lamp(engine, 0.5, 0.5, 0.5, 8, 15);
        engine.update(0);
        return engine.level(target.getX(), target.getY(), target.getZ());
    }

    private static void assertLevelAt(GameTestHelper helper, LightEngine engine, long time, float expected) {
        engine.update(time);
        helper.assertValueEqual(engine.level(0, 0, 0), expected, "level at " + time + " ms");
    }

    private static float[] levels(LightEngine engine, List<BlockPos> positions) {
        float[] levels = new float[positions.size()];
        for (int i = 0; i < levels.length; i++) {
            BlockPos pos = positions.get(i);
            levels[i] = engine.level(pos.getX(), pos.getY(), pos.getZ());
        }
        return levels;
    }

    private static Set<LightEngine.Section> assertChangedSections(GameTestHelper helper, LightEngine engine,
                                                                  long time, String step) {
        List<BlockPos> positions = new ArrayList<>();
        BlockPos.betweenClosed(-32, -16, -16, 63, 15, 15).forEach(pos -> positions.add(pos.immutable()));
        int[] before = positions.stream().mapToInt(pos -> engine.blockLevel(pos.getX(), pos.getY(), pos.getZ())).toArray();
        Set<LightEngine.Section> changed = engine.update(time);

        Set<LightEngine.Section> expected = new HashSet<>();
        for (int i = 0; i < positions.size(); i++) {
            BlockPos pos = positions.get(i);
            if (before[i] != engine.blockLevel(pos.getX(), pos.getY(), pos.getZ())) {
                BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1)).forEach(near ->
                        expected.add(new LightEngine.Section(near.getX() >> 4, near.getY() >> 4, near.getZ() >> 4)));
            }
        }
        helper.assertValueEqual(changed, expected, "changed sections after " + step);
        return changed;
    }

    private static float strength(GameTestHelper helper, LightTint tint, LightEngine engine, long now) {
        LightTint.Frame frame = tint.frame(engine.views(), pos -> 5, Vec3.ZERO, now, false, upload -> {
        });
        helper.assertValueEqual(frame.count(), 1, "lights in the frame at " + now + " ms");
        return frame.spreads()[3];
    }

    private static void write(GameTestHelper helper, byte[] texture, LightAtlas.Upload upload) {
        int side = upload.side();
        helper.assertValueEqual(upload.texels().length, 2 * side * side * side, "bytes in an upload");
        for (int w = 0; w < side; w++) {
            for (int v = 0; v < side; v++) {
                System.arraycopy(upload.texels(), 2 * side * (v + side * w), texture, 2 * (upload.u()
                        + LightAtlas.WIDTH * (upload.v() + v + LightAtlas.HEIGHT * w)), 2 * side);
            }
        }
    }

    private static LightGlow still(Vec3 position, LongPredicate shines) {
        return new LightGlow() {
            @Override
            public boolean shines(long now) {
                return shines.test(now);
            }

            @Override
            public LightSpot spot(long now) {
                return new LightSpot(position, position);
            }
        };
    }

    private static void frames(MovingLights lights, LightEngine engine, Vec3 camera, long... times) {
        for (long now : times) {
            lights.frame(engine, now, camera, false);
            engine.update(now);
        }
    }

    private static final class MadeUpSpace implements LightSpace {
        private Predicate<BlockPos> closed;
        private int sealedBelow = Integer.MIN_VALUE;

        private MadeUpSpace(Predicate<BlockPos> closed) {
            this.closed = closed;
        }

        @Override
        public int block(int x, int y, int z) {
            if (closed.test(new BlockPos(x, y, z))) {
                return CLOSED;
            }
            return y == sealedBelow ? SHAPED : 0;
        }

        @Override
        public boolean facesBlock(int x, int y, int z, int dx, int dy, int dz) {
            return dy != 0 && Math.min(y, y + dy) == sealedBelow - 1;
        }
    }
}
