package de.keckskruemmel.spectra.light;

import net.minecraft.world.level.block.state.BlockState;

public interface BeamReceiver {
	BlockState receive(BlockState state, Spectrum input);
}
