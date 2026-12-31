# RealYusufIsmail Core

A library mod (`yusufcore`) packed inside other mods' jars. Minecraft 1.21.1, Java 21, Fabric, NeoForge
and Forge. Versions are in `gradle.properties`.

## Layout

- `common/` the public API. Compiles against vanilla Minecraft only.
- `fabric/`, `neoforge/`, `forge/` entry points, platform helpers, registration and event wiring.
- `*/src/testmod/` the `yusufcoretest` mod and its GameTests. Never part of a released jar.

## Commands

```bash
./gradlew :fabric:compileJava      # one module while working
./gradlew build                    # all jars
./gradlew :fabric:runGameTestServer    # also :neoforge: and :forge:
tools/two-mods/check.sh            # two mods carrying different core versions, on real servers
```

Read the GameTest log for `All N required tests passed`. Gradle can succeed when the server crashed or
ran no tests.

## Rules

- Code comes in only when two mods need it.
- Never assume there is only one mod using the core. State shared between mods is keyed by mod id or a
  `ResourceLocation`.
- A change to the public API breaks other mods. Treat it that way.
- Every feature is tested through `yusufcoretest`, as a real mod would use it.
