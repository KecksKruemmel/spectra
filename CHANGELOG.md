# Changelog

## 1.1.0

Minecraft 1.21.11, 26.1.x, 26.2 and 26.3.

### Added

* Beam light shader. A GPU post effect lights the surfaces around every beam end, with screen space shadows, colour bleeding from bounced light and a soft shaft of light around each beam. Five quality levels, gain, shadows and haze can be changed or switched off.
* A CPU overlay with the same idea takes over when the shader is turned off or cannot load.
* Spectral Emitter: a redstone powered light source. The signal strength sets the intensity, the wrench switches between white, infrared, visible and ultraviolet.
* Beam Splitter: sends half of a beam straight on and half around the corner.
* Dichroic Mirror: reflects one wavelength and lets the others through.
* Beam Amplifier: boosts a beam while it has redstone power.
* Light Gate: stops a beam while it has redstone power.
* Photon Lamp: glows with the visible light it receives.
* Grow Lamp: speeds up plants within a few blocks while a beam reaches it.
* Optical Glass and Block of Brass.
* Light Meter: shows the infrared, visible and ultraviolet intensity of the beam that crosses or ends in the clicked block.
* Brass Nugget, Prism Shard and Lens Blank as crafting items.
* Server settings in `config/spectra.json` and the `/spectra` command.
* Client settings in `config/spectra-client.json` and a settings screen (`/spectraclient`).
* German translation for everything above.

### Changed

* The wrench handles the new blocks as well. Sneak and use switches the secondary setting (mode of the emitter, filter of the dichroic mirror).
* Beam length, falloff, segment limit, prism and mirror losses, sunlight penalties and every world effect can be changed or switched off.
* Build system: one source tree for all supported versions, see the README.

## 1.0.0

* Solar Collector, Quartz Prism, Brass Mirror, Spectral Lens, Optical Sensor and Calibration Wrench.
* Infrared, visible and ultraviolet effects on furnaces, ice, crops and amethyst.
