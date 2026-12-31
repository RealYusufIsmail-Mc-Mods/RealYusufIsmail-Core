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
    public void theClientStoreReadsWhatIsSent(GameTestHelper helper) {
        SyncChecks.theClientStoreReadsWhatIsSent(helper, CLIENT);
    }
}
