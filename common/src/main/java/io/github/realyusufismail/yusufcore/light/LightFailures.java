package io.github.realyusufismail.yusufcore.light;

import io.github.realyusufismail.yusufcore.YusufCore;
import org.jetbrains.annotations.ApiStatus;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@ApiStatus.Internal
public final class LightFailures {
    private static final Set<Object> REPORTED = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger LOGGED = new AtomicInteger();

    private LightFailures() {
    }

    // once an owner, so a mod that keeps adding broken lights can't fill the log
    static void report(Object owner, Throwable failure) {
        if (REPORTED.add(owner)) {
            LOGGED.incrementAndGet();
            YusufCore.LOGGER.error("The light code of {} failed and was dropped", owner, failure);
        }
    }

    /** How many failures have been logged, for the tests. */
    public static int logged() {
        return LOGGED.get();
    }
}
