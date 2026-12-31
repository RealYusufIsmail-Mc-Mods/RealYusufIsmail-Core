package io.github.realyusufismail.yusufcoretest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.github.realyusufismail.yusufcore.data.JsonDataLoader;
import io.github.realyusufismail.yusufcore.platform.Services;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import io.github.realyusufismail.yusufcore.registry.RegistryObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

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

    private YusufCoreTest() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public static void init() {
        DataLoaders.register(id("heroes"), HEROES);
    }
}
