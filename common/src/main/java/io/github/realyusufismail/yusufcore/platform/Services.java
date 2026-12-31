package io.github.realyusufismail.yusufcore.platform;

import java.util.ServiceLoader;

/** Finds the loader specific implementations. */
public final class Services {
    public static final PlatformHelper PLATFORM = load(PlatformHelper.class);

    private Services() {
    }

    /** The first implementation of a service listed in META-INF/services. */
    public static <T> T load(Class<T> clazz) {
        return ServiceLoader.load(clazz, Services.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Failed to load service for " + clazz.getName()));
    }
}
