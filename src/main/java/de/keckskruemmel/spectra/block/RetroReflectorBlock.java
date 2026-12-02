package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

/** Sends a beam straight back the way it came, whatever the angle. */
public class RetroReflectorBlock extends Block implements OpticalBlock {
	//#if legacy
	public static final MapCodec<RetroReflectorBlock> CODEC = simpleCodec(RetroReflectorBlock::new);
	//#endif

	public RetroReflectorBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<RetroReflectorBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.emit(incoming.rotate(4), spectrum.attenuate(SpectraConfig.MIRROR_LOSS.get()), false);
	}
}
