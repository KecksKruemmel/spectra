package de.keckskruemmel.spectra.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.block.entity.LightSourceBlockEntity;
import de.keckskruemmel.spectra.compat.Platform;

public final class SpectraBlockEntities {
	public static final BlockEntityType<LightSourceBlockEntity> LIGHT_SOURCE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Spectra.id("light_source"),
			Platform.blockEntityType(LightSourceBlockEntity::new, SpectraBlocks.SOLAR_COLLECTOR, SpectraBlocks.SPECTRAL_EMITTER)
	);

	private SpectraBlockEntities() {
	}

	public static void init() {
	}
}
