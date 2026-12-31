package io.github.realyusufismail.yusufcoretest;

import com.mojang.authlib.GameProfile;
import io.github.realyusufismail.yusufcore.YusufCore;
import io.github.realyusufismail.yusufcore.cooldown.Cooldowns;
import io.github.realyusufismail.yusufcore.data.DataLoaders;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/** The checks every loader runs. The loader classes only declare them as GameTests. */
public final class GameTestChecks {
    private static final ResourceLocation FIRE = YusufCoreTest.id("fire");
    private static final ResourceLocation ICE = YusufCoreTest.id("ice");

    private GameTestChecks() {
    }

    public static void registeredContent(GameTestHelper helper) {
        ResourceLocation item = YusufCoreTest.id("test_item");
        ResourceLocation block = YusufCoreTest.id("test_block");
        helper.assertTrue(BuiltInRegistries.ITEM.getOptional(item).orElse(null) == YusufCoreTest.TEST_ITEM.get(),
                "test_item is not registered as " + item);
        helper.assertTrue(BuiltInRegistries.BLOCK.getOptional(block).orElse(null) == YusufCoreTest.TEST_BLOCK.get(),
                "test_block is not registered as " + block);
        helper.assertTrue(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(YusufCoreTest.id("test_tab")),
                "test_tab is not registered");
        helper.assertTrue(YusufCoreTest.TEST_ITEM.getId().equals(item), "RegistryObject has the wrong id");
        helper.assertTrue(YusufCoreTest.TEST_ITEM.asHolder().value() == YusufCoreTest.TEST_ITEM.get(),
                "holder has the wrong value");
        for (Registry<?> registry : BuiltInRegistries.REGISTRY) {
            for (ResourceLocation key : registry.keySet()) {
                helper.assertFalse(key.getNamespace().equals(YusufCore.MOD_ID),
                        "the core registered " + key + " in " + registry.key().location());
            }
        }
    }

    public static void jsonLoaded(GameTestHelper helper) {
        var heroes = YusufCoreTest.HEROES;
        helper.assertTrue(heroes.all().keySet().equals(Set.of(YusufCoreTest.id("good"))),
                "loaded " + heroes.all().keySet());
        helper.assertTrue(heroes.get(YusufCoreTest.id("good"))
                .equals(Optional.of(new YusufCoreTest.Hero("Test Hero", 7, List.of("punch")))), "good.json read wrongly");
        helper.assertTrue(heroes.skipped().equals(Set.of(YusufCoreTest.id("bad"), YusufCoreTest.id("broken"),
                        YusufCoreTest.id("partly_bad"))),
                "skipped " + heroes.skipped());
    }

    public static void duplicateLoaderIdThrows(GameTestHelper helper) {
        expectIllegalState(helper, () -> DataLoaders.register(YusufCoreTest.id("heroes"), YusufCoreTest.HEROES));
    }

    /** Empties the loader, then runs what /reload runs. Needs a batch of its own. */
    public static void jsonSurvivesReload(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        YusufCoreTest.HEROES.load(Map.of());
        helper.assertTrue(YusufCoreTest.HEROES.all().isEmpty(), "the loader was not emptied");
        CompletableFuture<Void> reload =
                server.reloadResources(server.getPackRepository().getSelectedIds());
        helper.succeedWhen(() -> {
            helper.assertTrue(reload.isDone(), "still reloading");
            reload.join();
            jsonLoaded(helper);
        });
    }

    public static void cooldowns(GameTestHelper helper) {
        Cooldowns cooldowns = new Cooldowns();
        UUID player = UUID.randomUUID();
        expect(helper, cooldowns, player, FIRE, 100, 0);
        cooldowns.start(player, FIRE, 100, 20);
        expect(helper, cooldowns, player, FIRE, 100, 20);
        expect(helper, cooldowns, player, FIRE, 119, 1);
        expect(helper, cooldowns, player, FIRE, 120, 0);
        expect(helper, cooldowns, player, FIRE, 5000, 0);
        // Game time went backwards.
        expect(helper, cooldowns, player, FIRE, 99, 0);
        expect(helper, cooldowns, player, ICE, 100, 0);
        cooldowns.start(player, FIRE, 100, 0);
        expect(helper, cooldowns, player, FIRE, 100, 0);
        cooldowns.start(player, FIRE, 100, -5);
        expect(helper, cooldowns, player, FIRE, 100, 0);
    }

    public static void cooldownsClear(GameTestHelper helper) {
        Cooldowns cooldowns = new Cooldowns();
        UUID player = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        for (UUID each : List.of(player, other)) {
            cooldowns.start(each, FIRE, 0, 50);
            cooldowns.start(each, ICE, 0, 50);
        }
        cooldowns.clear(player, FIRE);
        expect(helper, cooldowns, player, FIRE, 0, 0);
        expect(helper, cooldowns, player, ICE, 0, 50);
        cooldowns.clear(player);
        expect(helper, cooldowns, player, ICE, 0, 0);
        expect(helper, cooldowns, other, FIRE, 0, 50);
        expect(helper, cooldowns, other, ICE, 0, 50);
    }

    /**
     * A mock player joins and its connection closes, so the loader's own leave event fires. This is what
     * {@code makeMockServerPlayerInLevel} does, done here to keep hold of the connection.
     */
    public static void leavingClearsCooldowns(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        CommonListenerCookie cookie =
                CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "core-test"), false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), cookie.gameProfile(),
                cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        UUID other = UUID.randomUUID();
        Cooldowns second = new Cooldowns();
        for (Cooldowns cooldowns : List.of(YusufCoreTest.COOLDOWNS, second)) {
            cooldowns.start(player.getUUID(), FIRE, 0, 50);
            cooldowns.start(other, FIRE, 0, 50);
        }
        connection.disconnect(Component.literal("test over"));
        connection.handleDisconnection();
        helper.assertTrue(server.getPlayerList().getPlayer(player.getUUID()) == null,
                "the player did not leave");
        for (Cooldowns cooldowns : List.of(YusufCoreTest.COOLDOWNS, second)) {
            expect(helper, cooldowns, player.getUUID(), FIRE, 0, 0);
            expect(helper, cooldowns, other, FIRE, 0, 50);
        }
    }

    public static void expectIllegalState(GameTestHelper helper, Runnable action) {
        try {
            action.run();
        } catch (IllegalStateException expected) {
            return;
        }
        helper.fail("expected an IllegalStateException");
    }

    private static void expect(GameTestHelper helper, Cooldowns cooldowns, UUID player, ResourceLocation id,
            long now, long remaining) {
        long actual = cooldowns.remaining(player, id, now);
        helper.assertTrue(actual == remaining,
                id + " at " + now + ": expected " + remaining + " ticks left, got " + actual);
        helper.assertTrue(cooldowns.isReady(player, id, now) == (remaining == 0),
                id + " at " + now + ": isReady disagrees with remaining");
    }
}
