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
}
