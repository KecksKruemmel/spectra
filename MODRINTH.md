# Spectra

Spectra adds geometric light optics to Minecraft. A solar collector turns sunlight or a beacon into a raw light beam. Prisms split it into infrared, visible light and ultraviolet, mirrors redirect it, lenses filter it, amplifiers and gates shape it, and sensors and lamps put it to use. Every block is set up directly in the world with a calibration wrench. There are no inventory screens.

Where a beam hits a wall, the light spreads over the surroundings, takes on the colour of the blocks it lands on and bounces on from there.

## Light model

A beam carries three components: infrared, visible and ultraviolet, each with an intensity from 0 to 15. Beams travel horizontally through the block grid in eight directions (the four cardinal directions and the four diagonals) at the height of the block center.

* Air, glass, glass panes, water and blocks without a collision box let the beam pass.
* Solid blocks, ice, snow, tinted glass and cobwebs stop it. The stopped beam acts on the block it hits.
* Every 16 blocks of travel the beam loses one intensity level.
* A collector traces at most 64 beam segments. Closed loops between mirrors are detected and cut.

All of these numbers can be changed in the config.

## Light sources

### Solar Collector

Emits a white beam from its lens in the direction it faces. Intensity follows the sky light at its position: full at noon under open sky, reduced in rain and thunderstorms, zero at night and underground. Placed directly on top of an active beacon pyramid it emits at full intensity regardless of time and weather.

### Spectral Emitter

A source that works anywhere, powered by redstone. The strength of the signal sets the intensity of the beam. The wrench rotates it, sneak and use switches the output between white, infrared, visible and ultraviolet.

## Shaping the beam

### Quartz Prism

Splits every incoming beam by wavelength. Visible light passes straight through, infrared is deflected 45 degrees clockwise and ultraviolet 45 degrees counterclockwise. Each output loses one intensity level. A beam that only contains one wavelength is deflected without splitting.

### Brass Mirror

Reflects beams. The mirror has eight orientations in 45 degree steps. Beams that run parallel to the mirror surface pass by it.

### Beam Splitter

A half silvered mirror. One half of the beam goes straight on, the other half is reflected, both one level weaker. Same eight orientations as the brass mirror.

### Dichroic Mirror

Reflects one wavelength and lets the rest of the beam through unchanged. Use the wrench to rotate it, sneak and use to pick the wavelength it reflects.

### Spectral Lens

Passes a single wavelength (infrared, visible or ultraviolet) and blocks the rest. The lens collimates the beam again: the distance counter for intensity falloff starts from zero behind the lens.

### Beam Amplifier

Adds intensity to every wavelength in the beam while it has redstone power. Without power it works as a lossy window. The beam is collimated like behind a lens.

### Light Gate

Lets the beam through while it has no redstone power and swallows it while it does. Like the amplifier it only works along the direction it faces (the way you looked when placing it); beams from other sides are absorbed.

### Colour Filter Glass

Lets one wavelength through and swallows the others. The wrench switches between infrared, visible and ultraviolet. The beam keeps going straight.

### Fibre Cable

Takes a beam from any side except its exit and sends it on along the direction it faces, without any loss over distance. Chain cables to carry light around corners.

### Beam Timer

Outputs redstone once a beam has hit its front for a set time (0.5 to 2 seconds, set with the wrench) and drops the moment the beam is gone.

### Laser Cannon

Fires a hard collimated beam while it has redstone power, adding `beam.cannonGain` (default 8) intensity. Fed with a full beam it reaches the stages that cut stone.

### Retroreflector

Sends a beam straight back the way it came, from any angle.

### Strong beams

Beam intensity can climb above 15. Every powered amplifier adds 3, up to 24, so the stages are climbed one amplifier at a time.

| Intensity | Stage | What it does |
|---|---|---|
| up to 15 | 0 | Nothing. This is every beam without an amplifier. |
| 16 and 17 | 1 | Warm, still harmless. |
| 18 and 19 | 2 | Cuts soft blocks (wool, leaves, dirt, hardness up to 0.8) and hurts living things a little. |
| 20 and 21 | 3 | Cuts wood, sand and stone slowly. Sets what it hits on fire if the beam contains infrared. |
| 22 and 23 | 4 | Cuts stone and ores, hurts properly. |
| 24 | 5 | Cuts almost everything up to hardness 10. |

Infrared (red) cuts and burns fastest, ultraviolet does the most damage to living things, visible light sits in between. Obsidian, bedrock, optical blocks and everything in `#spectra:laser_proof` are never cut. Redstone outputs and lamps stay capped at 15. `effects.laserBreaksBlocks`, `effects.laserHurtsEntities`, `effects.laserDamageScale`, `effects.laserThreshold` and `effects.laserMaxHardness` change all of this.

## Using the beam

### Optical Sensor

Place it with its eye facing the beam. It only takes light that hits its front. Absorbs incoming beams and outputs a redstone signal equal to the received intensity. The sensor mode selects which part of the spectrum is measured: all wavelengths (strongest component), infrared, visible or ultraviolet.

### Photon Lamp

Place it facing the beam. It gives off light equal to the strongest part of the beam that reaches its front and takes the colour of that light: infrared glows red, visible light warm white, ultraviolet violet, mixtures in between. With the shader on, a lit lamp lights its surroundings in that colour.

### Grow Lamp

Lights up while visible or ultraviolet light reaches it and gives random growth ticks to plants within a few blocks.

### Brass Lamp

A plain decorative light, no beam needed.

### Light Meter

Use it on a block to read the beam that crosses or ends in it. It shows the infrared, visible and ultraviolet intensity above the hotbar.

### Calibration Wrench

