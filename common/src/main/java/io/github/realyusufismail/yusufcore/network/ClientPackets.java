package io.github.realyusufismail.yusufcore.network;

import io.github.realyusufismail.yusufcore.YusufCore;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * What the client does with packets declared with {@link Packets#toClient}. Attach handlers from your
 * client init, so that a dedicated server never loads the client classes they use.
 */
public final class ClientPackets {
    private static final Map<ResourceLocation, Consumer<CustomPacketPayload>> HANDLERS = new ConcurrentHashMap<>();

    private ClientPackets() {
    }

    /**
     * The handler runs on the client's main thread.
     *
     * @throws IllegalStateException if this packet already has a handler
     */
    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void handle(CustomPacketPayload.Type<T> type,
            Consumer<? super T> handler) {
        if (HANDLERS.putIfAbsent(type.id(), payload -> handler.accept((T) payload)) != null) {
            throw new IllegalStateException("The packet " + type.id() + " already has a client handler.");
        }
    }

    /** For the core's loader modules: a packet arrived. Call it on the client's main thread. */
    public static void receive(CustomPacketPayload payload) {
        Consumer<CustomPacketPayload> handler = HANDLERS.get(payload.type().id());
        if (handler == null) {
            YusufCore.LOGGER.warn("Nothing handles the packet {} on this client", payload.type().id());
            return;
        }
        handler.accept(payload);
    }
}
