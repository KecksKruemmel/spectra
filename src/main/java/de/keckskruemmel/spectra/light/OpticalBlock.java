package de.keckskruemmel.spectra.light;

import net.minecraft.world.level.block.state.BlockState;

public interface OpticalBlock {
	void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink);

	default boolean affectsBeam(BlockState oldState, BlockState newState) {
		return true;
	}
}
