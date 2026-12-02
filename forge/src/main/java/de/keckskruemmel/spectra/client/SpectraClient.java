package de.keckskruemmel.spectra.client;

import net.minecraft.client.gui.screens.Screen;

import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;

import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.gui.ClientConfigScreen;
import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;

public final class SpectraClient {
	private static Screen pendingScreen;

	private SpectraClient() {
	}

	public static void init(FMLJavaModLoadingContext context) {
		ClientConfig.load();

		Platform.setClientReceiver(payload -> ClientBeamCache.apply((BeamUpdatePayload) payload));
		ClientPlayerNetworkEvent.LoggingIn.BUS.addListener(event -> ClientBeamCache.clear());
		ClientPlayerNetworkEvent.LoggingOut.BUS.addListener(event -> ClientBeamCache.clear());

		TickEvent.ClientTickEvent.Post.BUS.addListener(event -> {
			Minecraft client = Minecraft.getInstance();
			BeamRenderer.tickParticles(client);
			if (pendingScreen != null) {
				Screen screen = pendingScreen;
				pendingScreen = null;
				client.setScreenAndShow(screen);
			}
		});

		RegisterClientCommandsEvent.BUS.addListener(event -> event.getDispatcher().register(
				Commands.literal("spectraclient").executes(command -> {
					pendingScreen = new ClientConfigScreen(null);
					return 1;
				})));
	}
}
