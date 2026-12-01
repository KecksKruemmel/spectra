package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.Spectrum;

public class BeamAmplifierBlock extends RedstoneOpticalBlock {
	//#if legacy
	public static final MapCodec<BeamAmplifierBlock> CODEC = simpleCodec(BeamAmplifierBlock::new);
	//#endif

	public BeamAmplifierBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<BeamAmplifierBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		if (!passes(state, incoming)) {
			sink.absorb(spectrum);
		} else if (state.getValue(POWERED)) {
			sink.emit(incoming, spectrum.amplify(SpectraConfig.AMPLIFIER_GAIN.get()), true);
		} else {
			sink.emit(incoming, spectrum.attenuate(1), false);
		}
	}
}
