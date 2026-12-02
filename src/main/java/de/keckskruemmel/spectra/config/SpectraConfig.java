package de.keckskruemmel.spectra.config;

public final class SpectraConfig {
	public static final ConfigFile FILE = new ConfigFile("spectra.json");

	public static final ConfigEntry.Int MAX_SEGMENTS = FILE.add(new ConfigEntry.Int("beam.maxSegments", 64, 8, 512));
	public static final ConfigEntry.Int MAX_LENGTH = FILE.add(new ConfigEntry.Int("beam.maxLength", 192, 16, 1024));
	public static final ConfigEntry.Int FALLOFF_DISTANCE = FILE.add(new ConfigEntry.Int("beam.falloffDistance", 16, 2, 128));
	public static final ConfigEntry.Int PRISM_LOSS = FILE.add(new ConfigEntry.Int("beam.prismLoss", 1, 0, 8));
	public static final ConfigEntry.Int MIRROR_LOSS = FILE.add(new ConfigEntry.Int("beam.mirrorLoss", 0, 0, 8));
	public static final ConfigEntry.Int AMPLIFIER_GAIN = FILE.add(new ConfigEntry.Int("beam.amplifierGain", 3, 1, 15));
	public static final ConfigEntry.Int CANNON_GAIN = FILE.add(new ConfigEntry.Int("beam.cannonGain", 8, 1, 15));

	public static final ConfigEntry.Int BEACON_INTENSITY = FILE.add(new ConfigEntry.Int("source.beaconIntensity", 15, 0, 15));
	public static final ConfigEntry.Int RAIN_PENALTY = FILE.add(new ConfigEntry.Int("source.rainPenalty", 3, 0, 15));
	public static final ConfigEntry.Int THUNDER_PENALTY = FILE.add(new ConfigEntry.Int("source.thunderPenalty", 6, 0, 15));
	public static final ConfigEntry.Int MOONLIGHT = FILE.add(new ConfigEntry.Int("source.moonlight", 0, 0, 15));
	public static final ConfigEntry.Int CHECK_INTERVAL = FILE.add(new ConfigEntry.Int("source.checkInterval", 20, 2, 200));

	public static final ConfigEntry.Bool EFFECTS = FILE.add(new ConfigEntry.Bool("effects.enabled", true));
	public static final ConfigEntry.Int EFFECT_INTERVAL = FILE.add(new ConfigEntry.Int("effects.interval", 10, 2, 100));
	public static final ConfigEntry.Bool CROP_GROWTH = FILE.add(new ConfigEntry.Bool("effects.cropGrowth", true));
	public static final ConfigEntry.Int GROWTH_SAMPLES = FILE.add(new ConfigEntry.Int("effects.growthSamples", 3, 1, 12));
	public static final ConfigEntry.Bool FURNACE_HEATING = FILE.add(new ConfigEntry.Bool("effects.furnaceHeating", true));
	public static final ConfigEntry.Bool ICE_MELTING = FILE.add(new ConfigEntry.Bool("effects.iceMelting", true));
	public static final ConfigEntry.Bool CRYSTAL_CHARGING = FILE.add(new ConfigEntry.Bool("effects.crystalCharging", true));
	public static final ConfigEntry.Bool AMETHYST_BUDDING = FILE.add(new ConfigEntry.Bool("effects.amethystBudding", true));
	public static final ConfigEntry.Bool LASER_BREAK = FILE.add(new ConfigEntry.Bool("effects.laserBreaksBlocks", true));
	public static final ConfigEntry.Int LASER_THRESHOLD = FILE.add(new ConfigEntry.Int("effects.laserThreshold", 18, 16, 24));
	public static final ConfigEntry.Dec LASER_MAX_HARDNESS = FILE.add(new ConfigEntry.Dec("effects.laserMaxHardness", 10.0, 0.0, 100.0));
	public static final ConfigEntry.Bool LASER_HURTS = FILE.add(new ConfigEntry.Bool("effects.laserHurtsEntities", true));
	public static final ConfigEntry.Dec LASER_DAMAGE = FILE.add(new ConfigEntry.Dec("effects.laserDamageScale", 1.0, 0.0, 5.0));
	public static final ConfigEntry.Int GROW_LAMP_RADIUS = FILE.add(new ConfigEntry.Int("effects.growLampRadius", 3, 1, 8));

	private SpectraConfig() {
	}

	public static void load() {
		FILE.load();
	}
}
