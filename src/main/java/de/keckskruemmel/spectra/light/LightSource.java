package de.keckskruemmel.spectra.light;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface LightSource {
	Spectrum emission(Level level, BlockPos pos, BlockState state);

	Octant direction(BlockState state);
}
