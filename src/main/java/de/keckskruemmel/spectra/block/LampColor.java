package de.keckskruemmel.spectra.block;

import net.minecraft.util.StringRepresentable;

import de.keckskruemmel.spectra.light.Spectrum;

/** The colour a lamp takes from the wavelengths that reach it. */
public enum LampColor implements StringRepresentable {
	WHITE("white", 0xFFF8F0),
	INFRARED("infrared", 0xFF4A2E),
	VISIBLE("visible", 0xFFE9B8),
	ULTRAVIOLET("ultraviolet", 0x9B5CFF),
	WARM("warm", 0xFF9C74),
	COLD("cold", 0xCDA6DC),
	MAGENTA("magenta", 0xCD5398);

	private final String name;
	private final int rgb;

	LampColor(String name, int rgb) {
		this.name = name;
		this.rgb = rgb;
	}

	public int rgb() {
		return rgb;
	}

	public static LampColor of(Spectrum spectrum) {
		boolean ir = spectrum.infrared() > 0;
		boolean vis = spectrum.visible() > 0;
		boolean uv = spectrum.ultraviolet() > 0;
		if (ir && vis && uv) {
			return WHITE;
		}
		if (ir && vis) {
			return WARM;
		}
		if (vis && uv) {
			return COLD;
		}
		if (ir && uv) {
			return MAGENTA;
		}
		if (ir) {
			return INFRARED;
		}
		if (uv) {
			return ULTRAVIOLET;
		}
		return VISIBLE;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
