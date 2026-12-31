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
}
