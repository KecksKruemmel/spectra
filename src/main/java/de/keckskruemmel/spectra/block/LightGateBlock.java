package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.Spectrum;

public class LightGateBlock extends RedstoneOpticalBlock {
	//#if legacy
	public static final MapCodec<LightGateBlock> CODEC = simpleCodec(LightGateBlock::new);
	//#endif

	public LightGateBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<LightGateBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		if (!passes(state, incoming) || state.getValue(POWERED)) {
			sink.absorb(spectrum);
		} else {
			sink.emit(incoming, spectrum, false);
		}
	}
}
