# Moving light

One engine in the core lights the world for every installed mod. It is drawn on each client only. The README shows how to add a light. The engine was written for Harry Potter and moved here in 1.0.0.

## What it does

| Feature | Detail |
|---|---|
| Moves smoothly | A light can sit at any point and moves between ticks |
| Stops at walls | Spreads through open space, so it doesn't shine through stone |
| Feels alive | Fades in and out, and can flicker slightly in its colour |
| Coloured | Each light colours what it shines on |
| Shared | The nearest 16 lights to the camera are drawn, whichever mods they come from |

It only changes what you see. The server does not know about it, so monsters can still spawn in the light. Nothing is sent between players: a mod that wants others to see a light adds it on every client from state they already have.

## How it works

**Engine** (`light` package). A list of lights in `common`, each with a position, radius, strength, colour and fade. For each one that moved or changed it spreads light outwards through open blocks, about 14 blocks at most, and gives every block a brightness. This part has no drawing code, so it can be tested without the game window.

How the core behaves:

- Light stops at the same blocks and faces as torch light. Water and leaves dim it no more than air, as in vanilla.
- It cuts diagonally only through fully open blocks, so it never slips between two walls that touch at an edge. Slabs, stairs and other shaped blocks are reached through their faces.
- A light that starts inside a wall lights the near side only.
- A light updates at most every 50 ms. It searches the blocks again only when it enters a new block or a block near it changes.
- `update` runs on one thread and returns the chunk sections to redraw, including a section next to a changed block, because a face is lit by the block in front of it. `level` and `blockLevel` can be read from any thread. Everything else belongs to the `update` thread.
- For block light, use `blockLevel`. Sections are only reported when that whole number changes.
- The drawing code must call `blockChanged` for block changes and `chunkChanged` for chunks that load or unload. The core can't see either.
- `clear` returns the sections to redraw, for turning the light off in the settings.
- Starting a light again while it fades out carries on from its current strength.
- The clock given to `update` must never go back. Use `Util.getMillis()`.
- Known limit: in tight clutter a block can jump by a few levels when the light enters a new block, because the way around is measured between block centres.

**Lights.** `MovingLights` holds every light, keyed by its owner and the owner's own key. Each has a `LightGlow`, asked once a frame whether it shines and where it is. A source, glow or entity rule that throws is logged once for its owner and dropped, and the other lights carry on.

- Only the nearest 16 hold a `LightSource`, which is about 195 KB. A light gets one when it comes among them and loses it when it leaves, so it fades in again when it comes back.
- Putting a light with the same key and an equal style swaps the glow and changes nothing else. A different style replaces the light.
- A removed light fades out as if its glow had stopped shining.

**Client** (`client/light`). `ClientLights` is what mods call. `LightRendering` owns one engine for the level the player is in and is what the mixins call. Once a frame it runs each mod's sources, adds lights for the entities that rules match, moves the lights, updates the engine and marks the changed chunk sections to redraw.

- Changing level or leaving drops every light. Sources and rules stay.
- When the renderer starts over (F3+A, a resource reload, a new render distance), the lights carry on: each spreads again at its current strength.
- While the setting is Off, nothing is drawn or spread, and sources and rules are not run. Lights are kept, new ones are stored, and those which finish are forgotten. Turning it on again brings back what is still shining.

**Drawing, step 1: block light.** The mixins are in `mixin/client`, and one more in the Fabric module:

| What is lit | Hook |
|---|---|
| Blocks with smooth lighting on or off, liquids, block entities, particles | `LevelRenderer.getLightColor`. NeoForge and Forge's own block lighters ask it too |
| Custom block models with smooth lighting on, on Fabric | `AoCalculator.getLightmapCoordinates`, Fabric's renderer. This class is internal to Fabric, so the mixin is allowed to miss |
| Entities, the hand and what it holds, dropped items | `EntityRenderer.getPackedLightCoords` |

