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
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

/** Lets one wavelength through in a straight line and swallows the rest. */
public class ColorFilterGlassBlock extends Block implements OpticalBlock, Calibratable {
	//#if legacy
	public static final MapCodec<ColorFilterGlassBlock> CODEC = simpleCodec(ColorFilterGlassBlock::new);
	//#endif
	public static final EnumProperty<Wavelength> FILTER = EnumProperty.create("filter", Wavelength.class);

	public ColorFilterGlassBlock(Properties properties) {
		super(properties);
		registerDefaultState(stateDefinition.any().setValue(FILTER, Wavelength.VISIBLE));
	}

	//#if legacy
	@Override
	public MapCodec<ColorFilterGlassBlock> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FILTER);
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		Spectrum passed = spectrum.only(state.getValue(FILTER));
		if (!passed.isDark()) {
			sink.emit(incoming, passed, false);
		}
	}

	@Override
	public boolean affectsBeam(BlockState oldState, BlockState newState) {
		return oldState.getValue(FILTER) != newState.getValue(FILTER);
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
