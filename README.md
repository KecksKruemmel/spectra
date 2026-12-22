<picture>
  <source media="(prefers-reduced-motion: reduce)" srcset="docs/brand/banner-still.webp">
  <img src="docs/brand/banner.webp" width="100%" alt="Spectra">
</picture>

<h1 align="center">Spectra</h1>

<p align="center">
  <b>Light optics for Minecraft.</b><br>
  Split sunlight with prisms, steer it with mirrors, filter it with lenses and put it to work.
</p>

<p align="center">
  <img alt="Fabric" src="https://img.shields.io/badge/Loader-Fabric-c04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="Minecraft 1.21.11 to 26.3" src="https://img.shields.io/badge/Minecraft-1.21.11%20%E2%80%93%2026.3-c04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-c04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-c04bff?style=flat-square&labelColor=0c0b10&logoColor=white">
</p>

<p align="center">
  <img src="docs/showcase.png" alt="Optical blocks lit by the Spectra shader" width="720">
</p>

<p align="center">
  <a href="MODRINTH.md"><img src="docs/brand/guide.webp" height="46" alt="Gameplay guide"></a>
  <a href="CHANGELOG.md"><img src="docs/brand/changelog.webp" height="46" alt="Changelog"></a>
  <a href="https://github.com/KecksKruemmel/spectra/issues"><img src="docs/brand/issues.webp" height="46" alt="Issues"></a>
  <a href="https://discord.gg/bPB3p9ranD"><img src="docs/brand/discord.webp" height="46" alt="Discord"></a>
</p>

## What it does

A solar collector turns sunlight into a beam. A prism splits it into infrared, visible light and ultraviolet. Mirrors, lenses, filters and fibre cables carry it where you want it, and sensors, timers, lamps and a laser cannon put it to use. Everything is set up in the world with a calibration wrench, there are no inventory screens.

Where a beam hits a wall, a shader lets the light bounce on and pick up the colour of what it touches.

<table>
  <tr>
    <td width="50%" valign="top">
      <b>27 blocks</b><br>
      <sub>Collector, emitter, prism, mirrors, splitter, lenses, filter glass, fibre cable, amplifier, gate, retroreflector, laser cannon, sensor, timer and lamps.</sub>
    </td>
    <td width="50%" valign="top">
      <b>Three wavelengths</b><br>
      <sub>Infrared heats furnaces and melts ice, visible light grows crops, ultraviolet charges crystals and amethyst.</sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <b>Redstone in and out</b><br>
      <sub>Powered emitters, gates and amplifiers, sensors and a beam timer as outputs.</sub>
    </td>
    <td valign="top">
      <b>Own bounce-light shader</b><br>
      <sub>Works without a shader pack and steps aside when an Iris pack is running.</sub>
    </td>
  </tr>
</table>

<p align="center">
  <img src="docs/settings.png" alt="Settings screen with presets" width="520"><br>
  <sub>Settings screen: presets, shader pack tab, tooltips on every option. English and German.</sub>
</p>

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
```

On Windows use `gradlew.bat`. Jars end up in `build/libs/`.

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

`src/gametest` holds a Fabric client game test. It starts a real client, builds a small scene with commands, checks the redstone driven blocks (emitter, light gate, lamp) and takes screenshots of the beams, the shader (read from the main framebuffer, because the normal screenshot is taken before post effects run), the overlay, every block and the settings screen.

```
./gradlew -Pmc=26.3 runClientGameTest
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
  BeamRenderer.java            beams, reflection particles, fallback overlay
  ClientBeamCache.java         beam geometry received from the server
  config/                      ClientConfig (spectra-client.json)
  gui/                         ClientConfigScreen
  light/                       BounceLighting, BounceSettings (CPU overlay)
  shader/                      BeamShader (drives the post effect)
  mixin/                       GameRendererMixin (26.3 only)
