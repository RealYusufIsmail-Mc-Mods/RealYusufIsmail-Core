package io.github.realyusufismail.yusufcore;

import io.github.realyusufismail.yusufcore.platform.Services;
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
    }
}
