package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.block.entity.LightSourceBlockEntity;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.LightNetworkManager;
import de.keckskruemmel.spectra.light.LightSource;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

public class SpectralEmitterBlock extends Block implements EntityBlock, OpticalBlock, LightSource, Calibratable {
	//#if legacy
	public static final MapCodec<SpectralEmitterBlock> CODEC = simpleCodec(SpectralEmitterBlock::new);
	//#endif
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
	public static final EnumProperty<EmitterMode> MODE = EnumProperty.create("mode", EmitterMode.class);
	private static final VoxelShape BODY = Shapes.or(
			Block.box(0, 0, 0, 16, 2, 16),
			Block.box(6, 2, 6, 10, 11, 10),
			Block.box(1, 9, 1, 15, 15, 15)
	);
	private static final VoxelShape[] SHAPES = new VoxelShape[] {
			Shapes.or(BODY, Block.box(6, 6, 10, 10, 10, 16)),
			Shapes.or(BODY, Block.box(0, 6, 6, 6, 10, 10)),
			Shapes.or(BODY, Block.box(6, 6, 0, 10, 10, 6)),
			Shapes.or(BODY, Block.box(10, 6, 6, 16, 10, 10))
	};

	public SpectralEmitterBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MODE, EmitterMode.WHITE));
	}

	//#if legacy
	@Override
	public MapCodec<SpectralEmitterBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING, MODE);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(FACING).get2DDataValue()];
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
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, Orientation orientation, boolean movedByPiston) {
		if (level instanceof ServerLevel server) {
			LightNetworkManager.get(server).markDirty(pos);
		}
	}

	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LightSourceBlockEntity(pos, state);
	}

	@Override
	public Spectrum emission(Level level, BlockPos pos, BlockState state) {
		return state.getValue(MODE).spectrum(level.getBestNeighborSignal(pos));
	}

	@Override
	public Octant direction(BlockState state) {
		return Octant.of(state.getValue(FACING));
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(spectrum);
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		if (reverse) {
			return state.setValue(MODE, state.getValue(MODE).next(false));
		}
		return state.setValue(FACING, state.getValue(FACING).getClockWise());
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.emitter",
				Component.translatable("spectra.direction." + state.getValue(FACING).getSerializedName()),
				Component.translatable("spectra.emitter_mode." + state.getValue(MODE).getSerializedName()));
	}
}
