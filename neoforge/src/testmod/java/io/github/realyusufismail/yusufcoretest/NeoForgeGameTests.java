package io.github.realyusufismail.yusufcoretest;

import io.github.realyusufismail.yusufcore.registry.NeoForgeRegistration;
import io.github.realyusufismail.yusufcore.registry.RegistrationProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(YusufCoreTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class NeoForgeGameTests {
    private static final TestClient CLIENT = new NeoForgeTestClient();
    private static final String EMPTY = "empty";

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
                () -> NeoForgeRegistration.register(YusufCoreTest.MOD_ID, NeoForge.EVENT_BUS));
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
        helper.assertFalse(BuiltInRegistries.ITEM.containsKey(YusufCoreTestNeoForge.UNATTACHED_ITEM),
                "an entry was registered on another mod's bus");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void everyPacketCanBeReadBack(GameTestHelper helper) {
        PacketChecks.everyPacketCanBeReadBack(helper);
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

    @GameTest(template = EMPTY)
    public static void lightStopsAtAWall(GameTestHelper helper) {
        LightChecks.lightStopsAtAWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightDoesNotSqueezeBetweenEdges(GameTestHelper helper) {
        LightChecks.lightDoesNotSqueezeBetweenEdges(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightFollowsVanillaBlocks(GameTestHelper helper) {
        LightChecks.lightFollowsVanillaBlocks(helper);
    }

    @GameTest(template = EMPTY)
    public static void lightWeakensWithDistance(GameTestHelper helper) {
        LightChecks.lightWeakensWithDistance(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightFadesInAndOut(GameTestHelper helper) {
        LightChecks.lightFadesInAndOut(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void unmovedLightDoesNoWork(GameTestHelper helper) {
        LightChecks.unmovedLightDoesNoWork(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void movedLightFloodsOnlyInANewBlock(GameTestHelper helper) {
        LightChecks.movedLightFloodsOnlyInANewBlock(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void changedBlockUpdatesNearbyLights(GameTestHelper helper) {
        LightChecks.changedBlockUpdatesNearbyLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void loadedChunkUpdatesNearbyLights(GameTestHelper helper) {
        LightChecks.loadedChunkUpdatesNearbyLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightCanBeStartedAgain(GameTestHelper helper) {
        LightChecks.lightCanBeStartedAgain(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightStaysOnTheNearSideOfAWall(GameTestHelper helper) {
        LightChecks.lightStaysOnTheNearSideOfAWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightReportsTheSectionsThatChanged(GameTestHelper helper) {
        LightChecks.lightReportsTheSectionsThatChanged(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightLevelsCanBeReadDuringUpdates(GameTestHelper helper) {
        LightChecks.lightLevelsCanBeReadDuringUpdates(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void movingLightsKeepToTheLimit(GameTestHelper helper) {
        LightChecks.movingLightsKeepToTheLimit(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void travellingGlowFliesToItsTarget(GameTestHelper helper) {
        LightChecks.travellingGlowFliesToItsTarget(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void colouredLightStaysOffWithOtherRenderers(GameTestHelper helper) {
        LightChecks.colouredLightStaysOffWithOtherRenderers(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightAtlasKeepsEachFieldInItsSlot(GameTestHelper helper) {
        LightChecks.lightAtlasKeepsEachFieldInItsSlot(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightTintWeighsTheLights(GameTestHelper helper) {
        LightChecks.lightTintWeighsTheLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightTintFollowsAMover(GameTestHelper helper) {
        LightChecks.lightTintFollowsAMover(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void stoppedLightLosesItsTint(GameTestHelper helper) {
        LightChecks.stoppedLightLosesItsTint(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void onlySmoothFlickeringLightsFlicker(GameTestHelper helper) {
        LightChecks.onlySmoothFlickeringLightsFlicker(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void colouredLightTintsAWhiteWall(GameTestHelper helper) {
        LightChecks.colouredLightTintsAWhiteWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightsOfTwoModsDoNotReplaceEachOther(GameTestHelper helper) {
        LightChecks.lightsOfTwoModsDoNotReplaceEachOther(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void theNearestSixteenOfAllModsAreDrawn(GameTestHelper helper) {
        LightChecks.theNearestSixteenOfAllModsAreDrawn(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aGlowThatThrowsIsDropped(GameTestHelper helper) {
        LightChecks.aGlowThatThrowsIsDropped(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aSourceThatThrowsIsDropped(GameTestHelper helper) {
        LightChecks.aSourceThatThrowsIsDropped(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aLightSourceIdIsTakenOnce(GameTestHelper helper) {
        LightChecks.aLightSourceIdIsTakenOnce(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void entityRulesFollowMatchingEntities(GameTestHelper helper) {
        LightChecks.entityRulesFollowMatchingEntities(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aTimedGlowEndsOnTime(GameTestHelper helper) {
        LightChecks.aTimedGlowEndsOnTime(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void theMovingLightSettingIsKept(GameTestHelper helper) {
        LightChecks.theMovingLightSettingIsKept(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void brokenLightCodeIsLoggedOnceAnOwner(GameTestHelper helper) {
        LightChecks.brokenLightCodeIsLoggedOnceAnOwner(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aKeyThatChangesDoesNotBreakTheFrame(GameTestHelper helper) {
        LightChecks.aKeyThatChangesDoesNotBreakTheFrame(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aGlowCanClearAndAddLights(GameTestHelper helper) {
        LightChecks.aGlowCanClearAndAddLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void puttingTheSameLightEveryFrameKeepsIt(GameTestHelper helper) {
        LightChecks.puttingTheSameLightEveryFrameKeepsIt(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void onlyDrawnLightsHoldASource(GameTestHelper helper) {
        LightChecks.onlyDrawnLightsHoldASource(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rebuildingKeepsTheLights(GameTestHelper helper) {
        LightChecks.rebuildingKeepsTheLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aRemovedLightFadesOut(GameTestHelper helper) {
        LightChecks.aRemovedLightFadesOut(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void lightsWaitWhileNothingIsDrawn(GameTestHelper helper) {
        LightChecks.lightsWaitWhileNothingIsDrawn(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aLightStyleIsCheckedAndCompared(GameTestHelper helper) {
        LightChecks.aLightStyleIsCheckedAndCompared(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void aSettingsFileThatCannotBeReadIsLeftAlone(GameTestHelper helper) {
        LightChecks.aSettingsFileThatCannotBeReadIsLeftAlone(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void anImportedModeNeverReplacesAChosenOne(GameTestHelper helper) {
        LightChecks.anImportedModeNeverReplacesAChosenOne(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void twoThreadsSavingSettingsKeepBoth(GameTestHelper helper) {
        LightChecks.twoThreadsSavingSettingsKeepBoth(helper);
        helper.succeed();
    }
}
