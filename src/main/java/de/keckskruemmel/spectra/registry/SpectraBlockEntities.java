package de.keckskruemmel.spectra.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.block.entity.LightSourceBlockEntity;

public final class SpectraBlockEntities {
	public static final BlockEntityType<LightSourceBlockEntity> LIGHT_SOURCE = Registry.register(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			Spectra.id("light_source"),
			FabricBlockEntityTypeBuilder.create(LightSourceBlockEntity::new, SpectraBlocks.SOLAR_COLLECTOR, SpectraBlocks.SPECTRAL_EMITTER).build()
	);

	private SpectraBlockEntities() {
	}

	public static void init() {
	}
}
