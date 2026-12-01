package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

public class BrassMirrorBlock extends Block implements OpticalBlock, Calibratable {
	//#if legacy
	public static final MapCodec<BrassMirrorBlock> CODEC = simpleCodec(BrassMirrorBlock::new);
	//#endif
	public static final IntegerProperty ROTATION = IntegerProperty.create("rotation", 0, 7);
	private static final VoxelShape BASE = Block.box(4, 0, 4, 12, 3, 12);
	private static final VoxelShape[] SHAPES = new VoxelShape[] {
			Shapes.or(BASE, Block.box(0, 2, 7, 16, 16, 9)),
			Shapes.or(BASE, Block.box(2, 2, 2, 14, 16, 14)),
			Shapes.or(BASE, Block.box(7, 2, 0, 9, 16, 16)),
			Shapes.or(BASE, Block.box(2, 2, 2, 14, 16, 14))
	};

	public BrassMirrorBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(ROTATION, 0));
	}

	//#if legacy
	@Override
	public MapCodec<? extends Block> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(ROTATION);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		int octant = Mth.floor(context.getRotation() / 45.0F + 0.5F) + 4;
		return defaultBlockState().setValue(ROTATION, Math.floorMod(octant, 8));
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPES[state.getValue(ROTATION) & 3];
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return state.setValue(ROTATION, Math.floorMod(state.getValue(ROTATION) + rotation.ordinal() * 2, 8));
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.emit(incoming.reflect(state.getValue(ROTATION)), spectrum.attenuate(SpectraConfig.MIRROR_LOSS.get()), false);
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		return state.setValue(ROTATION, Math.floorMod(state.getValue(ROTATION) + (reverse ? -1 : 1), 8));
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.angle", state.getValue(ROTATION) * 45);
	}
}
