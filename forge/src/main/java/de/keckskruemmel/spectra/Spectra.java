package de.keckskruemmel.spectra;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.RegisterEvent;

import de.keckskruemmel.spectra.client.SpectraClient;
import de.keckskruemmel.spectra.command.SpectraCommand;
import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.LightNetworkManager;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;
import de.keckskruemmel.spectra.registry.SpectraBlockEntities;
import de.keckskruemmel.spectra.registry.SpectraBlocks;
import de.keckskruemmel.spectra.registry.SpectraItems;

@Mod(Spectra.MOD_ID)
public class Spectra {
	public static final String MOD_ID = "spectra";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	public Spectra(FMLJavaModLoadingContext context) {
		SpectraConfig.load();
		RegisterEvent.getBus(context.getModBusGroup()).addListener(event -> {
			if (event.getRegistryKey().equals(Registries.BLOCK)) {
				SpectraBlocks.init();
				SpectraBlockEntities.init();
				SpectraItems.init();
			}
			Platform.flushRegistrations(event);
		});
		Platform.registerS2C(BeamUpdatePayload.TYPE, BeamUpdatePayload.CODEC);

		RegisterCommandsEvent.BUS.addListener(event -> SpectraCommand.register(event.getDispatcher()));
		Platform.onChunkLoad((level, chunk) -> LightNetworkManager.get(level).onChunkLoaded(Platform.chunkKey(chunk)));
		Platform.onLevelTick(level -> LightNetworkManager.get(level).tick());
		Platform.onLevelUnload(LightNetworkManager::unload);
		ServerStoppedEvent.BUS.addListener(event -> LightNetworkManager.clear());

		PlayerEvent.PlayerLoggedInEvent.BUS.addListener(event -> sendSnapshot(event.getEntity()));
		PlayerEvent.PlayerRespawnEvent.BUS.addListener(event -> sendSnapshot(event.getEntity()));
		Platform.onPlayerChangeLevel((player, destination) -> LightNetworkManager.get(destination).sendSnapshot(player));

		if (FMLEnvironment.dist.isClient()) {
			SpectraClient.init(context);
		}
	}

	private static void sendSnapshot(Player player) {
		if (player instanceof ServerPlayer serverPlayer && serverPlayer.level() instanceof ServerLevel level) {
			LightNetworkManager.get(level).sendSnapshot(serverPlayer);
		}
	}
}
