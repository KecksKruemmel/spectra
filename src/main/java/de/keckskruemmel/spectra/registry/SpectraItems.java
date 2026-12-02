package de.keckskruemmel.spectra.registry;

import java.util.function.Function;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.item.CalibrationWrenchItem;
import de.keckskruemmel.spectra.item.LightMeterItem;

public final class SpectraItems {
	public static final Item CALIBRATION_WRENCH = register("calibration_wrench", CalibrationWrenchItem::new, new Item.Properties().stacksTo(1));
	public static final Item BRASS_INGOT = register("brass_ingot", Item::new, new Item.Properties());
	public static final Item BRASS_PLATE = register("brass_plate", Item::new, new Item.Properties());
	public static final Item BRASS_GEAR = register("brass_gear", Item::new, new Item.Properties());
	public static final Item OPTICAL_FIBRE = register("optical_fibre", Item::new, new Item.Properties());
	public static final Item RESONANCE_DUST = register("resonance_dust", Item::new, new Item.Properties());
	public static final Item LIGHT_METER = register("light_meter", LightMeterItem::new, new Item.Properties().stacksTo(1));
	public static final Item BRASS_NUGGET = register("brass_nugget", Item::new, new Item.Properties());
	public static final Item PRISM_SHARD = register("prism_shard", Item::new, new Item.Properties());
	public static final Item LENS_BLANK = register("lens_blank", Item::new, new Item.Properties());
	public static final Item RESONANCE_CRYSTAL = register("resonance_crystal", Item::new, new Item.Properties());
	public static final Item CHARGED_RESONANCE_CRYSTAL = register("charged_resonance_crystal", Item::new,
			new Item.Properties().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true));

	public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Spectra.id("spectra"));
	public static final CreativeModeTab TAB = Platform.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, Platform.tabBuilder()
			.icon(() -> new ItemStack(SpectraBlocks.QUARTZ_PRISM))
			.title(Component.translatable("itemGroup.spectra"))
			.displayItems((parameters, output) -> {
				output.accept(SpectraBlocks.SOLAR_COLLECTOR);
				output.accept(SpectraBlocks.SPECTRAL_EMITTER);
				output.accept(SpectraBlocks.QUARTZ_PRISM);
				output.accept(SpectraBlocks.BRASS_MIRROR);
				output.accept(SpectraBlocks.BEAM_SPLITTER);
				output.accept(SpectraBlocks.DICHROIC_MIRROR);
				output.accept(SpectraBlocks.SPECTRAL_LENS);
				output.accept(SpectraBlocks.BEAM_AMPLIFIER);
				output.accept(SpectraBlocks.LIGHT_GATE);
				output.accept(SpectraBlocks.FILTER_GLASS);
				output.accept(SpectraBlocks.FIBRE_CABLE);
				output.accept(SpectraBlocks.LASER_CANNON);
				output.accept(SpectraBlocks.RETRO_REFLECTOR);
				output.accept(SpectraBlocks.OPTICAL_SENSOR);
				output.accept(SpectraBlocks.BEAM_TIMER);
				output.accept(SpectraBlocks.PHOTON_LAMP);
				output.accept(SpectraBlocks.GROW_LAMP);
				output.accept(SpectraBlocks.BRASS_LAMP);
				output.accept(SpectraBlocks.OPTICAL_GLASS);
				output.accept(SpectraBlocks.BRASS_BLOCK);
				output.accept(SpectraBlocks.CUT_BRASS);
				output.accept(SpectraBlocks.BRASS_PILLAR);
				output.accept(SpectraBlocks.RESONANCE_BLOCK);
				output.accept(SpectraBlocks.CHARGED_RESONANCE_BLOCK);
				output.accept(CALIBRATION_WRENCH);
				output.accept(LIGHT_METER);
				output.accept(BRASS_INGOT);
				output.accept(BRASS_NUGGET);
				output.accept(BRASS_PLATE);
				output.accept(BRASS_GEAR);
				output.accept(OPTICAL_FIBRE);
				output.accept(RESONANCE_DUST);
				output.accept(PRISM_SHARD);
				output.accept(LENS_BLANK);
				output.accept(RESONANCE_CRYSTAL);
				output.accept(CHARGED_RESONANCE_CRYSTAL);
			})
			.build());

	private SpectraItems() {
	}

	private static Item register(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Spectra.id(name));
		return Platform.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
	}

	public static void init() {
	}
}
