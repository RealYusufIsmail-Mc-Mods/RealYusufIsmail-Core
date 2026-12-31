package io.github.realyusufismail.yusufcore.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Loads every JSON file under {@code data/<namespace>/<folder>/} with a codec. A bad file is logged
 * with the owning mod's logger and skipped, and the rest still load. Reloads with {@code /reload} once
 * registered with {@link DataLoaders#register}.
 *
 * <p>The folder is read in <em>every</em> namespace, so two mods using the same folder name read each
 * other's files. Pick a folder of your own, such as {@code <modid>/heroes}.
 */
public class JsonDataLoader<T> extends SimplePreparableReloadListener<JsonDataLoader.Files> {
    private final String folder;
    private final Codec<T> codec;
    private final Logger logger;
    private volatile Map<ResourceLocation, T> entries = Map.of();
    private volatile Set<ResourceLocation> skipped = Set.of();

    public JsonDataLoader(String folder, Codec<T> codec, Logger logger) {
        this.folder = folder;
        this.codec = codec;
        this.logger = logger;
    }

    /** The files of one reload: what parsed as JSON, and the ids of what did not. */
    protected record Files(Map<ResourceLocation, JsonElement> parsed, Set<ResourceLocation> unreadable) {
    }

    @Override
    protected Files prepare(ResourceManager resourceManager, ProfilerFiller profiler) {
        FileToIdConverter converter = FileToIdConverter.json(folder);
        Map<ResourceLocation, JsonElement> parsed = new LinkedHashMap<>();
        Set<ResourceLocation> unreadable = new LinkedHashSet<>();
        converter.listMatchingResources(resourceManager).forEach((file, resource) -> {
            ResourceLocation id = converter.fileToId(file);
            try (Reader reader = resource.openAsReader()) {
                parsed.put(id, JsonParser.parseReader(reader));
            } catch (IOException | JsonParseException e) {
                logger.error("Skipping {} {}: not readable as JSON", folder, id, e);
                unreadable.add(id);
            }
        });
        return new Files(parsed, unreadable);
    }

    @Override
    protected void apply(Files files, ResourceManager resourceManager, ProfilerFiller profiler) {
        replace(files.parsed(), files.unreadable());
    }

    /** Replaces what is loaded with these files, keyed by id. */
    public void load(Map<ResourceLocation, JsonElement> files) {
        replace(files, Set.of());
    }

    private void replace(Map<ResourceLocation, JsonElement> files, Set<ResourceLocation> unreadable) {
        Map<ResourceLocation, T> loaded = new LinkedHashMap<>();
        Set<ResourceLocation> failed = new LinkedHashSet<>(unreadable);
        files.forEach((id, json) -> {
            try {
                codec.parse(JsonOps.INSTANCE, json)
                        .ifSuccess(value -> loaded.put(id, value))
                        .ifError(error -> {
                            logger.error("Skipping {} {}: {}", folder, id, error.message());
                            failed.add(id);
                        });
            } catch (RuntimeException e) {
                // Some codecs throw instead of returning an error.
                logger.error("Skipping {} {}", folder, id, e);
                failed.add(id);
            }
        });
        entries = Collections.unmodifiableMap(loaded);
        skipped = Collections.unmodifiableSet(failed);
        logger.info("Loaded {} {}", loaded.size(), folder);
    }

    /** The files the last load could not read. */
    public Set<ResourceLocation> skipped() {
        return skipped;
    }

    /** Everything the last load read. */
    public Map<ResourceLocation, T> all() {
        return entries;
    }

    public Optional<T> get(ResourceLocation id) {
        return Optional.ofNullable(entries.get(id));
    }
}
