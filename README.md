# Spectra

Fabric mod that adds a light optics system to Minecraft: solar collectors, quartz prisms, mirrors, lenses and sensors, plus a client side light bounce effect that makes the beams light up the world around them. Gameplay documentation is in [MODRINTH.md](MODRINTH.md), release notes are in [CHANGELOG.md](CHANGELOG.md).

## Supported versions

| Minecraft | Jar | Tested |
|---|---|---|
| 1.21.11 | `spectra-<version>+1.21.11.jar` | yes |
| 26.1, 26.1.1, 26.1.2 | `spectra-<version>+26.1.2.jar` | built and tested on 26.1.2 |
| 26.2 | `spectra-<version>+26.2.jar` | yes |
| 26.3 | `spectra-<version>+26.3.jar` | yes |

Every jar needs Fabric Loader 0.18.1 or newer and Fabric API. The mod is required on both sides.

## Building

You need JDK 25. Loom 1.19 runs on it for every target; the 1.21.11 jar is still compiled for Java 21.

```
./gradlew build                      # jar for the version in gradle.properties
./gradlew -Pmc=26.3 build            # jar for one specific version
tools/build-all.sh                   # all versions, collected in dist/
```

On Windows use `gradlew.bat` and `tools\build-all.bat`. Jars end up in `build/libs/`.

Run a development client or server:

```
./gradlew -Pmc=26.3 runClient
./gradlew -Pmc=26.3 runServer
```

## How the versions are handled

All versions share one source tree. The properties for each target live in `versions/<minecraft version>.properties` (Fabric API version, Java level, whether the version is obfuscated). The 1.21.x line uses remapped Mojang mappings and the old Fabric API names, the 26.x line is unobfuscated and changed a lot of the API Spectra touches: Fabric's events say `Level` instead of `World` (`ServerTickEvents.END_WORLD_TICK` became `END_LEVEL_TICK`), the render events moved, `Block` lost its codec, `Player#displayClientMessage` became `sendOverlayMessage`, `ChunkPos` packs its coordinates with `pack` instead of `asLong`, and so on.

Code that differs between the two lines is wrapped in line comments and filtered before compilation by `gradle/preprocess.gradle`:

```java
//#if modern
LevelRenderEvents.COLLECT_SUBMITS.register(...);
//#else
WorldRenderEvents.BEFORE_TRANSLUCENT.register(...);
//#endif
```

Conditions are `legacy`, `modern`, `mc>=26.2` and `mc<26.2`. The filtered sources are written to `build/preprocessed/<version>` and that is what javac sees. Most renamed calls are collected in `compat/Platform.java` so the rest of the code does not need the markers. The access widener comes in two flavours because the namespace differs (`access/`).

To add a version: create `versions/<version>.properties`, run `./gradlew -Pmc=<version> compileClientJava`, fix what breaks with `//#if mc>=...` blocks, then run the game test.

## Testing

`src/gametest` holds a Fabric client game test. It starts a real client, builds a small scene with commands, checks the redstone driven blocks (emitter, light gate, lamp) and takes screenshots of the beams, the bounce lighting, every block and the settings screen.

```
tools/run-gametest.sh 26.3
```

Screenshots land in `build/run/clientGameTest/screenshots`. This needs a GPU and a display, so CI only builds.

## Project layout

