# RealYusufIsmail Core

A library shared by RealYusufIsmail's Minecraft mods. It is for Minecraft 1.21.1 and Java 21 on Fabric,
NeoForge and Forge, with mod id `yusufcore`. Several mods can carry it and run in the same game.

It is in beta, on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/realyusufismail-core), and may still
change before 1.0.0. Versions for older Minecraft are on the `1.16.5` and other branches.

The examples below belong to a mod called `mymod`.

## Use it in your mod

From 1.0.0, the core will be on Maven Central as `yusufcore-common-1.21.1`, `yusufcore-fabric-1.21.1`,
`yusufcore-neoforge-1.21.1` and `yusufcore-forge-1.21.1`, under `io.github.realyusufismail`. Each loader
build depends on its own artifact and packs it inside the mod's jar, so players install only your mod.
Shared code can compile against the common one with `compileOnly`. All need `mavenCentral()` in
`repositories`.

```groovy
// Fabric, with Fabric Loom
dependencies {
    modImplementation "io.github.realyusufismail:yusufcore-fabric-1.21.1:1.0.0"
    include "io.github.realyusufismail:yusufcore-fabric-1.21.1:1.0.0"
}

// NeoForge, with ModDevGradle
dependencies {
    implementation "io.github.realyusufismail:yusufcore-neoforge-1.21.1:1.0.0"
    jarJar "io.github.realyusufismail:yusufcore-neoforge-1.21.1:1.0.0"
}

// Forge, with ForgeGradle 7
plugins {
    id 'net.minecraftforge.jarjar' version '0.2.3'
}

jarJar.register()

dependencies {
    implementation "io.github.realyusufismail:yusufcore-forge-1.21.1:1.0.0"
    jarJar "io.github.realyusufismail:yusufcore-forge-1.21.1:1.0.0"
}
```

On Forge, release the jar ending in `-all.jar`. The other one does not contain the core.

Mods can carry different versions of the core. The loader runs the newest one.

## Entry points

The core sets itself up on every loader. Your mod calls its own common init, and on NeoForge and Forge
also attaches its registrations to its own mod bus.

```java
// Fabric
public class MyModFabric implements ModInitializer {
    public void onInitialize() {
        MyMod.init();
    }
}

// NeoForge
@Mod(MyMod.MOD_ID)
public class MyModNeoForge {
    public MyModNeoForge(IEventBus modBus) {
        MyMod.init();
        NeoForgeRegistration.register(MyMod.MOD_ID, modBus);
    }
}

// Forge
@Mod(MyMod.MOD_ID)
public class MyModForge {
    public MyModForge(FMLJavaModLoadingContext context) {
        MyMod.init();
        ForgeRegistration.register(MyMod.MOD_ID, context.getModEventBus());
    }
}
```

Your mod should also list `yusufcore` as a dependency in its loader metadata.

## Registration

```java
public final class MyItems {
    private static final RegistrationProvider<Item> ITEMS =
            RegistrationProvider.get(Registries.ITEM, MyMod.MOD_ID);

    public static final RegistryObject<Item> WAND =
            ITEMS.register("wand", () -> new Item(new Item.Properties()));

    public static void init() {
    }
}
```

Call `MyItems.init()` from `MyMod.init()`. Every provider must exist before
`NeoForgeRegistration.register` or `ForgeRegistration.register` is called, and each of those is called
once per mod id. Both throw if this is not so. Fabric registers immediately, so there is no attach call.

## Packets

A packet is an ordinary `CustomPacketPayload`. Declare it once, from your common init, as going one way.

```java
public record Blast(int power) implements CustomPacketPayload {
    public static final Type<Blast> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(MyMod.MOD_ID, "blast"));
    public static final StreamCodec<RegistryFriendlyByteBuf, Blast> CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, Blast::power, Blast::new);

    @Override
    public Type<Blast> type() {
        return TYPE;
    }
}

// in MyMod.init()
Packets.toServer(Blast.TYPE, Blast.CODEC, (blast, player) -> blast(player, blast.power()));
Packets.toClient(Flash.TYPE, Flash.CODEC);

// in your client init only, so a dedicated server never loads client classes
ClientPackets.handle(Flash.TYPE, flash -> showFlash(flash));
```

Handlers run on the main thread. A client can send anything, so check what a serverbound packet asks for.

