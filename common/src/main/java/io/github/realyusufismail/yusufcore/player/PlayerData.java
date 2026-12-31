package io.github.realyusufismail.yusufcore.player;

import com.mojang.serialization.DataResult;
import io.github.realyusufismail.yusufcore.YusufCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * For the core's mixins: one player's data on the server. Mods use {@link PlayerDataType}.
 *
 * <p>Nothing that was saved is thrown away. Ids nobody registered are written back as they were. A value
 * the codec cannot fully read stays where it was until the mod sets a new one, and a copy is kept under
 * {@code unreadable}: up to {@value #MAX_SET_ASIDE} for each id, the oldest and the newest ones.
 */
public final class PlayerData {
    private static final String ROOT = YusufCore.MOD_ID;
    // Never an id: ids contain a colon.
    private static final String UNREADABLE = "unreadable";
    private static final String VALUE = "value";
    // Without a limit, a value that fails in a new way each time would grow the file at every login.
    private static final int MAX_SET_ASIDE = 8;

    /** Values read or set since loading. */
    private final Map<PlayerDataType<?>, Object> values = new LinkedHashMap<>();
    /** The last good saved form of each id. */
    private final Map<String, Tag> stored = new LinkedHashMap<>();
    private CompoundTag unreadable = new CompoundTag();
    /** What each client watching this player was last sent. */
    final Map<ServerPlayer, PlayerSync.Sent> sent = new IdentityHashMap<>();

    public static PlayerData of(Player player) {
        return ((PlayerDataHolder) player).yusufcore$playerData();
    }

    @SuppressWarnings("unchecked")
    <T> T get(PlayerDataType<T> type) {
        Object value = values.get(type);
        return value == null ? type.createDefault() : (T) value;
    }

    <T> void set(PlayerDataType<T> type, T value) {
        values.put(type, value);
    }

    /** Replaces everything with what the player's tag holds. */
    public void load(CompoundTag playerTag, Player player) {
        CompoundTag root = playerTag.getCompound(ROOT);
        values.clear();
        stored.clear();
        unreadable = root.getCompound(UNREADABLE).copy();
        RegistryOps<Tag> ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        for (String key : root.getAllKeys()) {
            if (key.equals(UNREADABLE)) {
                continue;
            }
            Tag tag = root.get(key).copy();
            stored.put(key, tag);
            ResourceLocation id = ResourceLocation.tryParse(key);
            PlayerDataType<?> type = id == null ? null : PlayerDataType.find(id);
            if (type != null) {
                read(type, tag, ops, player);
            }
        }
    }

    private void read(PlayerDataType<?> type, Tag tag, RegistryOps<Tag> ops, Player player) {
        String key = type.id().toString();
        try {
            DataResult<?> result = type.codec().parse(ops, tag);
            // A partial result has lost something, so it counts as unreadable.
            if (result.error().isPresent()) {
                if (keepUnreadable(key, tag)) {
                    YusufCore.LOGGER.error("Could not read {} of {}, using the default and keeping the saved data: {}",
                            key, describe(player), result.error().get().message());
                }
                return;
            }
            values.put(type, result.getOrThrow());
        } catch (RuntimeException e) {
            // Some codecs throw instead of returning an error.
            if (keepUnreadable(key, tag)) {
                YusufCore.LOGGER.error("Could not read {} of {}, using the default and keeping the saved data",
                        key, describe(player), e);
            }
        }
    }

    /** True if this data had not been set aside before. */
    private boolean keepUnreadable(String key, Tag tag) {
        ListTag kept = unreadable.getList(key, Tag.TAG_COMPOUND);
        CompoundTag entry = new CompoundTag();
        entry.put(VALUE, tag.copy());
        if (kept.contains(entry)) {
            return false;
        }
        kept.add(entry);
        while (kept.size() > MAX_SET_ASIDE) {
            // The first is the oldest and stays: it is the likeliest to be worth recovering.
            kept.remove(1);
        }
        unreadable.put(key, kept);
        return true;
    }

    /** Writes everything into the player's tag. A value that cannot be saved keeps its last good form. */
    public void save(CompoundTag playerTag, Player player) {
        RegistryOps<Tag> ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        values.forEach((type, value) -> write(type, value, ops, player));
        CompoundTag root = new CompoundTag();
        stored.forEach((key, tag) -> root.put(key, tag.copy()));
        if (!unreadable.isEmpty()) {
            root.put(UNREADABLE, unreadable.copy());
        }
        if (!root.isEmpty()) {
            playerTag.put(ROOT, root);
        }
    }

    @SuppressWarnings("unchecked")
    private <T> void write(PlayerDataType<T> type, Object value, RegistryOps<Tag> ops, Player player) {
        try {
            DataResult<Tag> result = type.codec().encodeStart(ops, (T) value);
            if (result.error().isPresent()) {
                YusufCore.LOGGER.error("Could not save {} of {}, keeping what was saved before: {}",
                        type.id(), describe(player), result.error().get().message());
                return;
            }
            Tag tag = result.getOrThrow();
            if (containsEndTag(tag)) {
                YusufCore.LOGGER.error("Could not save {} of {}, keeping what was saved before: its codec left "
                        + "an empty value inside what it wrote", type.id(), describe(player));
                return;
            }
            stored.put(type.id().toString(), tag);
        } catch (RuntimeException e) {
            YusufCore.LOGGER.error("Could not save {} of {}, keeping what was saved before", type.id(),
                    describe(player), e);
        }
    }

    // An end tag anywhere inside a value would cut the player's whole file short when it is read back.
    private static boolean containsEndTag(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            return compound.getAllKeys().stream().anyMatch(key -> containsEndTag(compound.get(key)));
        }
        if (tag instanceof ListTag list) {
            return list.stream().anyMatch(PlayerData::containsEndTag);
        }
        return tag.getId() == Tag.TAG_END;
    }

    /**
     * Takes over a player's data when they respawn.
     *
     * @param alive true when they did not die, as when coming back from the End
     */
    public void copyFrom(PlayerData old, boolean alive) {
        values.clear();
        stored.clear();
        unreadable = old.unreadable.copy();
        old.values.forEach((type, value) -> {
            if (alive || type.keepsOnDeath()) {
                values.put(type, value);
            }
        });
        old.stored.forEach((key, tag) -> {
            ResourceLocation id = ResourceLocation.tryParse(key);
            PlayerDataType<?> type = id == null ? null : PlayerDataType.find(id);
            // Data of a removed mod is kept: nothing says it should be lost.
            if (alive || type == null || type.keepsOnDeath()) {
                stored.put(key, tag.copy());
            }
        });
    }

    private static String describe(Player player) {
        return player.getGameProfile().getName() + " (" + player.getUUID() + ")";
    }
}
