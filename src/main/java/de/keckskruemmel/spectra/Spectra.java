package de.keckskruemmel.spectra;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

import de.keckskruemmel.spectra.block.entity.LightSourceBlockEntity;
import de.keckskruemmel.spectra.command.SpectraCommand;
import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.light.LightNetworkManager;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;
import de.keckskruemmel.spectra.registry.SpectraBlockEntities;
import de.keckskruemmel.spectra.registry.SpectraBlocks;
import de.keckskruemmel.spectra.registry.SpectraItems;

public class Spectra implements ModInitializer {
	public static final String MOD_ID = "spectra";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		SpectraConfig.load();
		SpectraBlocks.init();
		SpectraBlockEntities.init();
		SpectraItems.init();

		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> SpectraCommand.register(dispatcher));
		Platform.registerS2C(BeamUpdatePayload.TYPE, BeamUpdatePayload.CODEC);

		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof LightSourceBlockEntity) {
				LightNetworkManager.get(level).addEmitter(blockEntity.getBlockPos());
			}
		});
		ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof LightSourceBlockEntity) {
				LightNetworkManager.get(level).removeEmitter(blockEntity.getBlockPos());
			}
		});
		Platform.onChunkLoad((level, chunk) -> LightNetworkManager.get(level).onChunkLoaded(Platform.chunkKey(chunk)));
		Platform.onLevelTick(level -> LightNetworkManager.get(level).tick());
		Platform.onLevelUnload(LightNetworkManager::unload);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> LightNetworkManager.clear());

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
				LightNetworkManager.get((ServerLevel) handler.player.level()).sendSnapshot(handler.player));
		Platform.onPlayerChangeLevel((player, destination) -> LightNetworkManager.get(destination).sendSnapshot(player));
		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
				LightNetworkManager.get((ServerLevel) newPlayer.level()).sendSnapshot(newPlayer));
	}
}
