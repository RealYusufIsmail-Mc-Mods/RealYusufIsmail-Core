package io.github.realyusufismail.yusufcore.platform;

import net.minecraft.world.item.CreativeModeTab;

/** The few things that differ between loaders. Get it from {@link Services#PLATFORM}. */
public interface PlatformHelper {
    /** "Fabric", "NeoForge" or "Forge". */
    String platformName();

    /** Whether a mod with this id is installed. */
    boolean isModLoaded(String id);

    /** True when running from a development environment rather than a normal game. */
    boolean isDevelopmentEnvironment();

    /** A creative tab builder that does not need a row and column. */
    CreativeModeTab.Builder creativeTabBuilder();
}
