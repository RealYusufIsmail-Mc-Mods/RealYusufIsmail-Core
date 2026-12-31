package io.github.realyusufismail.yusufcoretest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Saving and respawn checks every loader runs, all through the real player methods. */
public final class PlayerDataChecks {
    private static final String COINS = "yusufcoretest:coins";
    private static final String OTHER_COINS = "yusufcoretest_second:coins";
    private static final String NOTES = "yusufcoretest:notes";
    private static final String FRAGILE = "yusufcoretest:fragile";

    private PlayerDataChecks() {
    }

    public static void dataSavesAndLoads(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        expectDefaults(helper, player);
        fill(helper, player);
        CompoundTag saved = save(player);
        CompoundTag core = saved.getCompound("yusufcore");
        helper.assertTrue(core.getInt(COINS) == 5 && core.getInt(OTHER_COINS) == 100,
                "the two mods' coins are saved as " + core);

        ServerPlayer loaded = PacketChecks.unconnected(helper);
        loaded.load(saved);
        expectFilled(helper, loaded);
        YusufCoreTest.COINS.update(loaded, coins -> coins + 1);
        helper.assertTrue(YusufCoreTest.COINS.get(loaded) == 6, "update did not add one");
        helper.assertTrue(YusufCoreTest.OTHER_COINS.get(loaded) == 100, "one mod's coins changed the other's");

        // Loading replaces what was there, as it does for everything else on a player.
        saved.remove("yusufcore");
        loaded.load(saved);
        expectDefaults(helper, loaded);
    }

    /** Through the server's own player file. */
    public static void dataSurvivesRejoining(GameTestHelper helper, TestClient client) {
        UUID uuid = UUID.randomUUID();
        MockPlayer first = MockPlayer.join(helper, client, uuid);
        fill(helper, first.player);
        first.leave();
        MockPlayer again = MockPlayer.join(helper, client, uuid);
        expectFilled(helper, again.player);
        again.leave();
    }

    public static void respawningKeepsWhatItShould(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        CompoundTag tag = save(mock.player);
        CompoundTag core = new CompoundTag();
        core.putInt("removedmod:thing", 42);
        core.put(NOTES, StringTag.valueOf("junk"));
        tag.put("yusufcore", core);
        mock.player.load(tag);
        fill(helper, mock.player);
        // Put the unreadable notes back: fill replaced them in memory.
        mock.player.load(tag);
        YusufCoreTest.COINS.set(mock.player, 5);
        YusufCoreTest.MANA.set(mock.player, 6);
        YusufCoreTest.OTHER_COINS.set(mock.player, 100);
        YusufCoreTest.SPELLS.set(mock.player, List.of(sharpness(helper)));

        mock.respawn(false);
        helper.assertTrue(YusufCoreTest.COINS.get(mock.player) == 5, "coins are kept on death");
        helper.assertTrue(YusufCoreTest.SPELLS.get(mock.player).equals(List.of(sharpness(helper))),
                "spells are kept on death");
        helper.assertTrue(YusufCoreTest.MANA.get(mock.player) == 0, "mana resets on death");
        helper.assertTrue(YusufCoreTest.OTHER_COINS.get(mock.player) == 0, "the second mod's coins reset on death");
        CompoundTag after = save(mock.player).getCompound("yusufcore");
        helper.assertTrue(!after.contains("yusufcoretest:mana") && !after.contains(NOTES),
                "reset data is still saved: " + after);
        expectKept(helper, after, 42);

        YusufCoreTest.MANA.set(mock.player, 8);
        mock.respawn(true);
        helper.assertTrue(YusufCoreTest.MANA.get(mock.player) == 8, "mana is kept coming back from the End");
        helper.assertTrue(YusufCoreTest.COINS.get(mock.player) == 5, "coins are kept coming back from the End");
        expectKept(helper, save(mock.player).getCompound("yusufcore"), 42);
        mock.leave();
    }

    private static void expectKept(GameTestHelper helper, CompoundTag core, int removedMods) {
        helper.assertTrue(core.getInt("removedmod:thing") == removedMods, "a removed mod's data was lost: " + core);
        helper.assertTrue(setAside(core, NOTES).equals(List.of(StringTag.valueOf("junk"))),
                "the unreadable data was lost: " + core);
    }

    public static void changingDimensionKeepsData(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        fill(helper, mock.player);
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        moveTo(mock.player, nether);
        helper.assertTrue(mock.player.serverLevel() == nether, "the player is not in the Nether");
        expectFilled(helper, mock.player);
        moveTo(mock.player, helper.getLevel());
        expectFilled(helper, mock.player);
        mock.leave();
    }

    static void moveTo(ServerPlayer player, ServerLevel level) {
        player.changeDimension(new DimensionTransition(level, new Vec3(0.5, 100, 0.5), Vec3.ZERO, 0, 0,
                DimensionTransition.DO_NOTHING));
    }

