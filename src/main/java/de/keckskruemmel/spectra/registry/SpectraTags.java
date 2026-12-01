package de.keckskruemmel.spectra.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

import de.keckskruemmel.spectra.Spectra;

public final class SpectraTags {
	public static final TagKey<Block> BEAM_TRANSPARENT = block("beam_transparent");
	public static final TagKey<Block> BEAM_OPAQUE = block("beam_opaque");
	public static final TagKey<Block> LASER_PROOF = block("laser_proof");
	public static final TagKey<Block> LIGHT_GROWABLE = block("light_growable");

	private SpectraTags() {
	}

	private static TagKey<Block> block(String name) {
		return TagKey.create(Registries.BLOCK, Spectra.id(name));
	}
}
