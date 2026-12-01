package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.Spectrum;

public class BeamSplitterBlock extends BrassMirrorBlock {
	//#if legacy
	public static final MapCodec<BeamSplitterBlock> CODEC = simpleCodec(BeamSplitterBlock::new);
	//#endif

	public BeamSplitterBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<BeamSplitterBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		Spectrum half = spectrum.attenuate(1);
		sink.emit(incoming, half, false);
		sink.emit(incoming.reflect(state.getValue(ROTATION)), half, false);
	}
}
