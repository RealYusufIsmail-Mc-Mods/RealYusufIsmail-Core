package io.github.realyusufismail.yusufcore.client.light;

import io.github.realyusufismail.yusufcore.light.LevelLightSpace;
import io.github.realyusufismail.yusufcore.light.LightAtlas;
import io.github.realyusufismail.yusufcore.light.LightColour;
import io.github.realyusufismail.yusufcore.light.LightEngine;
import io.github.realyusufismail.yusufcore.light.LightMode;
import io.github.realyusufismail.yusufcore.light.LightRegistry;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** The state behind {@link ClientLights}, and what the core's mixins call. All of it but block light is render thread only. */
@ApiStatus.Internal
public final class LightRendering {
    static final MovingLights LIGHTS = new MovingLights();
    static final LightRegistry<LightFrame> REGISTRY = new LightRegistry<>();
    private static final LightTint TINT = new LightTint();
    private static ClientLevel level;
    private static volatile LightEngine engine;
    private static Camera camera;

    private LightRendering() {
    }

    /** A frame is about to be drawn. */
    public static void frame(LevelRenderer renderer, Camera view) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null) {
            return;
        }
        follow(current);
        LightEngine drawing = engine;
        Set<LightEngine.Section> changed;
        LightMode mode = ClientLights.mode();
        if (mode == LightMode.OFF) {
            LIGHTS.rest(Util.getMillis());
            changed = drawing.clear();
        } else {
            camera = view;
            long now = Util.getMillis();
            REGISTRY.run(owner -> new LightFrame(owner, current, view, now));
            REGISTRY.light(current.entitiesForRendering(), LIGHTS, LightRendering::find, LightRendering::middle);
            LIGHTS.frame(drawing, now, view.getPosition(), mode == LightMode.FAST);
            changed = drawing.update(now);
        }
        // a mod's code may have left the level while it ran
        if (engine != drawing) {
            return;
        }
        for (LightEngine.Section section : changed) {
            if (section.y() >= current.getMinSection() && section.y() < current.getMaxSection()) {
                renderer.setSectionDirty(section.x(), section.y(), section.z());
            }
        }
    }

    /** Draws the colour. */
    public static void tint(double x, double y, double z, Matrix4f frustumMatrix, Matrix4f projectionMatrix) {
        if (engine == null || engine.sources() == 0 || TintPass.failed()
                || !ClientLights.mode().colours(Services.PLATFORM::isModLoaded)) {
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
                ? GameRenderer.getNightVisionScale(viewer, ClientLights.partialTick(viewer)) : 0;
        List<LightAtlas.Upload> uploads = new ArrayList<>();
        LightTint.Frame frame = TINT.frame(views, pos -> LightColour.ambient(level.getBrightness(LightLayer.BLOCK, pos),
                        level.getBrightness(LightLayer.SKY, pos), daylight, nightVision),
                new Vec3(x, y, z), Util.getMillis(), ClientLights.mode() == LightMode.SMOOTH, uploads::add);
        TintPass.draw(frame, uploads, frustumMatrix, projectionMatrix, Minecraft.getInstance().getMainRenderTarget());
    }

    /** The vanilla block light, raised by ours. Any thread. */
    public static int blockLight(int vanilla, BlockPos pos) {
        LightEngine current = engine;
        return current == null ? vanilla
                : Math.max(vanilla, current.blockLevel(pos.getX(), pos.getY(), pos.getZ()));
    }

    public static int entityLight(Entity entity, float partialTick) {
        if (engine == null || entity.level() != level || engine.sources() == 0) {
            return 0;
        }
        return blockLight(0, BlockPos.containing(entity.getLightProbePosition(partialTick)));
    }

    public static void blockChanged(BlockGetter changed, BlockPos pos) {
        if (changed == level && engine != null) {
            engine.blockChanged(pos.getX(), pos.getY(), pos.getZ());
        }
    }

    public static void chunkChanged(ClientLevel changed, ChunkPos pos) {
        if (changed == level && engine != null) {
            engine.chunkChanged(pos.x, pos.z);
        }
    }

    /** The renderer starts over, as for F3+A or a resource reload. The lights carry on. */
    public static void rebuild() {
        if (engine != null) {
            engine.rebuild();
        }
        TINT.clear();
    }

    /** The level changes or is left: every light goes. Sources and rules stay. */
    public static void levelChanged() {
        engine = null;
        level = null;
        LIGHTS.clear();
        TINT.clear();
    }

    static void follow(ClientLevel current) {
        if (current != level) {
            levelChanged();
            level = current;
            engine = new LightEngine(new LevelLightSpace(current));
        }
    }

    static Entity find(int id) {
        ClientLevel current = level;
        return current == null ? null : current.getEntity(id);
    }

    static Vec3 middle(Entity entity) {
        return entity.getPosition(ClientLights.partialTick(entity)).add(0, entity.getBbHeight() / 2, 0);
    }
}
