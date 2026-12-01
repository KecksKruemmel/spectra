package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;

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
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public GrowLampBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(LIT, false).setValue(FACING, Direction.NORTH));
	}

	//#if legacy
	@Override
	public MapCodec<GrowLampBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(LIT, FACING);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state.rotate(mirror.getRotation(state.getValue(FACING)));
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(incoming.along(state.getValue(FACING)) < 0 ? spectrum : Spectrum.DARK);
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