    /** Ids nobody registered and values the codec cannot fully read, over two round trips. */
    public static void dataThatCannotBeReadIsKept(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        CompoundTag tag = save(player);
        CompoundTag removed = new CompoundTag();
        removed.putInt("a", 1);
        CompoundTag partly = new CompoundTag();
        partly.putInt("good", 1);
        partly.putString("bad", "x");
        CompoundTag core = new CompoundTag();
        core.put("removedmod:thing", removed);
        core.put("Not An Id", IntTag.valueOf(9));
        core.put(COINS, StringTag.valueOf("five"));
        core.put(NOTES, partly);
        core.put(FRAGILE, StringTag.valueOf("throw"));
        tag.put("yusufcore", core);

        player.load(tag);
        helper.assertTrue(YusufCoreTest.COINS.get(player) == 0, "unreadable coins should give the default");
        helper.assertTrue(YusufCoreTest.NOTES.get(player).isEmpty(), "partly read notes should give the default");
        helper.assertTrue(YusufCoreTest.FRAGILE.get(player).isEmpty(), "a throwing codec should give the default");

        // Before the mod sets anything, the data stays where it was, so a fixed codec would read it.
        CompoundTag first = save(player).getCompound("yusufcore");
        helper.assertTrue(first.get(NOTES).equals(partly) && first.get(COINS).equals(StringTag.valueOf("five")),
                "unreadable data moved: " + first);
        expectUntouched(helper, first, removed, partly);

        YusufCoreTest.COINS.set(player, 3);
        YusufCoreTest.NOTES.set(player, Map.of("new", 2));
        YusufCoreTest.FRAGILE.set(player, "fine");
        CompoundTag saved = save(player);
        expectUntouched(helper, saved.getCompound("yusufcore"), removed, partly);

        ServerPlayer loaded = PacketChecks.unconnected(helper);
        loaded.load(saved);
        helper.assertTrue(YusufCoreTest.COINS.get(loaded) == 3, "the new coins were not saved");
        helper.assertTrue(YusufCoreTest.NOTES.get(loaded).equals(Map.of("new", 2)), "the new notes were not saved");
        helper.assertTrue(YusufCoreTest.FRAGILE.get(loaded).equals("fine"), "the new string was not saved");
        expectUntouched(helper, save(loaded).getCompound("yusufcore"), removed, partly);
    }

    private static void expectUntouched(GameTestHelper helper, CompoundTag core, CompoundTag removed,
            CompoundTag partly) {
        helper.assertTrue(removed.equals(core.get("removedmod:thing")), "a removed mod's data changed: " + core);
        helper.assertTrue(IntTag.valueOf(9).equals(core.get("Not An Id")), "a bad key was dropped: " + core);
        helper.assertTrue(setAside(core, COINS).equals(List.of(StringTag.valueOf("five"))),
                "the unreadable coins were not set aside once: " + core);
        helper.assertTrue(setAside(core, NOTES).equals(List.of(partly)),
                "the partly read notes were not set aside once: " + core);
        helper.assertTrue(setAside(core, FRAGILE).equals(List.of(StringTag.valueOf("throw"))),
                "the value the codec threw on was not set aside: " + core);
    }

    private static List<Tag> setAside(CompoundTag core, String id) {
        ListTag list = core.getCompound("unreadable").getList(id, Tag.TAG_COMPOUND);
        return list.stream().map(entry -> ((CompoundTag) entry).get("value")).toList();
    }

    public static void aValueThatCannotBeSavedDoesNotLoseTheRest(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        for (String broken : List.of("error", "throw")) {
            YusufCoreTest.FRAGILE.set(player, broken);
            YusufCoreTest.COINS.set(player, 1);
            CompoundTag core = save(player).getCompound("yusufcore");
            helper.assertTrue(core.getInt(COINS) == 1, "coins were lost beside '" + broken + "': " + core);
        }
        YusufCoreTest.FRAGILE.set(player, "good");
        save(player);
        for (String broken : List.of("error", "throw")) {
            YusufCoreTest.FRAGILE.set(player, broken);
            YusufCoreTest.COINS.set(player, 9);
            CompoundTag core = save(player).getCompound("yusufcore");
            helper.assertTrue(core.getString(FRAGILE).equals("good") && core.getInt(COINS) == 9,
                    "after '" + broken + "' the save is " + core);
        }
    }

    /** A mod's listener on the loader's respawn event has the last word. */
    public static void respawnListenersKeepWhatTheySet(GameTestHelper helper, TestClient client) {
        MockPlayer mock = MockPlayer.join(helper, client);
        UUID uuid = mock.player.getUUID();
        YusufCoreTest.COINS.set(mock.player, 5);
        YusufCoreTest.CHANGED_ON_RESPAWN.add(uuid);
        for (boolean alive : new boolean[] {false, true}) {
            int coins = YusufCoreTest.COINS.get(mock.player);
            YusufCoreTest.MANA.set(mock.player, 3);
            mock.respawn(alive);
            int mana = YusufCoreTest.MANA.get(mock.player);
            helper.assertTrue(mana == 77 && YusufCoreTest.COINS.get(mock.player) == coins + 1,
                    "respawning with alive=" + alive + " lost what the listener set: mana " + mana + ", coins "
                            + YusufCoreTest.COINS.get(mock.player));
        }
        YusufCoreTest.CHANGED_ON_RESPAWN.remove(uuid);
        mock.leave();
    }

