package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.block.entity.LightSourceBlockEntity;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.LightSource;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

public class SolarCollectorBlock extends Block implements EntityBlock, OpticalBlock, LightSource, Calibratable {
	//#if legacy
	public static final MapCodec<SolarCollectorBlock> CODEC = simpleCodec(SolarCollectorBlock::new);
	//#endif
	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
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

	public SolarCollectorBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	public static int intensity(Level level, BlockPos pos) {
		int beacon = isOnBeacon(level, pos) ? SpectraConfig.BEACON_INTENSITY.get() : 0;
		BlockPos above = pos.above();
		if (!level.canSeeSky(above)) {
			return beacon;
		}
		if (!level.isBrightOutside()) {
			return Math.max(beacon, SpectraConfig.MOONLIGHT.get());
		}
		int sky = Mth.clamp(level.getBrightness(LightLayer.SKY, above) - level.getSkyDarken(), 0, 15);
		if (level.isThundering()) {
			sky -= SpectraConfig.THUNDER_PENALTY.get();
		} else if (level.isRaining()) {
			sky -= SpectraConfig.RAIN_PENALTY.get();
		}
		return Math.max(beacon, Mth.clamp(sky, 0, 15));
	}

	@Override
	public Spectrum emission(Level level, BlockPos pos, BlockState state) {
		return Spectrum.white(intensity(level, pos));
	}

	@Override
	public Octant direction(BlockState state) {
		return Octant.of(state.getValue(FACING));
	}

	private static boolean isOnBeacon(Level level, BlockPos pos) {
		BlockPos beacon = pos.below();
		if (!level.getBlockState(beacon).is(Blocks.BEACON)) {
			return false;
		}
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				BlockPos base = beacon.offset(dx, -1, dz);
				if (!level.isLoaded(base) || !level.getBlockState(base).is(BlockTags.BEACON_BASE_BLOCKS)) {
					return false;
				}
			}
		}
		return true;
	}

	//#if legacy
	@Override
	public MapCodec<? extends Block> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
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
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new LightSourceBlockEntity(pos, state);
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(spectrum);
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		Direction facing = state.getValue(FACING);
		return state.setValue(FACING, reverse ? facing.getCounterClockWise() : facing.getClockWise());
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.facing", Component.translatable("spectra.direction." + state.getValue(FACING).getSerializedName()));
	}
}
