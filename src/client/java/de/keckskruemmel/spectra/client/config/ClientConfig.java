package de.keckskruemmel.spectra.client.config;

import de.keckskruemmel.spectra.config.ConfigEntry;
import de.keckskruemmel.spectra.config.ConfigFile;

public final class ClientConfig {
	public static final ConfigFile FILE = new ConfigFile("spectra-client.json");

	public static final ConfigEntry.Bool BEAMS = FILE.add(new ConfigEntry.Bool("beam.visible", true));
	public static final ConfigEntry.Int BEAM_DISTANCE = FILE.add(new ConfigEntry.Int("beam.distance", 192, 32, 512));
	public static final ConfigEntry.Dec BEAM_BRIGHTNESS = FILE.add(new ConfigEntry.Dec("beam.brightness", 1.0, 0.2, 3.0));
	public static final ConfigEntry.Dec CORE_WIDTH = FILE.add(new ConfigEntry.Dec("beam.coreWidth", 0.03, 0.01, 0.12));
	public static final ConfigEntry.Bool GLOW = FILE.add(new ConfigEntry.Bool("beam.glow", true));
	public static final ConfigEntry.Dec HAZE = FILE.add(new ConfigEntry.Dec("beam.haze", 1.0, 0.0, 2.0));
	public static final ConfigEntry.Bool PULSE = FILE.add(new ConfigEntry.Bool("beam.pulse", true));

	public static final ConfigEntry.Bool PARTICLES = FILE.add(new ConfigEntry.Bool("particles.enabled", true));
	public static final ConfigEntry.Int PARTICLE_DISTANCE = FILE.add(new ConfigEntry.Int("particles.distance", 48, 8, 128));
	public static final ConfigEntry.Int PARTICLE_INTERVAL = FILE.add(new ConfigEntry.Int("particles.interval", 3, 1, 20));

	public static final ConfigEntry.Bool SHADER = FILE.add(new ConfigEntry.Bool("shader.enabled", true));
	public static final ConfigEntry.Int SHADER_QUALITY = FILE.add(new ConfigEntry.Int("shader.quality", 3, 1, 5));
	public static final ConfigEntry.Dec SHADER_GAIN = FILE.add(new ConfigEntry.Dec("shader.gain", 1.6, 0.0, 4.0));
	public static final ConfigEntry.Bool SHADER_WITH_IRIS = FILE.add(new ConfigEntry.Bool("shader.runWithIris", false));
	public static final ConfigEntry.Dec SHADER_GI = FILE.add(new ConfigEntry.Dec("shader.globalIllumination", 0.6, 0.0, 3.0));
	public static final ConfigEntry.Dec SHADER_AO = FILE.add(new ConfigEntry.Dec("shader.ambientOcclusion", 0.6, 0.0, 2.0));
	public static final ConfigEntry.Dec SHADER_BLOOM = FILE.add(new ConfigEntry.Dec("shader.bloom", 0.5, 0.0, 2.0));
	public static final ConfigEntry.Dec SHADER_GRADE = FILE.add(new ConfigEntry.Dec("shader.colorGrade", 0.4, 0.0, 1.0));
	public static final ConfigEntry.Bool SHADER_SHADOWS = FILE.add(new ConfigEntry.Bool("shader.shadows", true));
	public static final ConfigEntry.Bool SHADER_HAZE = FILE.add(new ConfigEntry.Bool("shader.haze", true));
	public static final ConfigEntry.Int SHADER_DEBUG = FILE.add(new ConfigEntry.Int("shader.debugView", 0, 0, 3));

	public static final ConfigEntry.Dec LOOK_EXPOSURE = FILE.add(new ConfigEntry.Dec("look.exposure", 1.0, 0.5, 1.6));
	public static final ConfigEntry.Dec LOOK_SATURATION = FILE.add(new ConfigEntry.Dec("look.saturation", 1.0, 0.0, 2.0));
	public static final ConfigEntry.Dec LOOK_CONTRAST = FILE.add(new ConfigEntry.Dec("look.contrast", 1.0, 0.7, 1.5));
	public static final ConfigEntry.Dec LOOK_WARMTH = FILE.add(new ConfigEntry.Dec("look.warmth", 0.0, -1.0, 1.0));
	public static final ConfigEntry.Dec LOOK_TONEMAP = FILE.add(new ConfigEntry.Dec("look.tonemap", 0.3, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_REFLECT = FILE.add(new ConfigEntry.Dec("look.reflections", 0.35, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_WET = FILE.add(new ConfigEntry.Dec("look.wetness", 0.6, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_FOG = FILE.add(new ConfigEntry.Dec("look.fog", 0.25, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_SHAFTS = FILE.add(new ConfigEntry.Dec("look.sunShafts", 0.5, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_PUDDLES = FILE.add(new ConfigEntry.Dec("look.puddles", 0.6, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_RAINBOW = FILE.add(new ConfigEntry.Dec("look.prismRainbow", 0.7, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_SHARPEN = FILE.add(new ConfigEntry.Dec("look.sharpen", 0.15, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_VIGNETTE = FILE.add(new ConfigEntry.Dec("look.vignette", 0.25, 0.0, 1.0));
	public static final ConfigEntry.Dec LOOK_GRAIN = FILE.add(new ConfigEntry.Dec("look.grain", 0.0, 0.0, 0.1));

	public static final ConfigEntry.Int BOUNCE_QUALITY = FILE.add(new ConfigEntry.Int("bounce.quality", 3, 0, 5));
	public static final ConfigEntry.Int BOUNCE_BOUNCES = FILE.add(new ConfigEntry.Int("bounce.custom.bounces", 3, 1, 6));
	public static final ConfigEntry.Int BOUNCE_RADIUS = FILE.add(new ConfigEntry.Int("bounce.custom.radius", 10, 3, 20));
	public static final ConfigEntry.Bool BOUNCE_SPILL = FILE.add(new ConfigEntry.Bool("bounce.custom.beamSpill", true));
	public static final ConfigEntry.Dec BOUNCE_INTENSITY = FILE.add(new ConfigEntry.Dec("bounce.intensity", 1.0, 0.0, 3.0));
	public static final ConfigEntry.Bool BOUNCE_COLOR_BLEED = FILE.add(new ConfigEntry.Bool("bounce.colorBleed", true));
	public static final ConfigEntry.Int BOUNCE_DISTANCE = FILE.add(new ConfigEntry.Int("bounce.renderDistance", 96, 16, 256));
	public static final ConfigEntry.Int BOUNCE_MAX_CELLS = FILE.add(new ConfigEntry.Int("bounce.maxCells", 80000, 5000, 400000));

	private ClientConfig() {
	}

	public static void load() {
		FILE.load();
	}
}
