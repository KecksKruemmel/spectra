package de.keckskruemmel.spectra.light;

public record Spectrum(int infrared, int visible, int ultraviolet) {
	public static final int MAX = 24;
	public static final int REDSTONE_MAX = 15;
	public static final Spectrum DARK = new Spectrum(0, 0, 0);

	public Spectrum {
		infrared = clamp(infrared);
		visible = clamp(visible);
		ultraviolet = clamp(ultraviolet);
	}

	public static Spectrum white(int intensity) {
		return new Spectrum(intensity, intensity, intensity);
	}

	public static Spectrum of(Wavelength wavelength, int intensity) {
		return switch (wavelength) {
			case INFRARED -> new Spectrum(intensity, 0, 0);
			case VISIBLE -> new Spectrum(0, intensity, 0);
			case ULTRAVIOLET -> new Spectrum(0, 0, intensity);
		};
	}

	public int get(Wavelength wavelength) {
		return switch (wavelength) {
			case INFRARED -> infrared;
			case VISIBLE -> visible;
			case ULTRAVIOLET -> ultraviolet;
		};
	}

	public boolean isDark() {
		return infrared == 0 && visible == 0 && ultraviolet == 0;
	}

	public int peak() {
		return Math.max(infrared, Math.max(visible, ultraviolet));
	}

	public Spectrum attenuate(int amount) {
		return new Spectrum(infrared - amount, visible - amount, ultraviolet - amount);
	}

	public Spectrum only(Wavelength wavelength) {
		return of(wavelength, get(wavelength));
	}

	public Spectrum without(Wavelength wavelength) {
		return switch (wavelength) {
			case INFRARED -> new Spectrum(0, visible, ultraviolet);
			case VISIBLE -> new Spectrum(infrared, 0, ultraviolet);
			case ULTRAVIOLET -> new Spectrum(infrared, visible, 0);
		};
	}

	public Spectrum amplify(int amount) {
		return new Spectrum(infrared > 0 ? infrared + amount : 0, visible > 0 ? visible + amount : 0, ultraviolet > 0 ? ultraviolet + amount : 0);
	}

	public Spectrum max(Spectrum other) {
		return new Spectrum(Math.max(infrared, other.infrared), Math.max(visible, other.visible), Math.max(ultraviolet, other.ultraviolet));
	}

	public int color() {
		int lit = (infrared > 0 ? 1 : 0) + (visible > 0 ? 1 : 0) + (ultraviolet > 0 ? 1 : 0);
		if (lit == 3) {
			return 0xFFF8F0;
		}
		int total = infrared + visible + ultraviolet;
		if (total == 0) {
			return 0;
		}
		int r = 0;
		int g = 0;
		int b = 0;
		for (Wavelength wavelength : Wavelength.values()) {
			int weight = get(wavelength);
			int c = wavelength.color();
			r += (c >> 16 & 0xFF) * weight;
			g += (c >> 8 & 0xFF) * weight;
			b += (c & 0xFF) * weight;
		}
		return (r / total) << 16 | (g / total) << 8 | b / total;
	}

	private static int clamp(int value) {
		return Math.max(0, Math.min(MAX, value));
	}
}
