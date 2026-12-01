package de.keckskruemmel.spectra.light;

/**
 * How dangerous a beam is, from its strongest wavelength. A plain beam never exceeds 15. Every powered amplifier adds
 * levels, so the stages are meant to be climbed one amplifier at a time:
 *
 *   0  up to 15   harmless
 *   1  16 and 17  warm, still harmless
 *   2  from the threshold (18 by default) scorches soft things: wool, leaves, dirt, and hurts a little
 *   3  +2         cuts wood, sand, stone slowly; ignites what it hits when infrared
 *   4  +4         cuts stone and ore, hurts properly
 *   5  +6         cuts almost everything below the hardness cap
 *
 * Infrared (red) cuts and burns best, ultraviolet hurts living things most, visible light sits in between.
 */
public final class DamageTier {
	private static final float[] HARDNESS = {0.0F, 0.0F, 0.8F, 2.2F, 5.0F, 10.0F};
	private static final float[] HEARTS = {0.0F, 0.0F, 1.0F, 2.0F, 4.0F, 6.0F};
	private static final float[] CUT_SPEED = {0.0F, 0.0F, 0.4F, 0.5F, 0.6F, 0.8F};

	private DamageTier() {
	}

	public static int of(int peak, int threshold) {
		if (peak < threshold - 2) {
			return peak > 15 ? 1 : 0;
		}
		if (peak < threshold) {
			return 1;
		}
		return Math.min(5, 2 + (peak - threshold) / 2);
	}

	public static float hardnessLimit(int tier) {
		return HARDNESS[tier];
	}

	public static float damage(int tier) {
		return HEARTS[tier];
	}

	public static float cutSpeed(int tier) {
		return CUT_SPEED[tier];
	}

	/** Infrared cuts and burns best. */
	public static float heatFactor(Spectrum spectrum) {
		return 1.0F + 0.5F * spectrum.infrared() / Math.max(1, spectrum.peak());
	}

	/** Ultraviolet is hardest on living things. */
	public static float lifeFactor(Spectrum spectrum) {
		return 1.0F + 0.5F * spectrum.ultraviolet() / Math.max(1, spectrum.peak());
	}
}