- The hooks raise the block light before it is packed, not the packed result. LambDynamicLights changes the result, and two mods that both replace it cannot both run.
- A leash is not lit, because it asks for block light another way.
- Sodium asks `getLightColor` too, so it needs no code of its own. See [With other mods](#with-other-mods).
- Block light has the normal torch colour and does not flicker.
- Redrawing chunk sections is the main cost.

**Setting.** Smooth, Fast and Off, one for every mod, saved in `config/yusufcore-client.properties` as `movingLight`. The file is written whole and then moved into place. One that cannot be read is never written over, and the choice is then kept until the game closes. Smooth moves the light with the frame. Fast keeps it at block centres, so it redraws less. Off draws nothing. The core has no screen for it: a mod changes it with `ClientLights.cycleMode()` or `setMode`, and brings over an older setting of its own with `importMode`.

**Drawing, step 2: coloured light.** A pass on top of Minecraft's picture, with no chunk redraws. `client/light/TintPass` draws it from the HEAD of `LevelRenderer.renderSectionLayer` for the translucent layer, which every loader calls once a frame, after solid blocks, entities and block entities. It has its own GL program, compiled once from `assets/yusufcore/shaders/light_tint.vsh` and `.fsh`, so no loader needs a shader event.

- One triangle covers the screen. Each pixel's position is rebuilt from the depth of the main target, and its normal from the neighbouring depths.
- It draws into its own framebuffer, which has only the main colour texture, so it can read the depth texture.
- It multiplies the picture, between 0 and 2 for each colour channel. Alpha is left alone.
- Walls: each light's spread is a slot in one 3D texture (`light/LightAtlas`), uploaded when that light spreads again. The shader reads it half a block in front of the surface and leaves closed cells out of the blend, so corners don't go black.
- Movement: the brightness comes from the distance to where the light is this frame. The spread only says how much of it gets there. So the colour moves every frame between the 50 ms updates.
- Strength: a light's weight at a point is its share of all the light there, its own, the other moving lights, and the ambient light. The ambient light is the block and sky light where the light is, sky counting for much more by day, eased over time. So the colour is strong in the dark and faint at noon, or with Night Vision.
- A flickering light flickers by at most 5% in Smooth, in the colour pass only.
- It does no GL work in a frame without lights, and puts back the GL state it changes. If the shader or framebuffer fails, it logs one warning and stays off until the game restarts.
- It is off with the Off setting, and with Sodium, Embeddium, Rubidium, Iris, Oculus, Canvas or VulkanMod installed (`LightMode.colours`). The plain light stays. Only Sodium and Iris were run.

**Known limits of the colour.**

- It only colours what the picture already shows. Where the plain light is dim, such as a short flash in a dark cave, the colour is faint.
- Water, glass, ice and other see-through blocks are not coloured themselves, only what is behind them. Clouds, weather and most particles are not coloured.
- The hand, what it holds and the screen overlays are not coloured. Nothing is coloured while your head is in lava or powder snow.
- A fast light's colour can trail by one update at its front edge, where the light is weakest.

## Limits to hold

- 60 frames a second or better with 8 lights moving, on an Apple M4
- At most one update of the same light every 50 ms, and none when it hasn't moved

## Measured

All of this was measured in Harry Potter 0.2.0, where the engine came from. The lights were that mod's: a player's lit wand, its spells and its ball of light.

### The engine

Apple M4, `java -cp common/build/classes/java/main tools/light/Benchmark.java`. One `update` of 8 lights with radius 14:

| Case | Median | 95th percentile | Worst |
|---|---|---|---|
| Open space, none moving | under 0.001 ms | under 0.001 ms | under 0.001 ms |
| Open space, moving within a block | 0.26 ms | 0.27 ms | 1.4 ms |
| Open space, all changing block | 3.5 ms | 3.8 ms | 4.7 ms |
| Cave, none moving | under 0.001 ms | under 0.001 ms | 0.01 ms |
| Cave, moving within a block | 0.25 ms | 0.26 ms | 1.3 ms |
| Cave, all changing block | 3.2 ms | 3.4 ms | 4.8 ms |

A million `level` reads take 24 ms with 8 lights, about 24 ns each, and 0.7 ms with none. Numbers go up when the Mac is busy.

The same benchmark, run on the same Mac from the core and from Harry Potter in turn, gave the same numbers within its noise.

The benchmark uses made-up blocks, so it leaves out Minecraft's own block lookups. A one-off timing with real blocks on a Fabric test server, with all 8 changing block, took 6.2 ms median and 8.5 ms at the 95th percentile.

### In the game

**Block light only.** One run on Fabric on 30 December 2026, Apple M4 with 16 GB, a 3200 by 1790 window, without LambDynamicLights. A forest at midnight, render distance 12, vsync and frame limit off. Eight players walk in circles at 4.3 blocks a second in every case, so only the number of lights changes. Each case is 10 seconds after a 6 second warm up. Frame times in ms:

| Lights | Setting | Frames a second | Median | 95th | 99th | Slowest | One `update`, 95th and slowest | In `update` each second |
|---|---|---|---|---|---|---|---|---|
| 0, first | | 196 | 4.3 | 10.3 | 14.0 | 26.9 | | 0 |
| 0, last | | 186 | 4.1 | 11.4 | 17.2 | 28.0 | | 0 |
| 1 | Smooth | 185 | 4.4 | 11.0 | 15.9 | 24.4 | 1.9 and 3.1 | 24 ms |
| 8 | Smooth | 166 | 4.8 | 11.5 | 16.6 | 21.4 | 4.7 and 11.5 | 105 ms |
| 1 | Fast | 178 | 4.4 | 11.3 | 15.9 | 26.5 | 1.9 and 3.3 | 24 ms |
| 8 | Fast | 160 | 5.1 | 11.9 | 16.3 | 29.6 | 3.0 and 9.2 | 115 ms |

No frame took over 50 ms. `update` runs on the render thread, and lights switched on together update in the same frame. Fast redrew fewer sections than Smooth (362 against 556 a second with 8 lights) but was not faster in this run.

**With coloured light.** The same forest and window on 30 December 2026, from the finished Fabric jar with no other mods, 10 seconds for each case. The Mac was busier than for the 233 frames a second below, so compare only within this table:

| Case | Frames a second | Median | 95th | 99th | Slowest |
|---|---|---|---|---|---|
| No light, first and last | 160 and 170 | 4.0 and 4.6 ms | 16.3 and 12.0 ms | 22.4 and 18.4 ms | 32 and 31 ms |
| 8 lights | 90 | 9.1 ms | 24.6 ms | 31.2 ms | 77 ms |
| 8 lights on players, each firing a flying light twice a second, and 2 large still lights | 92 | 9.5 ms | 24.0 ms | 29.3 ms | 36 ms |

The colour pass is most of that cost, because every pixel near the lights adds up all of them. A pass over the whole screen without any lights costs about 1 ms. Copying fields to the graphics card and restoring GL state cost nothing that could be measured on their own. Slower graphics cards aren't measured.

## With other mods

Checked in Harry Potter 0.2.0, in a real client on 30 December 2026, by a temporary script: first and third person, behind a wall, turning the light out, walking, a second player, smooth lighting off, and the Fast and Off settings.

| Loader | Mods | Result |
|---|---|---|
| Fabric | Sodium 0.8.15 | Works |
| Fabric, the finished jar | Sodium 0.8.15, Iris 1.8.14-beta.1, Complementary Reimagined 5.10.1 | Works |
| NeoForge 21.1.269 | Sodium 0.8.15 | Works |
| NeoForge 21.1.269 | Sodium 0.8.15, Iris 1.8.14-beta.1, Complementary Reimagined 5.10.1 | Works |

Frame rates from the finished Fabric jar, in the forest scene above but with 10 seconds for each case after a 3 second warm up:

| Mods | No light, first and last | 8 lights, Smooth | Median frame, none and 8 | 99th, 8 lights |
|---|---|---|---|---|
| None | 252 and 251 | 246 | 3.7 and 3.7 ms | 9.3 ms |
| Sodium | 261 and 293 | 271 | 3.4 and 3.3 ms | 9.3 ms |
| Sodium, Iris and the shader pack | 25 and 24 | 24 | 40.5 and 41.2 ms | 64.2 ms |

With no other mods, 8 lights on players who each fired a flying light twice a second and two large still lights gave 233 frames a second, against 253 and 255 without light. The slowest frame took 14 ms. That was before coloured light.

The shader pack is slow on this Mac with or without our light. The table in the section above came from a development run, so don't compare the two.

- Coloured light turns itself off with Sodium and Iris, so the Sodium rows above have the plain light.
- LambDynamicLights 4.8.12 runs next to our light on Fabric and NeoForge. A torch in the hand glows, and only what a mod lights through the core is lit by it.
- Sodium 0.8.15 needs NeoForge 21.1.262 or newer, and the core builds with 21.1.217. For a check, set `ORG_GRADLE_PROJECT_neo_version=21.1.269`.
- Iris crashes in `:fabric:runClient`, because Fabric's development name translator can't read one of its mixins. Use a Loom `ClientProductionRunTask`, which runs the finished jar.

## Risks

- **Chunk redraws can stutter** when running. Fall back to updating less often.
- **The video setting "Chunk Builder: Fully Blocking"** redraws near sections on the main thread, so a moving light will probably stutter with it. Not measured.
- **Optimisation mods change often.** Each needs a check before a release.
- Minecraft's own drawing code changed a lot after 1.21.1, so step 2 must be redone when the core moves version.
