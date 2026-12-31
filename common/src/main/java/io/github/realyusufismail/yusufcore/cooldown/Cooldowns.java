package io.github.realyusufismail.yusufcore.cooldown;

import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cooldowns for each player and id, measured in game ticks. Make one instance for your mod, keep it in
 * a static field and use it on the server. Times are {@code level.getGameTime()}.
 *
 * <p>The core forgets a player's cooldowns when they leave the server, and all cooldowns when the server
 * stops. They are not saved to disk.
 */
public final class Cooldowns {
    // Weak, so an instance its mod has dropped is not kept alive by the core.
    private static final Set<Cooldowns> INSTANCES = Collections.newSetFromMap(new WeakHashMap<>());

    private final Map<UUID, Map<ResourceLocation, Cooldown>> players = new ConcurrentHashMap<>();

    private record Cooldown(long start, int ticks) {
        long remaining(long now) {
            // Game time before the start means the world's time was reset, so the cooldown is over.
            if (now < start) {
                return 0;
            }
            return Math.max(0, ticks - (now - start));
        }
    }

    public Cooldowns() {
        synchronized (INSTANCES) {
            INSTANCES.add(this);
        }
    }

    /** Starts or restarts a cooldown. Zero or negative ticks leaves it ready. */
    public void start(UUID player, ResourceLocation id, long now, int ticks) {
        players.computeIfAbsent(player, key -> new ConcurrentHashMap<>()).put(id, new Cooldown(now, ticks));
    }

    public boolean isReady(UUID player, ResourceLocation id, long now) {
        return remaining(player, id, now) == 0;
    }

    /** Ticks left, or 0 if ready. */
    public long remaining(UUID player, ResourceLocation id, long now) {
        Cooldown cooldown = players.getOrDefault(player, Map.of()).get(id);
        return cooldown == null ? 0 : cooldown.remaining(now);
    }

    /** Makes one of a player's cooldowns ready. */
    public void clear(UUID player, ResourceLocation id) {
        Map<ResourceLocation, Cooldown> cooldowns = players.get(player);
        if (cooldowns != null) {
            cooldowns.remove(id);
        }
    }

    /** Makes all of a player's cooldowns ready. */
    public void clear(UUID player) {
        players.remove(player);
    }

    /** For the core's loader modules: a player left the server. */
    public static void forgetPlayer(UUID player) {
        synchronized (INSTANCES) {
            INSTANCES.forEach(instance -> instance.clear(player));
        }
    }

    /** For the core's loader modules: the server stopped. */
    public static void forgetEveryone() {
        synchronized (INSTANCES) {
            INSTANCES.forEach(instance -> instance.players.clear());
        }
    }
}