    public static void anOldSaveCanBeConvertedWhileLoading(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        CompoundTag old = save(player);
        old.putInt(YusufCoreTest.LEGACY_COINS, 31);
        player.load(old);
        helper.assertTrue(YusufCoreTest.COINS.get(player) == 31,
                "the converted coins are " + YusufCoreTest.COINS.get(player));
        helper.assertTrue(save(player).getCompound("yusufcore").getInt(COINS) == 31,
                "the converted coins were not saved");
    }

    /** An end tag anywhere would cut short the player's whole file, not only the value. */
    public static void aHoleInAValueDoesNotCorruptTheSave(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        player.giveExperienceLevels(12);
        YusufCoreTest.HOLLOW.set(player, "whole");
        save(player);
        for (String hole : List.of("in a compound", "in a list")) {
            YusufCoreTest.HOLLOW.set(player, hole);
            YusufCoreTest.COINS.set(player, 9);
            CompoundTag saved = save(player);
            CompoundTag read = throughDisk(helper, saved);
            helper.assertTrue(read.equals(saved), "the file differs from what was saved, hole " + hole);
            helper.assertTrue(read.getInt("XpLevel") == 12 && read.contains("Inventory"),
                    "vanilla data was lost, hole " + hole);
            CompoundTag core = read.getCompound("yusufcore");
            helper.assertTrue(core.getString("yusufcoretest:hollow").equals("whole") && core.getInt(COINS) == 9,
                    "with a hole " + hole + " the save is " + core);
        }
    }

    private static CompoundTag throughDisk(GameTestHelper helper, CompoundTag tag) {
        try {
            ByteArrayOutputStream file = new ByteArrayOutputStream();
            NbtIo.writeCompressed(tag, file);
            return NbtIo.readCompressed(new ByteArrayInputStream(file.toByteArray()), NbtAccounter.unlimitedHeap());
        } catch (IOException | RuntimeException e) {
            helper.fail("the saved player could not be read back: " + e);
            return new CompoundTag();
        }
    }

    public static void setAsideCopiesDoNotGrowForever(GameTestHelper helper) {
        ServerPlayer player = PacketChecks.unconnected(helper);
        CompoundTag tag = save(player);
        for (int i = 0; i < 20; i++) {
            CompoundTag core = tag.getCompound("yusufcore");
            core.putString(COINS, "unreadable " + i);
            tag.put("yusufcore", core);
            player.load(tag);
            tag = save(player);
        }
        List<Tag> kept = setAside(tag.getCompound("yusufcore"), COINS);
        helper.assertTrue(kept.size() == 8, kept.size() + " copies were kept");
        helper.assertTrue(kept.getFirst().equals(StringTag.valueOf("unreadable 0"))
                && kept.getLast().equals(StringTag.valueOf("unreadable 19")), "kept " + kept);
    }

    private static CompoundTag save(Player player) {
        return player.saveWithoutId(new CompoundTag());
    }

    private static void fill(GameTestHelper helper, Player player) {
        YusufCoreTest.COINS.set(player, 5);
        YusufCoreTest.MANA.set(player, 6);
        YusufCoreTest.OTHER_COINS.set(player, 100);
        YusufCoreTest.NOTES.set(player, Map.of("one", 1));
        YusufCoreTest.SPELLS.set(player, List.of(sharpness(helper)));
    }

    private static void expectFilled(GameTestHelper helper, Player player) {
        expect(helper, player, 5, 6, 100, Map.of("one", 1), List.of(sharpness(helper)));
    }

    private static void expectDefaults(GameTestHelper helper, Player player) {
        expect(helper, player, 0, 0, 0, Map.of(), List.of());
    }

    private static void expect(GameTestHelper helper, Player player, int coins, int mana, int otherCoins,
            Map<String, Integer> notes, List<Holder<Enchantment>> spells) {
        List<Object> actual = List.of(YusufCoreTest.COINS.get(player), YusufCoreTest.MANA.get(player),
                YusufCoreTest.OTHER_COINS.get(player), YusufCoreTest.NOTES.get(player),
                YusufCoreTest.SPELLS.get(player));
        List<Object> expected = List.of(coins, mana, otherCoins, notes, spells);
        helper.assertTrue(actual.equals(expected), "expected " + expected + " but the player has " + actual);
    }

    static Holder<Enchantment> sharpness(GameTestHelper helper) {
        return helper.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SHARPNESS);
    }
}
