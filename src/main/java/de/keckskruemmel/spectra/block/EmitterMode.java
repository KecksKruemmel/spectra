package de.keckskruemmel.spectra.block;

import net.minecraft.util.StringRepresentable;

import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

public enum EmitterMode implements StringRepresentable {
	WHITE("white", null),
	INFRARED("infrared", Wavelength.INFRARED),
	VISIBLE("visible", Wavelength.VISIBLE),
	ULTRAVIOLET("ultraviolet", Wavelength.ULTRAVIOLET);

	private final String name;
	private final Wavelength wavelength;

	EmitterMode(String name, Wavelength wavelength) {
		this.name = name;
		this.wavelength = wavelength;
	}

	public Spectrum spectrum(int power) {
		return wavelength == null ? Spectrum.white(power) : Spectrum.of(wavelength, power);
	}

	public EmitterMode next(boolean reverse) {
		EmitterMode[] values = values();
		return values[Math.floorMod(ordinal() + (reverse ? -1 : 1), values.length)];
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
