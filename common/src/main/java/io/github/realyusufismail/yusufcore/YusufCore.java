package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.network.Packets;
import io.github.realyusufismail.yusufcore.platform.Services;
import io.github.realyusufismail.yusufcore.player.PlayerDataType;
import io.github.realyusufismail.yusufcore.player.PlayerSync;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The core mod. Each loader's entry point calls {@link #init()} once; other mods never need to. */
public final class YusufCore {
    public static final String MOD_ID = "yusufcore";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private YusufCore() {
    }

    /** Called by the core's own entry points. */
    public static void init() {
        LOGGER.debug("Loading on {}", Services.PLATFORM.platformName());
        PlayerSync.registerPackets();
    }

    /** For the core's loader modules: mods have finished loading, so nothing more can be registered. */
    public static void finishLoading() {
        Packets.freeze();
        PlayerDataType.freeze();
    }
}
