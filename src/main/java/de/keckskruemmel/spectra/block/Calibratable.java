package de.keckskruemmel.spectra.block;

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;

public interface Calibratable {
	BlockState calibrate(BlockState state, boolean reverse);

	Component describe(BlockState state);
}