```
src/main/java/de/keckskruemmel/spectra
  Spectra.java                 entrypoint, event wiring
  block/                       optical blocks, Calibratable, SensorMode, EmitterMode
  block/entity/                LightSourceBlockEntity (emitter registration)
  command/                     /spectra server commands
  compat/                      Platform: calls that changed between 1.21 and 26.x
  config/                      ConfigEntry, ConfigFile, SpectraConfig (spectra.json)
  item/                        calibration wrench, light meter
  light/                       Octant, Spectrum, BeamTracer, LightNetworkManager, BeamEffects
  mixin/                       ServerLevelMixin (block change hook)
  network/                     BeamUpdatePayload
  registry/                    blocks, items, block entities, tags
src/client/java/de/keckskruemmel/spectra/client
  SpectraClient.java           client entrypoint, /spectraclient
  BeamRenderer.java            beams, reflection particles, bounce light overlay
  ClientBeamCache.java         beam geometry received from the server
  config/                      ClientConfig (spectra-client.json)
  gui/                         ClientConfigScreen
  light/                       BounceLighting, BounceSettings
src/gametest                   client game test
versions/                      per Minecraft version build settings
access/                        access wideners (named and official namespace)
gradle/preprocess.gradle       the //#if filter
tools/                         build scripts, texture and asset generators
```

## Architecture

**Emitters.** Anything that implements `LightSource` (solar collector, spectral emitter) owns a `LightSourceBlockEntity`. Fabric's `ServerBlockEntityEvents` register and unregister it with the `LightNetworkManager` of its dimension.

**Tracing.** `BeamTracer` walks the block grid from an emitter in one of eight horizontal directions. Blocks that implement `OpticalBlock` receive the beam and emit new rays or absorb it. The result is a `BeamTrace`: segments, the crossed cells, hit positions with their spectrum and chunks that were not loaded.

**Receivers.** Blocks that implement `BeamReceiver` (sensor, photon lamp, grow lamp) are handed the combined spectrum that reaches them after every retrace and return their new block state.

**Invalidation.** `ServerLevelMixin` injects into `ServerLevel#updatePOIOnBlockStateChange`, which vanilla calls for every successful block state change. The manager looks the position up in its cell index and only marks a beam dirty when the medium class of the cell changes or when an optical block reports a relevant state change through `OpticalBlock#affectsBeam`. Dirty beams are traced again once at the end of the level tick. Redstone driven emitters mark themselves dirty from `neighborChanged`.

**Effects.** `BeamEffects` runs on cached traces every `effects.interval` ticks and only touches loaded chunks.

**Sync.** `BeamUpdatePayload` sends changed and removed beams to all players in the dimension. Players get a full snapshot on join, respawn and dimension change.

**Rendering.** `BeamRenderer` submits all segments through the vanilla `lightning` render type (`LevelRenderEvents` on 26.x, `WorldRenderEvents` on 1.21.11).

**Bounce lighting.** `BounceLighting` runs on the client, on the main thread with a 2 ms budget per tick, and only for beams that changed. Every beam that stops on a surface becomes a small light source facing away from that wall. All exposed block faces within the gather radius that the spot can see (one DDA shadow ray per face) get light by cosine and distance falloff, tinted by the map colour of the face. The brightest faces become relays for the next bounce. Beams also leak a little light onto walls beside them. The result is stored in 8x8 cells per block face and drawn as translucent quads slightly above the surface. It is an overlay, not a replacement for the vanilla light engine, so it does not change what mobs spawn or what shaders do.

## Configuration

`config/spectra.json` holds the server settings, `config/spectra-client.json` the client settings. Both are written with all keys on first start. Server settings can be changed in game with `/spectra list|get|set|reload|reset`, client settings with `/spectraclient`, which opens a settings screen.

## Data tags

| Tag | Purpose |
|---|---|
| `spectra:beam_transparent` | Blocks with a collision box that beams pass through (glass, panes) |
| `spectra:beam_opaque` | Blocks without a collision box that stop beams |
| `spectra:light_growable` | Blocks that receive growth ticks from visible light |

## Textures and assets

```
python tools/generate_textures.py
python tools/generate_assets.py
```

`generate_textures.py` writes the textures added in 1.1.0 from the original brass and mirror art (needs Pillow). `generate_assets.py` writes models, block states, loot tables, recipes, tag entries and language entries for the same blocks. Both can be run repeatedly.

## License

MIT, see [LICENSE](LICENSE).
