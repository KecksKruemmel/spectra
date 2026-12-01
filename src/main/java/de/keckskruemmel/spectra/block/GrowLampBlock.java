package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import de.keckskruemmel.spectra.light.BeamReceiver;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

public class GrowLampBlock extends Block implements OpticalBlock, BeamReceiver {
	//#if legacy
	public static final MapCodec<GrowLampBlock> CODEC = simpleCodec(GrowLampBlock::new);
	//#endif
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public GrowLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false));
	}

	//#if legacy
	@Override
	public MapCodec<GrowLampBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT);
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(spectrum);
	}

	@Override
	public boolean affectsBeam(BlockState oldState, BlockState newState) {
		return false;
	}

	@Override
	public BlockState receive(BlockState state, Spectrum input) {
		return state.setValue(LIT, input.visible() > 0 || input.ultraviolet() > 0);
	}
}
