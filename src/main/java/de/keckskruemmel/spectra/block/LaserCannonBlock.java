package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.Spectrum;

/** Fires a hard, collimated beam while powered. Unpowered it swallows the beam it is fed. */
public class LaserCannonBlock extends RedstoneOpticalBlock {
	//#if legacy
	public static final MapCodec<LaserCannonBlock> CODEC = simpleCodec(LaserCannonBlock::new);
	//#endif

	public LaserCannonBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<LaserCannonBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		if (passes(state, incoming) && state.getValue(POWERED)) {
			sink.emit(incoming, spectrum.amplify(SpectraConfig.CANNON_GAIN.get()), true);
		} else {
			sink.absorb(spectrum);
		}
	}
}
