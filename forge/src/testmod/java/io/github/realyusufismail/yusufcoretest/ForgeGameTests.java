package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.registry.ForgeRegistration;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.gametest.GameTestHolder;

@GameTestHolder(YusufCoreTest.MOD_ID)
public class ForgeGameTests {
    private static final TestClient CLIENT = new ForgeTestClient();
    private static final String EMPTY = "yusufcoretest:empty";

    @GameTest(template = EMPTY)
    public static void registeredContent(GameTestHelper helper) {
        GameTestChecks.registeredContent(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void jsonLoaded(GameTestHelper helper) {
        GameTestChecks.jsonLoaded(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void duplicateLoaderIdThrows(GameTestHelper helper) {
        GameTestChecks.duplicateLoaderIdThrows(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cooldowns(GameTestHelper helper) {
        GameTestChecks.cooldowns(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cooldownsClear(GameTestHelper helper) {
        GameTestChecks.cooldownsClear(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void leavingClearsCooldowns(GameTestHelper helper) {
        GameTestChecks.leavingClearsCooldowns(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "reload", timeoutTicks = 6000)
    public static void jsonSurvivesReload(GameTestHelper helper) {
        GameTestChecks.jsonSurvivesReload(helper);
    }

    @GameTest(template = EMPTY)
    public static void attachingTwiceThrows(GameTestHelper helper) {
        GameTestChecks.expectIllegalState(helper,
                () -> ForgeRegistration.register(YusufCoreTest.MOD_ID, MinecraftForge.EVENT_BUS));
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void providerAfterAttachThrows(GameTestHelper helper) {
        GameTestChecks.expectIllegalState(helper,
                () -> RegistrationProvider.get(Registries.ITEM, YusufCoreTest.MOD_ID));
        helper.succeed();
    }

    /** The test mod attached only its own registers, so another mod's entry is still waiting. */
    @GameTest(template = EMPTY)
    public static void otherModsEntriesStayOffThisBus(GameTestHelper helper) {
        helper.assertFalse(BuiltInRegistries.ITEM.containsKey(YusufCoreTestForge.UNATTACHED_ITEM),
                "an entry was registered on another mod's bus");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void registeringTwiceOrLateThrows(GameTestHelper helper) {
        PacketChecks.registeringTwiceOrLateThrows(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dataSavesAndLoads(GameTestHelper helper) {
        PlayerDataChecks.dataSavesAndLoads(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dataThatCannotBeReadIsKept(GameTestHelper helper) {
        PlayerDataChecks.dataThatCannotBeReadIsKept(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aValueThatCannotBeSavedDoesNotLoseTheRest(GameTestHelper helper) {
        PlayerDataChecks.aValueThatCannotBeSavedDoesNotLoseTheRest(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void clientboundPacketsOnlyReachClientsThatHaveThem(GameTestHelper helper) {
        PacketChecks.clientboundPacketsOnlyReachClientsThatHaveThem(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void dataSurvivesRejoining(GameTestHelper helper) {
        PlayerDataChecks.dataSurvivesRejoining(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void respawningKeepsWhatItShould(GameTestHelper helper) {
        PlayerDataChecks.respawningKeepsWhatItShould(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changingDimensionKeepsData(GameTestHelper helper) {
        PlayerDataChecks.changingDimensionKeepsData(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void serverboundPacketsReachTheirHandlers(GameTestHelper helper) {
        PacketChecks.serverboundPacketsReachTheirHandlers(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void onlyChangesAreSent(GameTestHelper helper) {
        SyncChecks.onlyChangesAreSent(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void othersGetOnlyWhatIsForEveryone(GameTestHelper helper) {
        SyncChecks.othersGetOnlyWhatIsForEveryone(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void theClientStoreReadsAndForgets(GameTestHelper helper) {
        SyncChecks.theClientStoreReadsAndForgets(helper, CLIENT);
    }

    @GameTest(template = EMPTY)
    public static void anOldSaveCanBeConvertedWhileLoading(GameTestHelper helper) {
        PlayerDataChecks.anOldSaveCanBeConvertedWhileLoading(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aHoleInAValueDoesNotCorruptTheSave(GameTestHelper helper) {
        PlayerDataChecks.aHoleInAValueDoesNotCorruptTheSave(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void setAsideCopiesDoNotGrowForever(GameTestHelper helper) {
        PlayerDataChecks.setAsideCopiesDoNotGrowForever(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void respawnListenersKeepWhatTheySet(GameTestHelper helper) {
        PlayerDataChecks.respawnListenersKeepWhatTheySet(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void aValueTooBigToSendIsSkipped(GameTestHelper helper) {
        SyncChecks.aValueTooBigToSendIsSkipped(helper, CLIENT);
    }
}
