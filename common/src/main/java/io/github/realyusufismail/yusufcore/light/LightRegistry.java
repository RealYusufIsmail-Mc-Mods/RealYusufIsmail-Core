package io.github.realyusufismail.yusufcore.light;

import org.jetbrains.annotations.ApiStatus;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/**
 * The mods' light sources and entity rules. Mods use it through {@code ClientLights}. It has no client code, so
 * it can be tested on a server. Registering is safe from any thread, the rest belongs to the render thread.
 *
 * @param <F> what a source is given each frame
 */
@ApiStatus.Internal
public final class LightRegistry<F> {
    private final Set<ResourceLocation> ids = ConcurrentHashMap.newKeySet();
    private final List<Source<F>> sources = new CopyOnWriteArrayList<>();
    private final List<Rule> rules = new CopyOnWriteArrayList<>();

    /** @throws IllegalStateException if the id is taken */
    public void eachFrame(ResourceLocation id, Consumer<? super F> source) {
        Objects.requireNonNull(source, "source");
        claim(id);
        sources.add(new Source<>(id, source));
    }

    /** @throws IllegalStateException if the id is taken */
    public void forEntities(ResourceLocation id, Predicate<? super Entity> matches, LightStyle style) {
        Objects.requireNonNull(matches, "matches");
        Objects.requireNonNull(style, "style");
        claim(id);
        rules.add(new Rule(id, matches, style));
    }

    /** Runs every source. One that throws is logged and never run again. */
    public void run(Function<ResourceLocation, ? extends F> frameOf) {
        for (Source<F> source : sources) {
            try {
                source.action().accept(frameOf.apply(source.id()));
            } catch (Exception | LinkageError | AssertionError e) {
                sources.remove(source);
                LightFailures.report(source.id(), e);
            }
        }
    }

    /**
     * Adds a light for each entity a rule matches and that has none yet, going over the entities once. Call it
     * every frame: a rule's light goes out once its entity is not among those which matched.
     *
     * @param find   the entity with an id, or null
     * @param middle where an entity's light is
     */
    public void light(Iterable<? extends Entity> entities, MovingLights lights, IntFunction<? extends Entity> find,
                      Function<? super Entity, Vec3> middle) {
        if (rules.isEmpty()) {
            return;
        }
        rules.forEach(rule -> rule.matched.clear());
        for (Entity entity : entities) {
            for (Rule rule : rules) {
                if (!matches(rule, entity)) {
                    continue;
                }
                int id = entity.getId();
                rule.matched.add(id);
                LightKey key = new LightKey(rule.id, id);
                if (!lights.contains(key)) {
                    lights.put(key, rule.style, new EntityGlow(
                            () -> !rule.failed && rule.matched.contains(id) ? find.apply(id) : null, middle));
                }
            }
        }
    }

    private boolean matches(Rule rule, Entity entity) {
        if (rule.failed) {
            return false;
        }
        try {
            return rule.matches.test(entity);
        } catch (Exception | LinkageError | AssertionError e) {
            rule.failed = true;
            rules.remove(rule);
            LightFailures.report(rule.id, e);
            return false;
        }
    }

    private void claim(ResourceLocation id) {
        if (!ids.add(Objects.requireNonNull(id, "id"))) {
            throw new IllegalStateException("The light source " + id + " is already registered.");
        }
    }

    private record Source<F>(ResourceLocation id, Consumer<? super F> action) {
    }

    private static final class Rule {
        private final ResourceLocation id;
        private final Predicate<? super Entity> matches;
        private final LightStyle style;
        // the entities which matched this frame, so that their glows don't ask again
        private final Set<Integer> matched = new HashSet<>();
        private boolean failed;

        private Rule(ResourceLocation id, Predicate<? super Entity> matches, LightStyle style) {
            this.id = id;
            this.matches = matches;
            this.style = style;
        }
    }
}
