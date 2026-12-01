package de.keckskruemmel.spectra.block;

import net.minecraft.util.StringRepresentable;

import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

public enum SensorMode implements StringRepresentable {
	ALL("all", null),
	INFRARED("infrared", Wavelength.INFRARED),
	VISIBLE("visible", Wavelength.VISIBLE),
	ULTRAVIOLET("ultraviolet", Wavelength.ULTRAVIOLET);

	private final String name;
	private final Wavelength wavelength;

	SensorMode(String name, Wavelength wavelength) {
		this.name = name;
		this.wavelength = wavelength;
	}

	public int signal(Spectrum spectrum) {
		return Math.min(Spectrum.REDSTONE_MAX, wavelength == null ? spectrum.peak() : spectrum.get(wavelength));
	}

	public SensorMode next(boolean reverse) {
		SensorMode[] values = values();
		return values[Math.floorMod(ordinal() + (reverse ? -1 : 1), values.length)];
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