- `Packets.sendToServer(payload)`, from client code.
- `Packets.sendToPlayer(player, payload)` on the server.
- `Packets.sendToTracking(player, payload)` to the player and everyone who can see them.

A client without your mod can still join. `sendToPlayer` and `sendToServer` return `false` and send nothing
when the other side does not have the packet. Registering the same id twice, or registering after the game
has loaded, throws `IllegalStateException`.

When a packet's format changes, give it a new id. Players with the older version of your mod then lack the
packet, instead of reading it wrongly.

## Player data

Declare each value once, from your common init. The core saves it in the player's own file, carries it over
on respawn and sends it to clients if you ask.

```java
public static final PlayerDataType<Integer> COINS = PlayerDataType
        .builder(ResourceLocation.fromNamespaceAndPath(MOD_ID, "coins"), Codec.INT, () -> 0)
        .keepOnDeath()
        .syncToEveryone(ByteBufCodecs.VAR_INT)
        .register();

// on the server
MyData.COINS.update(player, coins -> coins + 1);
// on either side
int coins = MyData.COINS.get(player);
```

- Without `keepOnDeath()` a value goes back to its default when the player dies. It is always kept through a
  change of dimension, including the way back from the End.
- Without `syncToOwner` or `syncToEveryone` the value stays on the server.
- `syncToOwner` sends it to the player it belongs to. `syncToEveryone` also sends it to everyone who can see
  them. Only changes are sent, at the end of the tick.
- `set` and `update` work on the server only and throw on a client. On a client `get` returns the last value
  sent, or the default.
- Use immutable values with `equals`, such as records. A value changed in place is not noticed.
- For a timer, store the game time it ends at. Do not change a value that is synced to everyone every tick.
- One bad entry makes a list codec reject the whole list. Save plain ids, such as `ResourceLocation`s, and
  look them up when you use them, so that removing an item or spell loses only that entry.
- A synced value over about 1 MB is logged and not sent. Clients keep what they had.

Nothing saved is thrown away. Data of a mod that was removed is written back unchanged. If your codec cannot
fully read a saved value, the player gets the default, the error is logged, and the saved form is kept under
`yusufcore.unreadable` in the player's file (up to 8 for each id, the oldest and the newest).

### Converting an old save

If your mod saved data in the player's tag itself before using the core, read the old key with your own mixin
at the end of `Player.readAdditionalSaveData` and set the value there. The core has loaded by then, so what you
set stays. The old key is gone after the next save.

```java
@Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
private void mymod$convert(CompoundTag tag, CallbackInfo ci) {
    if (tag.contains("mymod_coins")) {
        MyData.COINS.set((Player) (Object) this, tag.getInt("mymod_coins"));
    }
}
```

## JSON data

```java
public record Hero(String name, int power) {
    static final Codec<Hero> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(Hero::name),
            Codec.INT.fieldOf("power").forGetter(Hero::power)
    ).apply(instance, Hero::new));
}

public static final JsonDataLoader<Hero> HEROES =
        new JsonDataLoader<>("mymod/heroes", Hero.CODEC, LOGGER);

// in MyMod.init()
DataLoaders.register(ResourceLocation.fromNamespaceAndPath(MOD_ID, "heroes"), HEROES);
```

This reads `data/<namespace>/mymod/heroes/*.json`, so data packs can add heroes. Read them with
`HEROES.all()` or `HEROES.get(id)`. A bad file is logged by your logger, listed in `HEROES.skipped()`
and left out. `/reload` reads everything again.

The folder is shared by all namespaces. Two mods that both use `heroes` would read each other's files,
so put your mod id in the folder name.

## Cooldowns

```java
public static final Cooldowns COOLDOWNS = new Cooldowns();

// on the server
ResourceLocation blast = ResourceLocation.fromNamespaceAndPath(MOD_ID, "blast");
long now = level.getGameTime();
if (COOLDOWNS.isReady(player.getUUID(), blast, now)) {
    COOLDOWNS.start(player.getUUID(), blast, now, 100);
}
```

`remaining` gives the ticks left and `clear` ends cooldowns early. The core forgets a player's cooldowns
when they leave and all of them when the server stops. They are not saved. If game time is earlier than
when a cooldown started, it counts as ready.

## Light

