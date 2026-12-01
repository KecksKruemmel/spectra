package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

public class DichroicMirrorBlock extends BrassMirrorBlock {
	//#if legacy
	public static final MapCodec<DichroicMirrorBlock> CODEC = simpleCodec(DichroicMirrorBlock::new);
	//#endif
	public static final EnumProperty<Wavelength> FILTER = EnumProperty.create("filter", Wavelength.class);

	public DichroicMirrorBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FILTER, Wavelength.VISIBLE));
	}

	//#if legacy
	@Override
	public MapCodec<DichroicMirrorBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(FILTER);
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		Wavelength filter = state.getValue(FILTER);
		sink.emit(incoming.reflect(state.getValue(ROTATION)), spectrum.only(filter), false);
		Spectrum rest = spectrum.without(filter);
		if (!rest.isDark()) {
			sink.emit(incoming, rest, false);
		}
	}

	@Override
	public BlockState calibrate(BlockState state, boolean reverse) {
		return reverse ? state.setValue(FILTER, state.getValue(FILTER).next(false)) : super.calibrate(state, false);
	}

	@Override
	public Component describe(BlockState state) {
		return Component.translatable("spectra.calibration.dichroic", state.getValue(ROTATION) * 45,
				Component.translatable("spectra.wavelength." + state.getValue(FILTER).getSerializedName()));
	}
}
