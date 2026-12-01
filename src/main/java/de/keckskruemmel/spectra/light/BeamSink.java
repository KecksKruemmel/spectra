package de.keckskruemmel.spectra.light;

public interface BeamSink {
	void emit(Octant direction, Spectrum spectrum, boolean collimate);

	void absorb(Spectrum spectrum);
}
