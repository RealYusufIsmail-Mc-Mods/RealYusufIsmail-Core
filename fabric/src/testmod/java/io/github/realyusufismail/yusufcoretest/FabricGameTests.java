package io.github.realyusufismail.yusufcoretest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class FabricGameTests implements FabricGameTest {
    private static final TestClient CLIENT = new FabricTestClient();
    private static final String EMPTY = "yusufcoretest:empty";

    @GameTest(template = EMPTY)
    public void registeredContent(GameTestHelper helper) {
        GameTestChecks.registeredContent(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void jsonLoaded(GameTestHelper helper) {
        GameTestChecks.jsonLoaded(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void duplicateLoaderIdThrows(GameTestHelper helper) {
        GameTestChecks.duplicateLoaderIdThrows(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void cooldowns(GameTestHelper helper) {
        GameTestChecks.cooldowns(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void cooldownsClear(GameTestHelper helper) {
        GameTestChecks.cooldownsClear(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void leavingClearsCooldowns(GameTestHelper helper) {
        GameTestChecks.leavingClearsCooldowns(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY, batch = "reload", timeoutTicks = 6000)
    public void jsonSurvivesReload(GameTestHelper helper) {
        GameTestChecks.jsonSurvivesReload(helper);
    }

    @GameTest(template = EMPTY)
    public void everyPacketCanBeReadBack(GameTestHelper helper) {
        PacketChecks.everyPacketCanBeReadBack(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void registeringTwiceOrLateThrows(GameTestHelper helper) {
        PacketChecks.registeringTwiceOrLateThrows(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void dataSavesAndLoads(GameTestHelper helper) {
        PlayerDataChecks.dataSavesAndLoads(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void dataThatCannotBeReadIsKept(GameTestHelper helper) {
        PlayerDataChecks.dataThatCannotBeReadIsKept(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aValueThatCannotBeSavedDoesNotLoseTheRest(GameTestHelper helper) {
        PlayerDataChecks.aValueThatCannotBeSavedDoesNotLoseTheRest(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void clientboundPacketsOnlyReachClientsThatHaveThem(GameTestHelper helper) {
        PacketChecks.clientboundPacketsOnlyReachClientsThatHaveThem(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void dataSurvivesRejoining(GameTestHelper helper) {
        PlayerDataChecks.dataSurvivesRejoining(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void respawningKeepsWhatItShould(GameTestHelper helper) {
        PlayerDataChecks.respawningKeepsWhatItShould(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void changingDimensionKeepsData(GameTestHelper helper) {
        PlayerDataChecks.changingDimensionKeepsData(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public void serverboundPacketsReachTheirHandlers(GameTestHelper helper) {
        PacketChecks.serverboundPacketsReachTheirHandlers(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 200)
    public void onlyChangesAreSent(GameTestHelper helper) {
        SyncChecks.onlyChangesAreSent(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 600)
    public void othersGetOnlyWhatIsForEveryone(GameTestHelper helper) {
        SyncChecks.othersGetOnlyWhatIsForEveryone(helper, CLIENT);
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public void theClientStoreReadsAndForgets(GameTestHelper helper) {
        SyncChecks.theClientStoreReadsAndForgets(helper, CLIENT);
    }

    @GameTest(template = EMPTY)
    public void anOldSaveCanBeConvertedWhileLoading(GameTestHelper helper) {
        PlayerDataChecks.anOldSaveCanBeConvertedWhileLoading(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aHoleInAValueDoesNotCorruptTheSave(GameTestHelper helper) {
        PlayerDataChecks.aHoleInAValueDoesNotCorruptTheSave(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void setAsideCopiesDoNotGrowForever(GameTestHelper helper) {
        PlayerDataChecks.setAsideCopiesDoNotGrowForever(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void respawnListenersKeepWhatTheySet(GameTestHelper helper) {
        PlayerDataChecks.respawnListenersKeepWhatTheySet(helper, CLIENT);
        helper.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public void aValueTooBigToSendIsSkipped(GameTestHelper helper) {
        SyncChecks.aValueTooBigToSendIsSkipped(helper, CLIENT);
    }

    @GameTest(template = EMPTY)
    public void lightStopsAtAWall(GameTestHelper helper) {
        LightChecks.lightStopsAtAWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightDoesNotSqueezeBetweenEdges(GameTestHelper helper) {
        LightChecks.lightDoesNotSqueezeBetweenEdges(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightFollowsVanillaBlocks(GameTestHelper helper) {
        LightChecks.lightFollowsVanillaBlocks(helper);
    }

    @GameTest(template = EMPTY)
    public void lightWeakensWithDistance(GameTestHelper helper) {
        LightChecks.lightWeakensWithDistance(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightFadesInAndOut(GameTestHelper helper) {
        LightChecks.lightFadesInAndOut(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void unmovedLightDoesNoWork(GameTestHelper helper) {
        LightChecks.unmovedLightDoesNoWork(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void movedLightFloodsOnlyInANewBlock(GameTestHelper helper) {
        LightChecks.movedLightFloodsOnlyInANewBlock(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void changedBlockUpdatesNearbyLights(GameTestHelper helper) {
        LightChecks.changedBlockUpdatesNearbyLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void loadedChunkUpdatesNearbyLights(GameTestHelper helper) {
        LightChecks.loadedChunkUpdatesNearbyLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightCanBeStartedAgain(GameTestHelper helper) {
        LightChecks.lightCanBeStartedAgain(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightStaysOnTheNearSideOfAWall(GameTestHelper helper) {
        LightChecks.lightStaysOnTheNearSideOfAWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightReportsTheSectionsThatChanged(GameTestHelper helper) {
        LightChecks.lightReportsTheSectionsThatChanged(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightLevelsCanBeReadDuringUpdates(GameTestHelper helper) {
        LightChecks.lightLevelsCanBeReadDuringUpdates(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void movingLightsKeepToTheLimit(GameTestHelper helper) {
        LightChecks.movingLightsKeepToTheLimit(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void travellingGlowFliesToItsTarget(GameTestHelper helper) {
        LightChecks.travellingGlowFliesToItsTarget(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void colouredLightStaysOffWithOtherRenderers(GameTestHelper helper) {
        LightChecks.colouredLightStaysOffWithOtherRenderers(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightAtlasKeepsEachFieldInItsSlot(GameTestHelper helper) {
        LightChecks.lightAtlasKeepsEachFieldInItsSlot(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightTintWeighsTheLights(GameTestHelper helper) {
        LightChecks.lightTintWeighsTheLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightTintFollowsAMover(GameTestHelper helper) {
        LightChecks.lightTintFollowsAMover(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void stoppedLightLosesItsTint(GameTestHelper helper) {
        LightChecks.stoppedLightLosesItsTint(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void onlySmoothFlickeringLightsFlicker(GameTestHelper helper) {
        LightChecks.onlySmoothFlickeringLightsFlicker(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void colouredLightTintsAWhiteWall(GameTestHelper helper) {
        LightChecks.colouredLightTintsAWhiteWall(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightsOfTwoModsDoNotReplaceEachOther(GameTestHelper helper) {
        LightChecks.lightsOfTwoModsDoNotReplaceEachOther(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void theNearestSixteenOfAllModsAreDrawn(GameTestHelper helper) {
        LightChecks.theNearestSixteenOfAllModsAreDrawn(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aGlowThatThrowsIsDropped(GameTestHelper helper) {
        LightChecks.aGlowThatThrowsIsDropped(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aSourceThatThrowsIsDropped(GameTestHelper helper) {
        LightChecks.aSourceThatThrowsIsDropped(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aLightSourceIdIsTakenOnce(GameTestHelper helper) {
        LightChecks.aLightSourceIdIsTakenOnce(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void entityRulesFollowMatchingEntities(GameTestHelper helper) {
        LightChecks.entityRulesFollowMatchingEntities(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aTimedGlowEndsOnTime(GameTestHelper helper) {
        LightChecks.aTimedGlowEndsOnTime(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void theMovingLightSettingIsKept(GameTestHelper helper) {
        LightChecks.theMovingLightSettingIsKept(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void brokenLightCodeIsLoggedOnceAnOwner(GameTestHelper helper) {
        LightChecks.brokenLightCodeIsLoggedOnceAnOwner(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aKeyThatChangesDoesNotBreakTheFrame(GameTestHelper helper) {
        LightChecks.aKeyThatChangesDoesNotBreakTheFrame(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aGlowCanClearAndAddLights(GameTestHelper helper) {
        LightChecks.aGlowCanClearAndAddLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void puttingTheSameLightEveryFrameKeepsIt(GameTestHelper helper) {
        LightChecks.puttingTheSameLightEveryFrameKeepsIt(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void onlyDrawnLightsHoldASource(GameTestHelper helper) {
        LightChecks.onlyDrawnLightsHoldASource(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void rebuildingKeepsTheLights(GameTestHelper helper) {
        LightChecks.rebuildingKeepsTheLights(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aRemovedLightFadesOut(GameTestHelper helper) {
        LightChecks.aRemovedLightFadesOut(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void lightsWaitWhileNothingIsDrawn(GameTestHelper helper) {
        LightChecks.lightsWaitWhileNothingIsDrawn(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aLightStyleIsCheckedAndCompared(GameTestHelper helper) {
        LightChecks.aLightStyleIsCheckedAndCompared(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void aSettingsFileThatCannotBeReadIsLeftAlone(GameTestHelper helper) {
        LightChecks.aSettingsFileThatCannotBeReadIsLeftAlone(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void anImportedModeNeverReplacesAChosenOne(GameTestHelper helper) {
        LightChecks.anImportedModeNeverReplacesAChosenOne(helper);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public void twoThreadsSavingSettingsKeepBoth(GameTestHelper helper) {
        LightChecks.twoThreadsSavingSettingsKeepBoth(helper);
        helper.succeed();
    }
}
