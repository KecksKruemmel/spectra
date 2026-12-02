package de.keckskruemmel.spectra.registry;

import java.util.function.Function;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.block.BeamAmplifierBlock;
import de.keckskruemmel.spectra.block.BeamSplitterBlock;
import de.keckskruemmel.spectra.block.BeamTimerBlock;
import de.keckskruemmel.spectra.block.ColorFilterGlassBlock;
import de.keckskruemmel.spectra.block.FibreCableBlock;
import de.keckskruemmel.spectra.block.LaserCannonBlock;
import de.keckskruemmel.spectra.block.BrassMirrorBlock;
import de.keckskruemmel.spectra.block.DichroicMirrorBlock;
import de.keckskruemmel.spectra.block.GrowLampBlock;
import de.keckskruemmel.spectra.block.LightGateBlock;
import de.keckskruemmel.spectra.block.OpticalSensorBlock;
import de.keckskruemmel.spectra.block.PhotonLampBlock;
import de.keckskruemmel.spectra.block.QuartzPrismBlock;
import de.keckskruemmel.spectra.block.RetroReflectorBlock;
import de.keckskruemmel.spectra.block.SolarCollectorBlock;
import de.keckskruemmel.spectra.block.SpectralEmitterBlock;
import de.keckskruemmel.spectra.block.SpectralLensBlock;

public final class SpectraBlocks {
	public static final Block SOLAR_COLLECTOR = register("solar_collector", SolarCollectorBlock::new,
			brass().strength(2.5F, 6.0F));
	public static final Block QUARTZ_PRISM = register("quartz_prism", QuartzPrismBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).sound(SoundType.AMETHYST).strength(1.5F).noOcclusion().requiresCorrectToolForDrops());
	public static final Block BRASS_MIRROR = register("brass_mirror", BrassMirrorBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block OPTICAL_SENSOR = register("optical_sensor", OpticalSensorBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block SPECTRAL_LENS = register("spectral_lens", SpectralLensBlock::new,
			brass().sound(SoundType.GLASS).strength(1.5F, 6.0F));

	public static final Block SPECTRAL_EMITTER = register("spectral_emitter", SpectralEmitterBlock::new,
			brass().strength(2.5F, 6.0F));
	public static final Block BEAM_SPLITTER = register("beam_splitter", BeamSplitterBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block DICHROIC_MIRROR = register("dichroic_mirror", DichroicMirrorBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block BEAM_AMPLIFIER = register("beam_amplifier", BeamAmplifierBlock::new,
			brass().strength(3.0F, 6.0F));
	public static final Block LIGHT_GATE = register("light_gate", LightGateBlock::new,
			brass().strength(3.0F, 6.0F));
	public static final Block LASER_CANNON = register("laser_cannon", LaserCannonBlock::new,
			brass().strength(3.5F, 8.0F));
	public static final Block BEAM_TIMER = register("beam_timer", BeamTimerBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block FIBRE_CABLE = register("fibre_cable", FibreCableBlock::new,
			brass().sound(SoundType.GLASS).strength(1.0F, 3.0F));
	public static final Block FILTER_GLASS = register("filter_glass", ColorFilterGlassBlock::new,
			brass().sound(SoundType.GLASS).strength(1.5F, 6.0F));
	public static final Block RETRO_REFLECTOR = register("retro_reflector", RetroReflectorBlock::new,
			brass().strength(2.0F, 6.0F));
	public static final Block BRASS_LAMP = register("brass_lamp", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(1.5F).lightLevel(state -> 15).requiresCorrectToolForDrops());
	public static final Block PHOTON_LAMP = register("photon_lamp", PhotonLampBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.SAND).sound(SoundType.GLASS).strength(0.8F)
					.lightLevel(state -> state.getValue(PhotonLampBlock.LEVEL)));
	public static final Block GROW_LAMP = register("grow_lamp", GrowLampBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.GLASS).strength(0.8F)
					.lightLevel(state -> state.getValue(GrowLampBlock.LIT) ? 10 : 0));
	public static final Block BRASS_BLOCK = register("brass_block", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(3.0F, 6.0F).requiresCorrectToolForDrops());
	public static final Block OPTICAL_GLASS = register("optical_glass", TransparentBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(0.4F).noOcclusion());

	public static final Block CUT_BRASS = register("cut_brass", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(3.0F, 6.0F).requiresCorrectToolForDrops());
	public static final Block BRASS_PILLAR = register("brass_pillar", RotatedPillarBlock::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(3.0F, 6.0F).requiresCorrectToolForDrops());
	public static final Block RESONANCE_BLOCK = register("resonance_block", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.AMETHYST).strength(1.5F).lightLevel(state -> 6).requiresCorrectToolForDrops());
	public static final Block CHARGED_RESONANCE_BLOCK = register("charged_resonance_block", Block::new,
			BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).sound(SoundType.AMETHYST).strength(1.5F).lightLevel(state -> 11).requiresCorrectToolForDrops());

	private SpectraBlocks() {
	}

	private static BlockBehaviour.Properties brass() {
		return BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops();
	}

	private static Block register(String name, Function<BlockBehaviour.Properties, Block> factory, BlockBehaviour.Properties properties) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, Spectra.id(name));
		Block block = Platform.register(BuiltInRegistries.BLOCK, blockKey, factory.apply(properties.setId(blockKey)));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Spectra.id(name));
		Platform.register(BuiltInRegistries.ITEM, itemKey, new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix()));
		return block;
	}

	public static void init() {
	}
}
