package io.github.realyusufismail.yusufcore.player;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * One kind of data each player has. Declare it once, from your common init, and keep it in a static field.
 * The core saves it with the player, copies it on respawn and, if you ask, sends it to clients.
 *
 * <p>{@code T} should be immutable and have {@code equals}: use a record. A value changed in place is not
 * noticed, and one without {@code equals} is sent every tick.
 */
public final class PlayerDataType<T> {
    private static final Map<ResourceLocation, PlayerDataType<?>> TYPES = new LinkedHashMap<>();
    private static volatile List<PlayerDataType<?>> synced = List.of();
    private static boolean frozen;

    private final ResourceLocation id;
    private final Codec<T> codec;
    private final Supplier<? extends T> defaultValue;
    private final boolean keepOnDeath;
    private final @Nullable StreamCodec<? super RegistryFriendlyByteBuf, T> syncCodec;
    private final boolean syncsToEveryone;

    private PlayerDataType(Builder<T> builder) {
        id = builder.id;
        codec = builder.codec;
        defaultValue = builder.defaultValue;
        keepOnDeath = builder.keepOnDeath;
        syncCodec = builder.syncCodec;
        syncsToEveryone = builder.syncsToEveryone;
    }

    /**
     * @param id           a name in your own namespace, used as the key in the player's save
     * @param codec        how the value is saved
     * @param defaultValue what a player has before anything is set
     */
    public static <T> Builder<T> builder(ResourceLocation id, Codec<T> codec, Supplier<? extends T> defaultValue) {
        return new Builder<>(id, codec, defaultValue);
    }

    /**
     * The player's value. On a client this is the last value the server sent, or the default if it sent
     * none.
     */
    public T get(Player player) {
        if (player.level().isClientSide) {
            return ClientPlayerData.get(player.getUUID(), this, player.registryAccess());
        }
        return PlayerData.of(player).get(this);
    }

    /**
     * Sets the player's value on the server.
     *
     * @throws IllegalStateException on the client. Send a packet to the server and set it there.
     */
    public void set(Player player, T value) {
        if (player.level().isClientSide) {
            throw new IllegalStateException(id + " can only be set on the server. Send a packet and set it there.");
        }
        PlayerData.of(player).set(this, Objects.requireNonNull(value, "value"));
    }

    /** Replaces the value with what {@code change} returns for it. Server only. */
    public void update(Player player, UnaryOperator<T> change) {
        set(player, change.apply(get(player)));
    }

    public ResourceLocation id() {
        return id;
    }

    public boolean keepsOnDeath() {
        return keepOnDeath;
    }

    Codec<T> codec() {
        return codec;
    }

    T createDefault() {
        return Objects.requireNonNull(defaultValue.get(), () -> "The default value of " + id + " is null");
    }

    @Nullable
    StreamCodec<? super RegistryFriendlyByteBuf, T> syncCodec() {
        return syncCodec;
    }

    boolean syncsToEveryone() {
        return syncsToEveryone;
    }

    static synchronized @Nullable PlayerDataType<?> find(ResourceLocation id) {
        return TYPES.get(id);
    }

    static List<PlayerDataType<?>> synced() {
        return synced;
    }

    private static synchronized void register(PlayerDataType<?> type) {
        if (TYPES.containsKey(type.id)) {
            throw new IllegalStateException("Player data called " + type.id
                    + " is already registered. Register each type once, under your own mod id.");
        }
        if (frozen) {
            throw new IllegalStateException("It is too late to register the player data " + type.id
                    + ". Register it from your mod's common init, while the game is loading.");
        }
        TYPES.put(type.id, type);
        synced = TYPES.values().stream().filter(each -> each.syncCodec != null).toList();
    }

    /** For the core's loader modules: mods have finished loading, so registering now is an error. */
    public static synchronized void freeze() {
        frozen = true;
    }

    public static final class Builder<T> {
        private final ResourceLocation id;
        private final Codec<T> codec;
        private final Supplier<? extends T> defaultValue;
        private boolean keepOnDeath;
        private @Nullable StreamCodec<? super RegistryFriendlyByteBuf, T> syncCodec;
        private boolean syncsToEveryone;

        private Builder(ResourceLocation id, Codec<T> codec, Supplier<? extends T> defaultValue) {
            this.id = id;
            this.codec = codec;
            this.defaultValue = defaultValue;
        }

        /** Keep the value through death. Without this it goes back to the default. */
        public Builder<T> keepOnDeath() {
            keepOnDeath = true;
            return this;
        }

        /** Send the value to the player it belongs to. */
        public Builder<T> syncToOwner(StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
            syncCodec = streamCodec;
            syncsToEveryone = false;
            return this;
        }

        /** Send the value to the player it belongs to and everyone who can see them. */
        public Builder<T> syncToEveryone(StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
            syncCodec = streamCodec;
            syncsToEveryone = true;
            return this;
        }

        /** @throws IllegalStateException if the id is taken, or mods have finished loading */
        public PlayerDataType<T> register() {
            PlayerDataType<T> type = new PlayerDataType<>(this);
            PlayerDataType.register(type);
            return type;
        }
    }
}
