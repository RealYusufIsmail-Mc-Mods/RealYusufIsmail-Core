package io.github.realyusufismail.yusufcore.client.light;

import io.github.realyusufismail.yusufcore.light.EntityGlow;
import io.github.realyusufismail.yusufcore.light.LightGlow;
import io.github.realyusufismail.yusufcore.light.LightKey;
import io.github.realyusufismail.yusufcore.light.LightMode;
import io.github.realyusufismail.yusufcore.light.LightStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Moving, coloured light for any mod, drawn on this client only. Registering and {@link #importMode} are safe
 * from mod constructors on any thread. Everything else, such as {@link #put}, is render thread only.
 */
public final class ClientLights {
    private static LightMode mode;

    private ClientLights() {
    }

    /**
     * Adds a light. If this owner already has one with this key and an equal style, that light carries on with
     * the new glow, so it is fine to call this every frame. With a different style the old light is replaced.
     * It is ignored outside a world. While the mode is {@link LightMode#OFF} it is kept but not drawn.
     *
     * @param owner your mod's, so that two mods never replace each other's lights
     * @param key   anything unique among your lights, which does not change while it is in use
     */
    public static void put(ResourceLocation owner, Object key, LightStyle style, LightGlow glow) {
        ClientLevel current = Minecraft.getInstance().level;
        if (current == null) {
            return;
        }
        LightRendering.follow(current);
        LightRendering.LIGHTS.put(new LightKey(owner, key), style, glow);
    }

    /** True from {@link #put} until the light has finished fading out. */
    public static boolean contains(ResourceLocation owner, Object key) {
        return LightRendering.LIGHTS.contains(new LightKey(owner, key));
    }

    /** Fades a light out, as if its glow had stopped shining. Nothing happens if there is none. */
    public static void remove(ResourceLocation owner, Object key) {
        LightRendering.LIGHTS.remove(new LightKey(owner, key));
    }

    /**
     * Calls the source once a frame, before the lights move, so it can add lights from your mod's own state.
     * It is not called while the mode is off. A source that throws is logged and dropped.
     *
     * @throws IllegalStateException if the id is taken
     */
    public static void eachFrame(ResourceLocation id, Consumer<LightFrame> source) {
        LightRendering.REGISTRY.eachFrame(id, source);
    }

    /**
     * A light at the middle of each entity of a type, while it is there. The type is read when first needed, so a
     * {@code RegistryObject} can be passed.
     *
     * @throws IllegalStateException if the id is taken
     */
    public static void forEntities(ResourceLocation id, Supplier<? extends EntityType<?>> type, LightStyle style) {
        Objects.requireNonNull(type, "type");
        LightRendering.REGISTRY.forEntities(id, entity -> entity.getType() == type.get(), style);
    }

    /** As the other {@code forEntities}, for each entity that matches, for as long as it matches. */
    public static void forEntities(ResourceLocation id, Predicate<? super Entity> matches, LightStyle style) {
        LightRendering.REGISTRY.forEntities(id, matches, style);
    }

    /** A glow at the middle of an entity of the current level, until the entity is gone. */
    public static LightGlow entityGlow(Entity entity) {
        int id = entity.getId();
        return new EntityGlow(() -> LightRendering.find(id), LightRendering::middle);
    }

    /** How far this frame is between the entity's last tick and its next. */
    public static float partialTick(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean moving = minecraft.level == null || !minecraft.level.tickRateManager().isEntityFrozen(entity);
        return minecraft.getTimer().getGameTimeDeltaPartialTick(moving);
    }

    public static synchronized LightMode mode() {
        if (mode == null) {
            mode = LightMode.load(settings());
        }
        return mode;
    }

    public static synchronized void setMode(LightMode newMode) {
        mode = Objects.requireNonNull(newMode, "mode");
        LightMode.save(settings(), mode);
    }

    public static synchronized void cycleMode() {
        setMode(mode().next());
    }

    /**
     * Sets the mode only if none was ever saved, so a mod can bring over its own older setting. Call it at any
     * time, such as from your client init.
     */
    public static synchronized void importMode(LightMode oldMode) {
        if (LightMode.saveIfAbsent(settings(), Objects.requireNonNull(oldMode, "mode"))) {
            mode = oldMode;
        }
    }

    private static Path settings() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("yusufcore-client.properties");
    }
}
