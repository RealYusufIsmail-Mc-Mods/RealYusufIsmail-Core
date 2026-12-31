package io.github.realyusufismail.yusufcore.client;

import io.github.realyusufismail.yusufcore.YusufCore;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

/**
 * Small settings kept on this computer, in a {@code .properties} file. It has no Minecraft classes, so any side
 * can load it. A file that cannot be read or written is logged and otherwise ignored.
 */
public final class ClientSettings {
    private ClientSettings() {
    }

    /** The whole file, or nothing if it is missing or broken. */
    public static Properties load(Path file) {
        Properties properties = new Properties();
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                properties.load(reader);
            } catch (IOException | IllegalArgumentException e) {
                YusufCore.LOGGER.warn("Could not read {}", file, e);
                properties.clear();
            }
        }
        return properties;
    }

    public static Optional<String> get(Path file, String key) {
        return Optional.ofNullable(load(file).getProperty(key));
    }

    /** Sets one key and keeps the others. */
    public static void save(Path file, String key, String value) {
        Properties properties = load(file);
        properties.setProperty(key, value);
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Writer writer = Files.newBufferedWriter(file)) {
                properties.store(writer, null);
            }
        } catch (IOException e) {
            YusufCore.LOGGER.warn("Could not save {}", file, e);
        }
    }
}
