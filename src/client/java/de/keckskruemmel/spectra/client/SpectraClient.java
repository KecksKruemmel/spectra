package de.keckskruemmel.spectra.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
//#if legacy
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
//#endif

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
//#if modern
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLevelEvents;
//#else
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
//#endif
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//#if legacy
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
//#endif

import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.gui.ClientConfigScreen;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;
import de.keckskruemmel.spectra.registry.SpectraBlocks;

public class SpectraClient implements ClientModInitializer {
	private static Screen pendingScreen;

	@Override
	public void onInitializeClient() {
		ClientConfig.load();

		//#if legacy
		BlockRenderLayerMap.putBlocks(ChunkSectionLayer.TRANSLUCENT, SpectraBlocks.QUARTZ_PRISM, SpectraBlocks.SPECTRAL_LENS, SpectraBlocks.BRASS_MIRROR,
				SpectraBlocks.BEAM_SPLITTER, SpectraBlocks.DICHROIC_MIRROR, SpectraBlocks.OPTICAL_GLASS);
		//#endif

		ClientPlayNetworking.registerGlobalReceiver(BeamUpdatePayload.TYPE, (payload, context) -> ClientBeamCache.apply(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientBeamCache.clear());
		//#if modern
		ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((client, level) -> ClientBeamCache.clear());
		//#else
		ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, level) -> ClientBeamCache.clear());
		//#endif

		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
			String key = "tooltip.spectra." + id.getPath();
			if (id.getNamespace().equals("spectra") && Language.getInstance().has(key)) {
				lines.add(Component.translatable(key).withStyle(ChatFormatting.GRAY));
			}
		});

		FabricRenderHooks.register();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			BeamRenderer.tickParticles(client);
			if (pendingScreen != null) {
				Screen screen = pendingScreen;
				pendingScreen = null;
				//#if modern
				client.setScreenAndShow(screen);
				//#else
				client.setScreen(screen);
				//#endif
			}
		});

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, buildContext) -> dispatcher.register(
				//#if modern
				ClientCommands.literal("spectraclient")
				//#else
				ClientCommandManager.literal("spectraclient")
				//#endif
						.executes(context -> {
							pendingScreen = new ClientConfigScreen(null);
							return 1;
						})));
	}
}
