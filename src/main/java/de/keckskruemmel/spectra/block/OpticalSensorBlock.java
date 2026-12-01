package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.light.BeamReceiver;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;

public class OpticalSensorBlock extends Block implements OpticalBlock, BeamReceiver, Calibratable {
	//#if legacy
	public static final MapCodec<OpticalSensorBlock> CODEC = simpleCodec(OpticalSensorBlock::new);
	//#endif
	public static final EnumProperty<SensorMode> MODE = EnumProperty.create("mode", SensorMode.class);
	public static final IntegerProperty POWER = BlockStateProperties.POWER;
	private static final VoxelShape SHAPE = Shapes.or(
			Block.box(0, 0, 0, 16, 4, 16),
			Block.box(4, 4, 4, 12, 7, 12)
	);

	public OpticalSensorBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(MODE, SensorMode.ALL).setValue(POWER, 0));
	}

	//#if legacy
	@Override
	public MapCodec<? extends Block> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(MODE, POWER);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return state.getValue(POWER);
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		sink.absorb(spectrum);
	}

	@Override
	public BlockState receive(BlockState state, Spectrum input) {
		return state.setValue(POWER, state.getValue(MODE).signal(input));
	}

	@Override
	public boolean affectsBeam(BlockState oldState, BlockState newState) {
		return oldState.getValue(MODE) != newState.getValue(MODE);
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		return state.setValue(MODE, state.getValue(MODE).next(reverse));
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.mode", Component.translatable("spectra.sensor_mode." + state.getValue(MODE).getSerializedName()));
	}
}
