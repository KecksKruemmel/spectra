package de.keckskruemmel.spectra.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.light.LightNetworkManager;
import de.keckskruemmel.spectra.light.Spectrum;

public class LightMeterItem extends Item {
	public LightMeterItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		if (!(context.getLevel() instanceof ServerLevel level)) {
			return InteractionResult.SUCCESS;
		}
		Player player = context.getPlayer();
		if (player != null) {
			Spectrum reading = LightNetworkManager.get(level).measure(context.getClickedPos());
			Platform.actionBar(player, reading.isDark()
					? Component.translatable("spectra.meter.dark")
					: Component.translatable("spectra.meter.reading", reading.infrared(), reading.visible(), reading.ultraviolet()));
		}
		return InteractionResult.SUCCESS;
	}
}
