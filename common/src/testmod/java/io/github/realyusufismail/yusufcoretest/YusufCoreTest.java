package io.github.realyusufismail.yusufcoretest;

import com.mojang.serialization.Codec;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.github.realyusufismail.yusufcore.data.JsonDataLoader;
import io.github.realyusufismail.yusufcore.network.ClientPackets;
import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.platform.Services;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import io.github.realyusufismail.yusufcore.registry.RegistryObject;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;

/** A small mod that uses the core the way a real one does. */
public final class YusufCoreTest {
    public static final String MOD_ID = "yusufcoretest";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final RegistrationProvider<Item> ITEMS = RegistrationProvider.get(Registries.ITEM, MOD_ID);
    private static final RegistrationProvider<Block> BLOCKS = RegistrationProvider.get(Registries.BLOCK, MOD_ID);
    private static final RegistrationProvider<CreativeModeTab> TABS =
            RegistrationProvider.get(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<Item> TEST_ITEM =
            ITEMS.register("test_item", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Block> TEST_BLOCK =
            BLOCKS.register("test_block", () -> new Block(BlockBehaviour.Properties.of()));
    public static final RegistryObject<CreativeModeTab> TEST_TAB = TABS.register("test_tab",
            () -> Services.PLATFORM.creativeTabBuilder()
                    .title(Component.literal("Core test"))
                    .icon(() -> new ItemStack(TEST_ITEM.get()))
                    .displayItems((parameters, output) -> output.accept(TEST_ITEM.get()))
                    .build());

    public record Hero(String name, int power, List<String> moves) {
        static final Codec<Hero> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.STRING.fieldOf("name").forGetter(Hero::name),
                Codec.INT.fieldOf("power").forGetter(Hero::power),
                Codec.STRING.listOf().optionalFieldOf("moves", List.of()).forGetter(Hero::moves)
        ).apply(instance, Hero::new));
    }

    public static final JsonDataLoader<Hero> HEROES = new JsonDataLoader<>(MOD_ID + "/heroes", Hero.CODEC, LOGGER);
    public static final Cooldowns COOLDOWNS = new Cooldowns();

    /** A second mod in the same game. */
    public static final String SECOND_MOD_ID = "yusufcoretest_second";

    public record Ping(int number) implements CustomPacketPayload {
        public static final Type<Ping> TYPE = new Type<>(id("ping"));
        static final StreamCodec<RegistryFriendlyByteBuf, Ping> CODEC =
                StreamCodec.composite(ByteBufCodecs.VAR_INT, Ping::number, Ping::new);

        @Override
        public Type<Ping> type() {
            return TYPE;
        }
    }

    /** The second mod's packet, with the same path as {@link Ping}. */
    public record OtherPing(String word) implements CustomPacketPayload {
        public static final Type<OtherPing> TYPE = new Type<>(secondId("ping"));
        static final StreamCodec<RegistryFriendlyByteBuf, OtherPing> CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, OtherPing::word, OtherPing::new).cast();