Right click changes the main setting of the clicked block, sneak and right click changes the secondary one. The current value is shown above the hotbar.

| Block | Use | Sneak and use |
|---|---|---|
| Solar Collector | Output direction | Output direction, backwards |
| Spectral Emitter | Output direction | Wavelength |
| Brass Mirror, Beam Splitter | Angle in 45 degree steps | Angle, backwards |
| Dichroic Mirror | Angle | Reflected wavelength |
| Spectral Lens | Filtered wavelength | Backwards |
| Optical Sensor | Measured wavelength | Backwards |

## Wavelength effects

| Wavelength | Effect |
|---|---|
| Infrared | Keeps furnaces, smokers and blast furnaces burning without fuel. Melts ice step by step (blue ice to packed ice to ice to water) and removes snow. Turns powder snow in cauldrons into water and slowly evaporates water cauldrons. |
| Visible | Applies extra growth ticks to crops, saplings, sugar cane, cactus, bamboo, cocoa, berry bushes, kelp and cave vines along the beam path and one block below it. |
| Ultraviolet | Charges Resonance Crystals that lie in the beam. A beam that ends on a block of amethyst slowly converts it into budding amethyst. |

The heating rate of a furnace scales with the infrared intensity. At intensity 10 and above a furnace stays lit permanently. Each of these effects can be switched off in the server config.

## Progression

1. Brass ingots are crafted from three copper ingots and one gold ingot. Nuggets and blocks work as usual.
2. Solar Collector, Quartz Prism, Brass Mirror, Calibration Wrench and Photon Lamp need brass and vanilla materials.
3. Prism Shards come from quartz and amethyst shards, Lens Blanks from glass around a brass nugget.
4. Resonance Crystals are crafted from amethyst shards, quartz and redstone. Drop them into an ultraviolet beam to charge them.
5. Spectral Lens, Optical Sensor, Spectral Emitter and Beam Amplifier require Charged Resonance Crystals.

## Light bounce and shader

Beams that end on a surface light up their surroundings, and the light bounces on from there. Spectra does this with its own GPU effect, no shader pack needed.

After the world is drawn, a post processing shader rebuilds the position and orientation of every visible surface from the depth buffer. Every spot where a beam ends acts as a light that faces away from its wall. The shader lights the surfaces around it with distance and angle falloff and checks for shadows with rays marched through the depth buffer. From every surface, more rays leave in random directions and gather the light that other visible surfaces received, so a red wall tints the floor next to it red while a stone floor stays grey. The light buffer is accumulated over several frames (every pixel is reprojected into the previous frame, the history is clamped to the neighbourhood so nothing smears) and then blurred along edges, which is what keeps a handful of rays per pixel from looking grainy. Each beam gets a soft shaft of light around it, and a gentle shoulder keeps strong light from clipping.

Everything the effect knows comes from the screen, so light that bounces off something outside the picture is missing, and shadows from things that are not on screen are ignored. It is a visual effect only: it does not change light levels, mob spawning or anything else in the world.

The settings screen (`/spectraclient`) has quality levels from Low to Ultra (number of bounce rays and ray steps, range), a gain setting, switches for shadows and beam haze, and a debug view. If the shader cannot be loaded, or you turn it off, Spectra falls back to a cheaper overlay that is calculated on the CPU in small slices and only when a beam changes.

With an Iris shader pack running, Spectra's own shader steps aside and the pack takes over the look. Beams and lamps still draw. The settings screen has a Shader packs tab that shows what is active and lists packs that go well with the mod.

## Configuration

* `config/spectra.json`: beam length, falloff, losses, sunlight penalties, effect switches and intervals. Change it in game with `/spectra list`, `/spectra get <key>`, `/spectra set <key> <value>` and `/spectra reload` (operator level).
* `config/spectra-client.json`: beam brightness, width, glow, haze, particles, bounce light quality and intensity. Edit it in game with `/spectraclient`.

## Performance

Beam paths are not recalculated every tick. The server keeps a directed light graph per dimension and an index from block positions to the beams that cross them. A beam is traced again only when:

* a block on one of its cells changes between passable, blocking and optical,
* a mirror, lens, sensor, gate or collector on its path is reconfigured,
* a chunk that cut the beam off is loaded,
* the intensity of its source changes (checked once per second, redstone emitters react immediately).

Growing crops, furnaces switching on and redstone signal changes on a sensor do not trigger a retrace. World effects (heating, growth, charging) run every 10 ticks on the cached paths and never load chunks.

Clients receive beam geometry only when it changes. All beams are drawn in one batch through the vanilla render buffer with the lightning render type: a bright core, an outer glow and a faint haze, plus small particles at reflection points.

## Compatibility

* Minecraft 1.21.11, 26.1 to 26.1.2, 26.2 and 26.3 with Fabric Loader 0.18.1 or newer and Fabric API. Pick the file that matches your Minecraft version.
* Required on client and server.
* Sodium: the shader was tested together with it on 26.3 and 1.21.11. Iris: Spectra's shader turns itself off only while a shader pack is actually running (`shader.runWithIris` forces it on anyway). Beams, blocks and everything else work as usual.
* Mod Menu: the settings screen opens from its list.
* Recipes accept convention tags, so copper, gold, quartz, glass and brass from other mods work. The same shader also adds ambient occlusion, bloom and a light colour grade; each has its own setting. Beams and the fallback overlay are submitted through Fabric's rendering events and a vanilla render type. The shader is a regular vanilla post effect.
* Modpacks can adjust beam behaviour with block tags: `spectra:beam_transparent`, `spectra:beam_opaque` and `spectra:light_growable`.

## License

MIT.
