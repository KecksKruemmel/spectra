package de.keckskruemmel.spectra.client.light;

import de.keckskruemmel.spectra.client.config.ClientConfig;

public record BounceSettings(boolean enabled, int bounces, int radius, boolean spill) {
	public static final String[] QUALITY_NAMES = {"Off", "Low", "Medium", "High", "Ultra", "Custom"};

	public static BounceSettings current() {
		return switch (ClientConfig.BOUNCE_QUALITY.get()) {
			case 0 -> new BounceSettings(false, 0, 0, false);
			case 1 -> new BounceSettings(true, 1, 6, false);
			case 2 -> new BounceSettings(true, 2, 8, true);
			case 3 -> new BounceSettings(true, 3, 10, true);
			case 4 -> new BounceSettings(true, 4, 14, true);
			default -> new BounceSettings(true, ClientConfig.BOUNCE_BOUNCES.get(), ClientConfig.BOUNCE_RADIUS.get(), ClientConfig.BOUNCE_SPILL.get());
		};
	}
}
