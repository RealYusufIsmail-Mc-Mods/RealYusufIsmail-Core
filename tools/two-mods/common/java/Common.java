package @mod@;

import com.mojang.serialization.Codec;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.player.PlayerDataHolder;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/** Uses the core the way any mod would, with the same path names in both mods. */
public final class Common {
    public static final String MOD_ID = "@mod@";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static void init() {
        RegistrationProvider.get(Registries.ITEM, MOD_ID).register("thing", () -> new Item(new Item.Properties()));
        PlayerDataType.builder(id("count"), Codec.INT, () -> 0).syncToEveryone(ByteBufCodecs.VAR_INT).register();
        Packets.toServer(Ping.TYPE, Ping.CODEC, (ping, player) -> {
        });
    }

    /** check.sh reads this line. */
    public static void report(List<String> coreVersions) {
        LOGGER.info("two-mods {} core={} item={} mixin={}", MOD_ID, coreVersions,
                BuiltInRegistries.ITEM.containsKey(id("thing")),
                PlayerDataHolder.class.isAssignableFrom(Player.class));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public record Ping() implements CustomPacketPayload {
        static final Type<Ping> TYPE = new Type<>(id("ping"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ping> CODEC = StreamCodec.unit(new Ping());

        @Override
        public Type<Ping> type() {
            return TYPE;
        }
    }
}
