package io.github.realyusufismail.yusufcore.client.light;

import io.github.realyusufismail.yusufcore.light.EntityGlow;
import io.github.realyusufismail.yusufcore.light.LevelLightSpace;
import io.github.realyusufismail.yusufcore.light.LightAtlas;
import io.github.realyusufismail.yusufcore.light.LightColour;
import io.github.realyusufismail.yusufcore.light.LightEngine;
import io.github.realyusufismail.yusufcore.light.LightKey;
import io.github.realyusufismail.yusufcore.light.LightMode;
import io.github.realyusufismail.yusufcore.light.LightRegistry;
import io.github.realyusufismail.yusufcore.light.LightStyle;
import io.github.realyusufismail.yusufcore.light.LightTint;
import io.github.realyusufismail.yusufcore.light.MovingLights;
import io.github.realyusufismail.yusufcore.platform.Services;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Moving, coloured light for any mod, drawn on this client only. Registering is safe from mod constructors on
 * any thread. Everything else, such as {@link #put}, {@link #contains} and the mode, is render thread only.
 */
public final class ClientLights {
    private static final MovingLights LIGHTS = new MovingLights();
    private static final LightRegistry<LightFrame> REGISTRY = new LightRegistry<>();
    private static final LightTint TINT = new LightTint();
    private static ClientLevel level;
    private static volatile LightEngine engine;
    private static LightMode mode;
    private static Camera camera;

    private ClientLights() {
    }

    /**
     * Adds a light, replacing this owner's light with the same key. It is ignored outside a world and while the
     * mode is {@link LightMode#OFF}.
     *
     * @param owner your mod's, so that two mods never replace each other's lights
     * @param key   anything unique among your lights
     */
    public static void put(ResourceLocation owner, Object key, LightStyle style, MovingLights.Glow glow) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null || mode() == LightMode.OFF) {
            return;
        }
        follow(current);
        LIGHTS.put(new LightKey(owner, key), style, glow);
    }

    /** True from {@link #put} until the light has finished fading out. */
    public static boolean contains(ResourceLocation owner, Object key) {
        return LIGHTS.contains(new LightKey(owner, key));
    }

    /**
     * Calls the source once a frame, before the lights move, so it can add lights from your mod's own state.
     * It is not called while the mode is off. A source that throws is logged and dropped.
     *
     * @throws IllegalStateException if the id is taken
     */
    public static void eachFrame(ResourceLocation id, Consumer<LightFrame> source) {
        REGISTRY.eachFrame(id, source);
    }

    /**
     * A light at the middle of each entity of a type, while it is there. The type is read when first needed, so a
     * {@code RegistryObject} can be passed.
     *
     * @throws IllegalStateException if the id is taken
     */
    public static void forEntities(ResourceLocation id, Supplier<? extends EntityType<?>> type, LightStyle style) {
        REGISTRY.forEntities(id, entity -> entity.getType() == type.get(), style);
    }

    /** As the other {@code forEntities}, for each entity that matches, for as long as it matches. */
    public static void forEntities(ResourceLocation id, Predicate<? super Entity> matches, LightStyle style) {
        REGISTRY.forEntities(id, matches, style);
    }

    /** A glow at the middle of an entity of the current level, until the entity is gone. */
    public static MovingLights.Glow entityGlow(Entity entity) {
        int id = entity.getId();
        return new EntityGlow(() -> find(id), ClientLights::middle);
    }

    /** How far this frame is between the entity's last tick and its next. */
    public static float partialTick(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean moving = minecraft.level == null || !minecraft.level.tickRateManager().isEntityFrozen(entity);
        return minecraft.getTimer().getGameTimeDeltaPartialTick(moving);
    }

    public static LightMode mode() {
        if (mode == null) {
            mode = LightMode.load(settings());
        }
        return mode;
    }

    public static void setMode(LightMode newMode) {
        mode = newMode;
        LightMode.save(settings(), mode);
    }

    public static void cycleMode() {
        setMode(mode().next());
    }

    /** False until someone chooses a mode, so a mod can import its own older setting once. */
    public static boolean hasSavedMode() {
        return LightMode.isSaved(settings());
    }

    /** For the core's mixins: a frame is about to be drawn. */
    public static void frame(LevelRenderer renderer, Camera view) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null) {
            return;
        }
        follow(current);
        Set<LightEngine.Section> changed;
        if (mode() == LightMode.OFF) {
            LIGHTS.clear();
            changed = engine.clear();
        } else {
            camera = view;
            long now = Util.getMillis();
            REGISTRY.run(owner -> new LightFrame(owner, current, view, now));
            REGISTRY.light(current.entitiesForRendering(), LIGHTS, ClientLights::find, ClientLights::middle);
            LIGHTS.frame(engine, now, view.getPosition(), mode == LightMode.FAST);
            changed = engine.update(now);
        }
        for (LightEngine.Section section : changed) {
            if (section.y() >= current.getMinSection() && section.y() < current.getMaxSection()) {
                renderer.setSectionDirty(section.x(), section.y(), section.z());
            }
        }
    }

    /** For the core's mixins: draws the colour. */
    public static void tint(double x, double y, double z, Matrix4f frustumMatrix, Matrix4f projectionMatrix) {
        if (engine == null || engine.sources() == 0 || TintPass.failed()
                || !mode().colours(Services.PLATFORM::isModLoaded)) {
            return;
        }
        // the fog there is thick enough to hide the blocks this would colour
        FogType fluid = camera.getFluidInCamera();
        if (fluid == FogType.LAVA || fluid == FogType.POWDER_SNOW) {
            return;
        }
        List<LightEngine.View> views = engine.views();
        if (views.isEmpty()) {
            return;
        }
        float daylight = (level.getSkyDarken(1) - 0.2f) / 0.8f;
        LocalPlayer viewer = Minecraft.getInstance().player;
        float nightVision = viewer != null && viewer.hasEffect(MobEffects.NIGHT_VISION)
                ? GameRenderer.getNightVisionScale(viewer, partialTick(viewer)) : 0;
        List<LightAtlas.Upload> uploads = new ArrayList<>();
        LightTint.Frame frame = TINT.frame(views, pos -> LightColour.ambient(level.getBrightness(LightLayer.BLOCK, pos),
                        level.getBrightness(LightLayer.SKY, pos), daylight, nightVision),
                new Vec3(x, y, z), Util.getMillis(), mode == LightMode.SMOOTH, uploads::add);
        TintPass.draw(frame, uploads, frustumMatrix, projectionMatrix, Minecraft.getInstance().getMainRenderTarget());
    }

    /** For the core's mixins: the vanilla block light, raised by ours. Any thread. */
    public static int blockLight(int vanilla, BlockPos pos) {
        LightEngine current = engine;
        return current == null ? vanilla
                : Math.max(vanilla, current.blockLevel(pos.getX(), pos.getY(), pos.getZ()));
    }

    /** For the core's mixins. */
    public static int entityLight(Entity entity, float partialTick) {
        if (engine == null || entity.level() != level || engine.sources() == 0) {
            return 0;
        }
        return blockLight(0, BlockPos.containing(entity.getLightProbePosition(partialTick)));
    }

    /** For the core's mixins. */
    public static void blockChanged(BlockGetter changed, BlockPos pos) {
        if (changed == level && engine != null) {
            engine.blockChanged(pos.getX(), pos.getY(), pos.getZ());
        }
    }

    /** For the core's mixins. */
    public static void chunkChanged(ClientLevel changed, ChunkPos pos) {
        if (changed == level && engine != null) {
            engine.chunkChanged(pos.x, pos.z);
        }
    }

    /** For the core's mixins: drops every light. Sources and rules stay. */
    public static void reset() {
        engine = null;
        level = null;
        LIGHTS.clear();
        TINT.clear();
    }

    private static void follow(ClientLevel current) {
        if (current != level) {
            reset();
            level = current;
            engine = new LightEngine(new LevelLightSpace(current));
        }
    }

    private static Entity find(int id) {
        return level.getEntity(id);
    }

    private static Vec3 middle(Entity entity) {
        return entity.getPosition(partialTick(entity)).add(0, entity.getBbHeight() / 2, 0);
    }

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("yusufcore-client.properties");
    }
}
