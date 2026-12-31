package io.github.realyusufismail.yusufcore.network;

import io.github.realyusufismail.yusufcore.mixin.ChunkMapAccessor;
import io.github.realyusufismail.yusufcore.mixin.TrackedEntityAccessor;
import io.github.realyusufismail.yusufcore.platform.Services;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Declare each packet once, from your common init, then send it on any loader. A packet goes one way:
 * {@link #toServer} or {@link #toClient}. Client handlers are attached from client code with
 * {@link ClientPackets#handle}.
 *
 * <p>A client without your mod can still join. Sending it your packet does nothing.
 */
public final class Packets {
    private static final Map<ResourceLocation, PacketRegistration<?>> REGISTRATIONS = new LinkedHashMap<>();
    private static final List<Consumer<PacketRegistration<?>>> LISTENERS = new ArrayList<>();
    private static boolean frozen;

    private Packets() {
    }

    /**
     * A packet from a client to the server. The handler runs on the server thread. Check what the packet
     * asks for: a client can send anything.
     *
     * @throws IllegalStateException if the id is taken, or mods have finished loading
     */
    public static <T extends CustomPacketPayload> void toServer(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<T, ServerPlayer> handler) {
        register(new PacketRegistration<>(type, codec.<RegistryFriendlyByteBuf>cast(), handler));
    }

    /**
     * A packet from the server to a client.
     *
     * @throws IllegalStateException if the id is taken, or mods have finished loading
     */
    public static <T extends CustomPacketPayload> void toClient(CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        register(new PacketRegistration<>(type, codec.<RegistryFriendlyByteBuf>cast(), null));
    }

    private static synchronized void register(PacketRegistration<?> registration) {
        ResourceLocation id = registration.type().id();
        if (REGISTRATIONS.containsKey(id)) {
            throw new IllegalStateException("A packet called " + id
                    + " is already registered. Register each packet once, under your own mod id.");
        }
        if (id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE)) {
            throw new IllegalStateException("The packet " + id + " is in Minecraft's namespace. Create its type "
                    + "with ResourceLocation.fromNamespaceAndPath and your mod id.");
        }
        if (frozen) {
            throw new IllegalStateException("It is too late to register the packet " + id
                    + ". Register packets from your mod's common init, while the game is loading.");
        }
        REGISTRATIONS.put(id, registration);
        LISTENERS.forEach(listener -> listener.accept(registration));
    }

    /**
     * Sends from the client. Call it only in client code.
     *
     * @return false if not connected, or the server does not have this packet
     * @throws IllegalStateException if the packet was not registered with {@link #toServer}
     */
    public static boolean sendToServer(CustomPacketPayload payload) {
        requireDirection(payload, true);
        return Platform.INSTANCE.sendToServer(payload);
    }

    /**
     * Sends to one player.
     *
     * @return false, and nothing is sent, if their client does not have this packet
     * @throws IllegalStateException if the packet was not registered with {@link #toClient}
     */
    public static boolean sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        requireDirection(payload, false);
        if (!canSend(player, payload.type())) {
            return false;
        }
        Platform.INSTANCE.send(player, payload);
        return true;
    }

    /** Sends to a player and everyone who can see them. Players without the packet are skipped. */
    public static void sendToTracking(ServerPlayer about, CustomPacketPayload payload) {
        sendToPlayer(about, payload);
        trackers(about).forEach(watcher -> sendToPlayer(watcher, payload));
    }

    /** Whether this player's client can receive this packet. */
    public static boolean canSend(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return Platform.INSTANCE.canSend(player, type);
    }

    /** The other players whose clients currently have this player's entity. */
    public static List<ServerPlayer> trackers(ServerPlayer about) {
        Object tracked = ((ChunkMapAccessor) about.serverLevel().getChunkSource().chunkMap)
                .yusufcore$entityMap().get(about.getId());
        if (tracked == null) {
            return List.of();
        }
        return ((TrackedEntityAccessor) tracked).yusufcore$seenBy().stream()
                .map(ServerPlayerConnection::getPlayer)
                .filter(watcher -> watcher != about)
                .toList();
    }

    private static void requireDirection(CustomPacketPayload payload, boolean toServer) {
        PacketRegistration<?> registration = registration(payload.type().id());
        if (registration == null || registration.toServer() != toServer) {
            throw new IllegalStateException(payload.type().id() + " was not registered with Packets."
                    + (toServer ? "toServer" : "toClient"));
        }
    }

    private static synchronized @Nullable PacketRegistration<?> registration(ResourceLocation id) {
        return REGISTRATIONS.get(id);
    }

    /** For the core's loader modules: the packets registered so far. */
    public static synchronized List<PacketRegistration<?>> registered() {
        return List.copyOf(REGISTRATIONS.values());
    }

    /** For the core's loader modules: sees every packet, whether it was registered before or after this call. */
    public static synchronized void onRegister(Consumer<PacketRegistration<?>> listener) {
        REGISTRATIONS.values().forEach(listener);
        LISTENERS.add(listener);
    }

    /** For the core's loader modules: mods have finished loading, so registering now is an error. */
    public static synchronized void freeze() {
        frozen = true;
    }

    // Loaded on first use, so registering a packet does not need the loader's services.
    private static final class Platform {
        private static final NetworkPlatform INSTANCE = Services.load(NetworkPlatform.class);
    }
}
