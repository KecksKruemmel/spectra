package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

public class SpectralLensBlock extends Block implements OpticalBlock, Calibratable {
	//#if legacy
	public static final MapCodec<SpectralLensBlock> CODEC = simpleCodec(SpectralLensBlock::new);
	//#endif
	public static final EnumProperty<Wavelength> FILTER = EnumProperty.create("filter", Wavelength.class);
	public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
	private static final VoxelShape BASE = Block.box(5, 0, 5, 11, 2, 11);
	private static final VoxelShape SHAPE_Z = Shapes.or(BASE, Block.box(3, 2, 6.5, 13, 14, 9.5));
	private static final VoxelShape SHAPE_X = Shapes.or(BASE, Block.box(6.5, 2, 3, 9.5, 14, 13));

	public SpectralLensBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FILTER, Wavelength.VISIBLE).setValue(AXIS, Direction.Axis.Z));
	}

	//#if legacy
	@Override
	public MapCodec<? extends Block> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FILTER, AXIS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		if (rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90) {
			return state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
		}
		return state;
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.emit(incoming, spectrum.only(state.getValue(FILTER)), true);
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		return state.setValue(FILTER, state.getValue(FILTER).next(reverse));
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.filter", Component.translatable("spectra.wavelength." + state.getValue(FILTER).getSerializedName()));
	}
}
