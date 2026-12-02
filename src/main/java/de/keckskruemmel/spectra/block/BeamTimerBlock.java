package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import de.keckskruemmel.spectra.light.BeamReceiver;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

/** Outputs redstone once a beam has hit its front for DELAY half seconds, and drops again as soon as the beam is gone. */
public class BeamTimerBlock extends Block implements OpticalBlock, BeamReceiver, Calibratable {
	//#if legacy
	public static final MapCodec<BeamTimerBlock> CODEC = simpleCodec(BeamTimerBlock::new);
	//#endif
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final BooleanProperty LIT = BlockStateProperties.LIT;
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
	public static final IntegerProperty DELAY = IntegerProperty.create("delay", 1, 4);
	private static final int TICKS_PER_STEP = 10;

	public BeamTimerBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(POWERED, false).setValue(DELAY, 2));
	}

	//#if legacy
	@Override
	public MapCodec<BeamTimerBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, LIT, POWERED, DELAY);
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
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWERED) ? 15 : 0;
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(incoming.along(state.getValue(FACING)) < 0 ? spectrum : Spectrum.DARK);
	}

	@Override
	public BlockState receive(BlockState state, Spectrum input) {
		boolean lit = !input.isDark();
		return state.setValue(LIT, lit).setValue(POWERED, lit && state.getValue(POWERED));
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!level.isClientSide() && state.getValue(LIT) && !state.getValue(POWERED) && !(oldState.is(this) && oldState.getValue(LIT))) {
			level.scheduleTick(pos, this, state.getValue(DELAY) * TICKS_PER_STEP);
		}
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (state.getValue(LIT) && !state.getValue(POWERED)) {
			level.setBlock(pos, state.setValue(POWERED, true), Block.UPDATE_ALL);
		}
	}

	@Override
	public boolean affectsBeam(BlockState oldState, BlockState newState) {
		return false;
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		int next = state.getValue(DELAY) + (reverse ? -1 : 1);
		return state.setValue(DELAY, next > 4 ? 1 : next < 1 ? 4 : next);
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.timer", state.getValue(DELAY) * 0.5D);
	}
}