src/gametest                   client game test
assets/spectra/post_effect     post chain of the beam shader
assets/spectra/shaders         its GLSL
versions/                      per Minecraft version build settings
access/                        access wideners (named and official namespace)
gradle/preprocess.gradle       the //#if filter
```

## Architecture

**Emitters.** Anything that implements `LightSource` (solar collector, spectral emitter) owns a `LightSourceBlockEntity`. Fabric's `ServerBlockEntityEvents` register and unregister it with the `LightNetworkManager` of its dimension.

**Tracing.** `BeamTracer` walks the block grid from an emitter in one of eight horizontal directions. Blocks that implement `OpticalBlock` receive the beam and emit new rays or absorb it. The result is a `BeamTrace`: segments, the crossed cells, hit positions with their spectrum and chunks that were not loaded.

**Receivers.** Blocks that implement `BeamReceiver` (sensor, photon lamp, grow lamp) are handed the combined spectrum that reaches them after every retrace and return their new block state.

**Invalidation.** `ServerLevelMixin` injects into `ServerLevel#updatePOIOnBlockStateChange`, which vanilla calls for every successful block state change. The manager looks the position up in its cell index and only marks a beam dirty when the medium class of the cell changes or when an optical block reports a relevant state change through `OpticalBlock#affectsBeam`. Dirty beams are traced again once at the end of the level tick. Redstone driven emitters mark themselves dirty from `neighborChanged`.

**Effects.** `BeamEffects` runs on cached traces every `effects.interval` ticks and only touches loaded chunks.

**Sync.** `BeamUpdatePayload` sends changed and removed beams to all players in the dimension. Players get a full snapshot on join, respawn and dimension change.

**Rendering.** `BeamRenderer` submits all segments through the vanilla `lightning` render type (`LevelRenderEvents` on 26.x, `WorldRenderEvents` on 1.21.11).

**Beam shader.** `BeamShader` drives a vanilla post chain (`assets/spectra/post_effect/beam_light.json`, shaders in `assets/spectra/shaders/post`). The chain computes irradiance per pixel in `beam_light`, accumulates it over frames in `beam_temporal` (history target is persistent, reprojection uses the previous view projection and camera offset that `BeamShader` passes in), smooths it along depth edges with two `beam_blur` passes, `beam_composite` multiplies it with the scene colour and adds the beam haze, and vanilla's `blit` copies the result back. Vanilla only fills uniform blocks once when a chain loads, so every frame `BeamShader` packs the camera matrices, the nearest 16 beam end spots and 24 beam segments into a new std140 buffer and swaps it into `PostPass.customUniforms` (access widener). Positions come from the depth buffer and the inverse projection, surface normals from `dFdx`/`dFdy` of the reconstructed position. Light from each spot is Lambert with distance falloff and a shadow ray marched through the depth buffer. Bounce light comes from cosine weighted rays marched through the depth buffer that sample the scene colour at the hit and light that point the same way. 26.3 uses a reversed, zero to one depth buffer and the older versions the classic layout (`Misc.x` in the uniform block). How the effect is requested changed too: up to 26.2 `GameRenderer.postEffectId` is set directly (access widener), 26.3 rebuilds a list every frame, so `GameRendererMixin` adds the effect to it after `update`. The shared block of GLSL (`include/beam_common.glsl`) is pasted into the shaders at build time.

**Overlay fallback.** `BounceLighting` is the older CPU version of the same idea. It runs on the client thread with a 2 ms budget per tick and only for beams that changed: beam end spots light the exposed block faces they can see (one DDA shadow ray per face, 8x8 cells per face), the brightest faces relay the light for the next bounce, and the cells are drawn as translucent quads. It is used while the shader is off or failed to load.

## Configuration

`config/spectra.json` holds the server settings, `config/spectra-client.json` the client settings. Both are written with all keys on first start. Server settings can be changed in game with `/spectra list|get|set|reload|reset`, client settings with `/spectraclient`, which opens a settings screen.

## Data tags

| Tag | Purpose |
|---|---|
| `spectra:beam_transparent` | Blocks with a collision box that beams pass through (glass, panes) |
| `spectra:beam_opaque` | Blocks without a collision box that stop beams |
| `spectra:light_growable` | Blocks that receive growth ticks from visible light |

## License

MIT, see [LICENSE](LICENSE).
