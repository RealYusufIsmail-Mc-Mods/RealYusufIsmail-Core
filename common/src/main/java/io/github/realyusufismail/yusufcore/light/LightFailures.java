package io.github.realyusufismail.yusufcore.light;

import io.github.realyusufismail.yusufcore.YusufCore;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

final class LightFailures {
    private static final Set<Object> REPORTED = ConcurrentHashMap.newKeySet();

    private LightFailures() {
    }

    // once an owner, so a mod that keeps adding broken lights can't fill the log
    static void report(Object owner, Throwable failure) {
        if (REPORTED.add(owner)) {
            YusufCore.LOGGER.error("The light code of {} failed and was dropped", owner, failure);
        }
    }
}
