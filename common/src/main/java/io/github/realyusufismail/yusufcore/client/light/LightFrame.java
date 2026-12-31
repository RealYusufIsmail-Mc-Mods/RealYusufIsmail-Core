package io.github.realyusufismail.yusufcore.client.light;

import io.github.realyusufismail.yusufcore.light.LightGlow;
import io.github.realyusufismail.yusufcore.light.LightStyle;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

/**
 * One frame, as a source registered with {@link ClientLights#eachFrame} sees it.
 *
 * @param owner the source's id, which its lights are kept under
 * @param now   {@code Util.getMillis()} for this frame
 */
public record LightFrame(ResourceLocation owner, ClientLevel level, Camera camera, long now) {
    public float partialTick(Entity entity) {
        return ClientLights.partialTick(entity);
    }

    public boolean contains(Object key) {
        return ClientLights.contains(owner, key);
    }

    public void put(Object key, LightStyle style, LightGlow glow) {
        ClientLights.put(owner, key, style, glow);
    }

    public void remove(Object key) {
        ClientLights.remove(owner, key);
    }
}
