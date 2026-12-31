package io.github.realyusufismail.yusufcore.light;

import io.github.realyusufismail.yusufcore.client.ClientSettings;
import org.jetbrains.annotations.ApiStatus;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/** How moving light is drawn. One setting for every mod. */
public enum LightMode {
    SMOOTH, FAST, OFF;

    private static final String KEY = "movingLight";
    private static final List<String> OTHER_RENDERERS =
            List.of("sodium", "embeddium", "rubidium", "iris", "oculus", "canvas", "vulkanmod");

    public LightMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    @ApiStatus.Internal
    public boolean colours(Predicate<String> isModLoaded) {
        return this != OFF && OTHER_RENDERERS.stream().noneMatch(isModLoaded);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    @ApiStatus.Internal
    public static LightMode load(Path file) {
        String saved = ClientSettings.get(file, KEY).orElse(null);
        for (LightMode mode : values()) {
            if (mode.id().equals(saved)) {
                return mode;
            }
        }
        return SMOOTH;
    }

    @ApiStatus.Internal
    public static void save(Path file, LightMode mode) {
        ClientSettings.save(file, KEY, mode.id());
    }

    /** Saves the mode only if the file has none, and says whether it did. */
    @ApiStatus.Internal
    public static boolean saveIfAbsent(Path file, LightMode mode) {
        return ClientSettings.saveIfAbsent(file, KEY, mode.id());
    }

    /** Whether the file holds this setting at all, whatever it says. */
    @ApiStatus.Internal
    public static boolean isSaved(Path file) {
        return ClientSettings.get(file, KEY).isPresent();
    }
}