        @Override
        public Type<OtherPing> type() {
            return TYPE;
        }
    }

    public record Pong(String text) implements CustomPacketPayload {
        public static final Type<Pong> TYPE = new Type<>(id("pong"));
        static final StreamCodec<RegistryFriendlyByteBuf, Pong> CODEC =
                StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Pong::text, Pong::new).cast();

        @Override
        public Type<Pong> type() {
            return TYPE;
        }
    }

    /** What the server handlers got: who sent it and what it said. */
    public static final List<Map.Entry<UUID, String>> SERVER_RECEIVED = new CopyOnWriteArrayList<>();
    public static final List<Pong> CLIENT_RECEIVED = new CopyOnWriteArrayList<>();

    public static final PlayerDataType<Integer> COINS = PlayerDataType.builder(id("coins"), Codec.INT, () -> 0)
            .keepOnDeath()
            .syncToEveryone(ByteBufCodecs.VAR_INT)
            .register();
    public static final PlayerDataType<Integer> MANA = PlayerDataType.builder(id("mana"), Codec.INT, () -> 0)
            .syncToOwner(ByteBufCodecs.VAR_INT)
            .register();
    public static final PlayerDataType<Integer> OTHER_COINS =
            PlayerDataType.builder(secondId("coins"), Codec.INT, () -> 0).register();
    public static final PlayerDataType<Map<String, Integer>> NOTES = PlayerDataType
            .builder(id("notes"), Codec.unboundedMap(Codec.STRING, Codec.INT), Map::<String, Integer>of)
            .register();
    /** Needs the game's registries to be saved and sent. */
    public static final PlayerDataType<List<Holder<Enchantment>>> SPELLS = PlayerDataType
            .builder(id("spells"), Enchantment.CODEC.listOf(), List::<Holder<Enchantment>>of)
            .keepOnDeath()
            .syncToOwner(ByteBufCodecs.holderRegistry(Registries.ENCHANTMENT).apply(ByteBufCodecs.list()))
            .register();
    /** A codec that fails on demand, in both directions. */
    public static final PlayerDataType<String> FRAGILE = PlayerDataType
            .builder(id("fragile"), Codec.STRING.flatXmap(YusufCoreTest::fragile, YusufCoreTest::fragile), () -> "")
            .keepOnDeath()
            .register();

    /** The key a mod used for its coins before it moved to the core. */
    public static final String LEGACY_COINS = "yusufcoretest_legacy_coins";

    /** Sent as this many bytes, to make a value of any size. */
    public static final PlayerDataType<Integer> BLOB = PlayerDataType.builder(id("blob"), Codec.INT, () -> 0)
            .syncToOwner(StreamCodec.of((buf, size) -> buf.writeByteArray(new byte[size]),
                    buf -> buf.readByteArray().length))
            .register();

    /** A codec with a mistake: for some values it leaves a hole, deep inside what it writes. */
    public static final PlayerDataType<String> HOLLOW = PlayerDataType
            .builder(id("hollow"), Codec.of(YusufCoreTest::hollow, Codec.STRING), () -> "")
            .register();

    private static <A> DataResult<A> hollow(String value, DynamicOps<A> ops, A prefix) {
        A gap = ops.createMap(Stream.of(Pair.of(ops.createString("gap"), ops.empty())));
        return switch (value) {
            case "in a compound" -> DataResult.success(gap);
            case "in a list" -> DataResult.success(ops.createList(Stream.of(gap)));
            default -> DataResult.success(ops.createString(value));
        };
    }

    /** Players whose respawn a mod's own listener changes. */
    public static final Set<UUID> CHANGED_ON_RESPAWN = ConcurrentHashMap.newKeySet();

    /** Each loader calls this from its own "the player was copied" event. */
    public static void onRespawn(Player player) {
        if (CHANGED_ON_RESPAWN.contains(player.getUUID())) {
            MANA.set(player, 77);
            COINS.update(player, coins -> coins + 1);
        }
    }

    private static DataResult<String> fragile(String value) {
        if (value.equals("throw")) {
            throw new IllegalStateException("the test codec was asked to throw");
        }
        return value.equals("error") ? DataResult.error(() -> "the test codec was asked to fail")
                : DataResult.success(value);
    }

    private YusufCoreTest() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static ResourceLocation secondId(String path) {
        return ResourceLocation.fromNamespaceAndPath(SECOND_MOD_ID, path);
    }

    public static void init() {
        DataLoaders.register(id("heroes"), HEROES);
        Packets.toServer(Ping.TYPE, Ping.CODEC, (ping, player) ->
                SERVER_RECEIVED.add(Map.entry(player.getUUID(), "ping " + ping.number())));
        Packets.toServer(OtherPing.TYPE, OtherPing.CODEC, (ping, player) ->
                SERVER_RECEIVED.add(Map.entry(player.getUUID(), "other " + ping.word())));
        Packets.toClient(Pong.TYPE, Pong.CODEC);
        // A dedicated server would do this in the mod's client init. The class has no client code.
        ClientPackets.handle(Pong.TYPE, CLIENT_RECEIVED::add);
    }
}
