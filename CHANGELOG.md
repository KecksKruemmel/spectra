# Changelog

## 1.1.0

Minecraft 1.21.11, 26.1.x, 26.2 and 26.3.

### Added

* Beam light shader. A GPU post effect lights the surfaces around every beam end, with screen space shadows, colour bleeding from bounced light and a soft shaft of light around each beam. Five quality levels, gain, shadows and haze can be changed or switched off.
* Global illumination for the whole game, not only for beams: rays leaving every surface pick up the colour of other visible surfaces, so sunlit grass tints the shade under a tree and lava lights a cave. Setting `shader.globalIllumination`.
* The light buffer of the shader is accumulated over frames, which removes most of the noise.
* Scene effects in the same shader: ambient occlusion, bloom and a light colour grade with a vignette. Each can be turned down or off.
* Lit photon lamps and grow lamps act as coloured light sources in the shader. A photon lamp takes its colour from the wavelengths that reach it (infrared red, visible warm white, ultraviolet violet, mixtures in between).
* Damage comes in six stages that follow the beam intensity: harmless up to 16 and 17, hurts and cuts soft blocks from 18, and gets stronger with every two levels up to 24. Infrared cuts and burns best, ultraviolet hurts living things most. See the stage table in the description.
* Amplified beams can destroy blocks. The beam intensity can now go above 15 (every powered amplifier adds 3, up to 24). From `effects.laserThreshold` (default 18) the block at the end of the beam cracks and breaks, faster the stronger the beam and the softer the block. Obstructions that are too hard (`effects.laserMaxHardness`), blocks in `#spectra:laser_proof` and optical blocks are not affected.
* A CPU overlay with the same idea takes over when the shader is turned off or cannot load.
* Spectral Emitter: a redstone powered light source. The signal strength sets the intensity, the wrench switches between white, infrared, visible and ultraviolet.
* Beam Splitter: sends half of a beam straight on and half around the corner.
* Dichroic Mirror: reflects one wavelength and lets the others through.
* Beam Amplifier: boosts a beam while it has redstone power.
* Light Gate: stops a beam while it has redstone power.
* Photon Lamp: glows with the visible light it receives.
* Grow Lamp: speeds up plants within a few blocks while a beam reaches it.
* Colour Filter Glass: passes one wavelength straight on, set with the wrench.
* Fibre Cable: carries a beam around corners without loss over distance.
* Beam Timer: redstone output after the beam has hit it for 0.5 to 2 seconds.
* Laser Cannon: fires a hard beam (`beam.cannonGain`) while powered.
* Optical Glass and Block of Brass.
* Light Meter: shows the infrared, visible and ultraviolet intensity of the beam that crosses or ends in the clicked block.
* Brass Nugget, Brass Plate, Brass Gear, Prism Shard, Lens Blank, Optical Fibre and Resonance Dust as crafting items. Gate, amplifier and emitter recipes use them.
* Cut Brass, Brass Pillar and blocks of both resonance crystals (they glow).
* Tools for playtesting: `tools/make_mrpack.py` builds a Modrinth modpack, `tools/deploy.sh` and `tools/playtest-watch.sh` keep an instance up to date, and a workflow publishes a rolling `playtest` pre-release.
* Server settings in `config/spectra.json` and the `/spectra` command.
* Client settings in `config/spectra-client.json` and a settings screen (`/spectraclient`).
* German translation for everything above.

* Advancements: a short tree from the first solar collector to the charged resonance block.
* Recipes take the shared convention tags (`#c:ingots/copper`, `#c:ingots/brass`, `#c:gems/quartz`, `#c:glass_blocks/colorless` and so on), so copper, gold, quartz, glass and brass from other mods work as ingredients. Spectra's brass ingot, nugget and block are in the brass tags.
* Mod Menu entry that opens the settings screen.

### Changed

* With Iris installed the beam shader stays off unless `shader.runWithIris` is on. Next to Iris the effect only half applied in testing. Sodium works with it (tested on 26.3 and 1.21.11).
* Optical Sensor, Photon Lamp, Grow Lamp, Light Gate and Beam Amplifier have a facing now. Sensor and lamps only take light that hits their front, the gate and the amplifier only let light through along their direction and swallow it from any other side. Existing 1.0.0 sensors keep working but face north after the update.
* Sensor redstone output and lamp light are still capped at 15 even when the beam is stronger.
* The wrench handles the new blocks as well. Sneak and use switches the secondary setting (mode of the emitter, filter of the dichroic mirror).
* Beam length, falloff, segment limit, prism and mirror losses, sunlight penalties and every world effect can be changed or switched off.
* Build system: one source tree for all supported versions, see the README.

## 1.0.0

* Solar Collector, Quartz Prism, Brass Mirror, Spectral Lens, Optical Sensor and Calibration Wrench.
* Infrared, visible and ultraviolet effects on furnaces, ice, crops and amethyst.
