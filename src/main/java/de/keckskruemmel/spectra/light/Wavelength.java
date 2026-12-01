package de.keckskruemmel.spectra.light;

import net.minecraft.util.StringRepresentable;

public enum Wavelength implements StringRepresentable {
	INFRARED("infrared", 1, 0xFF4A2E),
	VISIBLE("visible", 0, 0xFFE9B8),
	ULTRAVIOLET("ultraviolet", -1, 0x9B5CFF);

	private final String name;
	private final int deflection;
	private final int color;

	Wavelength(String name, int deflection, int color) {
		this.name = name;
		this.deflection = deflection;
		this.color = color;
	}

	public int deflection() {
		return deflection;
	}

	public int color() {
		return color;
	}

	public Wavelength next(boolean reverse) {
		Wavelength[] values = values();
		return values[Math.floorMod(ordinal() + (reverse ? -1 : 1), values.length)];
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
