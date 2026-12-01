package de.keckskruemmel.spectra.block;

//#if legacy
import com.mojang.serialization.MapCodec;
//#endif

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.BeamSink;
import de.keckskruemmel.spectra.light.Octant;
import de.keckskruemmel.spectra.light.OpticalBlock;
import de.keckskruemmel.spectra.light.Spectrum;
import de.keckskruemmel.spectra.light.Wavelength;

public class QuartzPrismBlock extends Block implements OpticalBlock {
	//#if legacy
	public static final MapCodec<QuartzPrismBlock> CODEC = simpleCodec(QuartzPrismBlock::new);
	//#endif
	private static final VoxelShape SHAPE = Shapes.or(
			Block.box(2, 0, 2, 14, 2, 14),
			Block.box(4, 2, 4, 12, 14, 12)
	);

	public QuartzPrismBlock(Properties properties) {
		super(properties);
	}

	//#if legacy
	@Override
	public MapCodec<? extends Block> codec() {
		return CODEC;
	}

	//#endif
	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	public void interact(BlockState state, Octant incoming, Spectrum spectrum, BeamSink sink) {
		for (Wavelength wavelength : Wavelength.values()) {
			int intensity = spectrum.get(wavelength) - SpectraConfig.PRISM_LOSS.get();
			if (intensity > 0) {
				sink.emit(incoming.rotate(wavelength.deflection()), Spectrum.of(wavelength, intensity), false);
			}
		}
	}
}