Moving, coloured light that stops at walls, drawn on each client. One engine serves every mod, and the nearest
16 lights are drawn. Use it from your client init only. [docs/light.md](docs/light.md) has how it works and
where it falls short.

A `LightStyle` says what a light looks like. Start from a colour and change what you need:

```java
// radius 10 blocks (1 to 14), strength 13 (a light level, 1 to 15), fading in over 200 ms and out over 400 ms
static final LightStyle FIRE = LightStyle.of(0xFF8A2A).radius(10).strength(13).fade(200, 400).flickering();
```

Without those calls a light has radius 14, strength 14, the same fades and no flicker.

On every entity of a type, or every entity that matches something:

```java
ClientLights.forEntities(id("fireball"), MyEntities.FIREBALL, FIRE);
ClientLights.forEntities(id("burning"), entity -> entity instanceof Zombie && entity.isOnFire(), FIRE);
```

From your own state, once a frame. Putting the same light again is cheap and does not restart it:

```java
ClientLights.eachFrame(id("torch_bearers"), frame -> {
    for (Player player : frame.level().players()) {
        if (MyData.LIT.get(player)) {
            frame.put(player.getUUID(), FIRE, ClientLights.entityGlow(player));
        } else {
            frame.remove(player.getUUID());
        }
    }
});
```

Once, when something happens, such as in a packet handler. `id("flash")` is your mod's, and the second argument
is any key of yours.

```java
// on an entity until it is gone
ClientLights.put(id("flash"), entity.getId(), FIRE, ClientLights.entityGlow(entity));

// at a moving spot for half a second. The second point is in open air, so walls block the light correctly
ClientLights.put(id("flash"), entity.getId(), FIRE, new TimedGlow(() -> {
    Vec3 eyes = entity.getEyePosition(ClientLights.partialTick(entity));
    return new LightSpot(eyes.add(entity.getLookAngle()), eyes);
}, Util.getMillis() + 500));

// flying along a line at 40 blocks a second
ClientLights.put(id("bolt"), entity.getId(), FIRE,
        new TravellingGlow(() -> from, from, to, Util.getMillis(), 40));

// fade it out early
ClientLights.remove(id("bolt"), entity.getId());
```

A `LightGlow` of your own can do anything else: it says once a frame whether it shines and where it is.

- A light with the same owner, key and style keeps going with the new glow. With a different style it is
  replaced. Keys must not change while in use.
- `put`, `remove` and `contains` work on the render thread only. `forEntities`, `eachFrame` and `importMode` are
  safe from a mod constructor. Each source or rule id can be registered once.
- Code of yours that throws is logged once and dropped. The game and other mods' lights carry on.
- Lights are dropped when the level changes or you leave. Sources and rules stay. F3+A and resource reloads do
  not end them.
- The player chooses Smooth, Fast or Off, for all mods at once. `ClientLights.mode()`, `setMode` and `cycleMode`
  read and change it. The core has no settings screen, so offer it in yours. `importMode` brings over your mod's
  older setting, and only if none was saved yet.
- While Off, lights are kept but not drawn, and sources are not called.
- The colour is turned off with Sodium, Embeddium, Rubidium, Iris, Oculus, Canvas or VulkanMod, and the plain
  light stays.
- Classes and methods marked `@ApiStatus.Internal` are the core's own and can change at any time.

`ClientSettings` in `yusufcore.client` reads and writes single keys of a `.properties` file, if you need
somewhere to keep a setting of your own.

## Platform helper

`Services.PLATFORM` has `platformName()`, `isModLoaded(id)`, `isDevelopmentEnvironment()` and
`creativeTabBuilder()`.

## Building

You need JDK 21. `./gradlew build` makes the jars in each loader's `build/libs`. The GameTests run with
`./gradlew :fabric:runGameTestServer`, `:neoforge:runGameTestServer` and `:forge:runGameTestServer`.

`./gradlew publishToMavenLocal` puts the four artifacts in your local Maven repository, without signing.

`tools/two-mods/check.sh` publishes core 1.0.0 and 1.0.1 into `build/`, builds two small mods that carry one
each, and starts a dedicated server with both on every loader. It accepts the Minecraft EULA for those
throwaway servers and keeps them in `~/Library/Caches/yusufcore-two-mods`.

## Licence

Apache-2.0. See [LICENSE](LICENSE).
