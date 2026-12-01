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

Lets the beam through while it has no redstone power and swallows it while it does.

## Using the beam

### Optical Sensor

Absorbs incoming beams and outputs a redstone signal equal to the received intensity. The sensor mode selects which part of the spectrum is measured: all wavelengths (strongest component), infrared, visible or ultraviolet.

### Photon Lamp

Gives off light equal to the visible intensity that reaches it.

### Grow Lamp

Lights up while visible or ultraviolet light reaches it and gives random growth ticks to plants within a few blocks.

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

## Light bounce

Beams that end on a surface light up their surroundings. The mod traces where that light goes: every exposed block face the spot can see gets light that falls off with distance and angle, takes the colour of the block it lands on, and the brightest faces pass part of it on in the next bounce. A red wall tints the floor next to it red, a stone floor stays grey.

This is a client side visual effect. It does not change light levels, spawning or anything else in the world, and it does not need a shader pack. It works next to Sodium and Iris.

The settings screen (`/spectraclient`) has quality presets from Off to Ultra and a Custom mode with the number of bounces, the gather radius and beam spill. The work is done in small slices on the client thread and only when a beam changes, so a beam that does not move costs nothing.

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
* Sodium and Iris: Spectra does not modify chunk rendering and registers no shaders. Beams and the bounce overlay are submitted through Fabric's rendering events and a vanilla render type.
* Modpacks can adjust beam behaviour with block tags: `spectra:beam_transparent`, `spectra:beam_opaque` and `spectra:light_growable`.

## License

MIT. Source code on [GitHub](https://github.com/KecksKruemmel/Spectra).
