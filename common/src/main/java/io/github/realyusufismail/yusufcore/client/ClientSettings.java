package io.github.realyusufismail.yusufcore.client;

import io.github.realyusufismail.yusufcore.YusufCore;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/**
 * Small settings kept on this computer, in a {@code .properties} file. It has no Minecraft classes, so any side
 * can load it, and any thread can use it. A file which exists but cannot be read is never written over: what is
 * saved then is kept in memory until the game closes.
 */
public final class ClientSettings {
    // what could not be written to each file
    private static final Map<Path, Properties> UNSAVED = new HashMap<>();
    private static final Set<Path> REPORTED = new HashSet<>();

    private ClientSettings() {
    }

    /** The whole file, or nothing if it is missing or broken. */
    public static synchronized Properties load(Path file) {
        Path path = file.toAbsolutePath();
        Properties properties = read(path);
        if (properties == null) {
            properties = new Properties();
        }
        properties.putAll(UNSAVED.getOrDefault(path, new Properties()));
        return properties;
    }

    public static Optional<String> get(Path file, String key) {
        return Optional.ofNullable(load(file).getProperty(key));
    }

    /** Sets one key and keeps the others. */
    public static synchronized void save(Path file, String key, String value) {
        Path path = file.toAbsolutePath();
        Properties properties = read(path);
        if (properties != null) {
            properties.putAll(UNSAVED.getOrDefault(path, new Properties()));
            properties.setProperty(key, value);
            if (write(path, properties)) {
                UNSAVED.remove(path);
                return;
            }
        }
        UNSAVED.computeIfAbsent(path, any -> new Properties()).setProperty(key, value);
    }

    /** Sets the key only if it has no value yet, in one step, and says whether it did. */
    public static synchronized boolean saveIfAbsent(Path file, String key, String value) {
        if (get(file, key).isPresent()) {
            return false;
        }
        save(file, key, value);
        return true;
    }

    // null if there is a file and it cannot be read
    private static Properties read(Path path) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            properties.load(reader);
        } catch (NoSuchFileException e) {
            return properties;
        } catch (IOException | IllegalArgumentException e) {
            if (REPORTED.add(path)) {
                YusufCore.LOGGER.warn("Could not read {}, so it is left as it is", path, e);
            }
            return null;
        }
        return properties;
    }

    // to a new file which then takes the old one's place, so a crash can't leave half a file
    private static boolean write(Path path, Properties properties) {
        Path written = null;
        try {
            Files.createDirectories(path.getParent());
            written = Files.createTempFile(path.getParent(), path.getFileName().toString(), ".tmp");
            try (Writer writer = Files.newBufferedWriter(written)) {
                properties.store(writer, null);
            }
            try {
                Files.move(written, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(written, path, StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            YusufCore.LOGGER.warn("Could not save {}", path, e);
            if (written != null) {
                written.toFile().delete();
            }
            return false;
        }
    }
}
