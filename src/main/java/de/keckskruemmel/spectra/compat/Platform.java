package de.keckskruemmel.spectra.compat;

import java.nio.file.Path;
import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
//#if modern
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
//#else
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
//#endif

/** Everything that was renamed between the 1.21 and 26.x Fabric API and Minecraft lines. */
public final class Platform {
	private Platform() {
	}

	public interface BlockEntityFactory<T extends BlockEntity> {
		T create(BlockPos pos, BlockState state);
	}

	public static <V, T extends V> T register(Registry<V> registry, ResourceKey<V> key, T value) {
		return Registry.register(registry, key, value);
	}

	public static <V, T extends V> T register(Registry<V> registry, Identifier id, T value) {
		return Registry.register(registry, id, value);
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir();
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		ServerPlayNetworking.send(player, payload);
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
		return FabricBlockEntityTypeBuilder.create(factory::create, blocks).build();
	}

	public static long chunkKey(BlockPos pos) {
		//#if modern
		return ChunkPos.pack(pos);
		//#else
		return ChunkPos.asLong(pos);
		//#endif
	}

	public static long chunkKey(LevelChunk chunk) {
		//#if modern
		return chunk.getPos().pack();
		//#else
		return chunk.getPos().toLong();
		//#endif
	}

	public static Collection<ServerPlayer> players(ServerLevel level) {
		//#if modern
		return PlayerLookup.level(level);
		//#else
		return PlayerLookup.world(level);
		//#endif
	}

	public static void actionBar(Player player, Component message) {
		//#if modern
		player.sendOverlayMessage(message);
		//#else
		player.displayClientMessage(message, true);
		//#endif
	}

	public static <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
		//#if modern
		PayloadTypeRegistry.clientboundPlay().register(type, codec);
		//#else
		PayloadTypeRegistry.playS2C().register(type, codec);
		//#endif
	}

	public static CreativeModeTab.Builder tabBuilder() {
		//#if modern
		return FabricCreativeModeTab.builder();
		//#else
		return FabricItemGroup.builder();
		//#endif
	}

	public static void onChunkLoad(BiConsumer<ServerLevel, LevelChunk> listener) {
		//#if modern
		ServerChunkEvents.CHUNK_LOAD.register((level, chunk, generated) -> listener.accept(level, chunk));
		//#else
		ServerChunkEvents.CHUNK_LOAD.register(listener::accept);
		//#endif
	}

	public static void onLevelTick(Consumer<ServerLevel> listener) {
		//#if modern
		ServerTickEvents.END_LEVEL_TICK.register(listener::accept);
		//#else
		ServerTickEvents.END_WORLD_TICK.register(listener::accept);
		//#endif
	}

	public static void onLevelUnload(Consumer<ServerLevel> listener) {
		//#if modern
		ServerLevelEvents.UNLOAD.register((MinecraftServer server, ServerLevel level) -> listener.accept(level));
		//#else
		ServerWorldEvents.UNLOAD.register((MinecraftServer server, ServerLevel level) -> listener.accept(level));
		//#endif
	}

	public static void onPlayerChangeLevel(BiConsumer<ServerPlayer, ServerLevel> listener) {
		//#if modern
		ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL.register((player, origin, destination) -> listener.accept(player, destination));
		//#else
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> listener.accept(player, destination));
		//#endif
	}
}
