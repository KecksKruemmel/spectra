package de.keckskruemmel.spectra.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.registry.SpectraBlockEntities;

public class LightSourceBlockEntity extends BlockEntity {
	public LightSourceBlockEntity(BlockPos pos, BlockState state) {
		super(SpectraBlockEntities.LIGHT_SOURCE, pos, state);
	}
}
