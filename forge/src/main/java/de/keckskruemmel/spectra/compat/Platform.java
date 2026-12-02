package de.keckskruemmel.spectra.compat;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegisterEvent;

import de.keckskruemmel.spectra.Spectra;

/** The Forge side of everything the shared code needs from the loader. */
public final class Platform {
	private static Channel<CustomPacketPayload> channel;
	private static Consumer<CustomPacketPayload> clientReceiver = payload -> {
	};

	private Platform() {
	}

	public interface BlockEntityFactory<T extends BlockEntity> {
		T create(BlockPos pos, BlockState state);
	}

	private static final Map<ResourceKey<? extends Registry<?>>, List<Consumer<RegisterEvent>>> PENDING = new HashMap<>();

	/** Forge locks the vanilla registries, so entries are queued and written while the matching RegisterEvent runs. */
	public static <V, T extends V> T register(Registry<V> registry, ResourceKey<V> key, T value) {
		PENDING.computeIfAbsent(registry.key(), k -> new ArrayList<>()).add(event -> event.register(registry.key(), key.identifier(), () -> value));
		return value;
	}

	public static <V, T extends V> T register(Registry<V> registry, Identifier id, T value) {
		return register(registry, ResourceKey.create(registry.key(), id), value);
	}

	public static void flushRegistrations(RegisterEvent event) {
		List<Consumer<RegisterEvent>> queued = PENDING.remove(event.getRegistryKey());
		if (queued != null) {
			queued.forEach(entry -> entry.accept(event));
		}
	}

	public static Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	public static void setClientReceiver(Consumer<CustomPacketPayload> receiver) {
		clientReceiver = receiver;
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		channel.send(payload, PacketDistributor.PLAYER.with(player));
	}

	public static <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks) {
		return new BlockEntityType<>(factory::create, Set.of(blocks));
	}

	public static long chunkKey(BlockPos pos) {
		return ChunkPos.pack(pos);
	}

	public static long chunkKey(LevelChunk chunk) {
		return chunk.getPos().pack();
	}

	public static Collection<ServerPlayer> players(ServerLevel level) {
		return level.players();
	}

	public static void actionBar(Player player, Component message) {
		player.sendOverlayMessage(message);
	}

	public static <T extends CustomPacketPayload> void registerS2C(CustomPacketPayload.Type<T> type, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
		channel = ChannelBuilder.named(Spectra.id("beams")).networkProtocolVersion(1).optional().payloadChannel()
				.play().clientbound().addMain(type, codec, (payload, context) -> clientReceiver.accept(payload))
				.build();
	}

	public static CreativeModeTab.Builder tabBuilder() {
		return CreativeModeTab.builder();
	}

	public static void onChunkLoad(BiConsumer<ServerLevel, LevelChunk> listener) {
		ChunkEvent.Load.BUS.addListener(event -> {
			if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
				listener.accept(level, chunk);
			}
		});
	}

	public static void onLevelTick(Consumer<ServerLevel> listener) {
		TickEvent.LevelTickEvent.Post.BUS.addListener(event -> {
			if (event.level() instanceof ServerLevel level) {
				listener.accept(level);
			}
		});
	}

	public static void onLevelUnload(Consumer<ServerLevel> listener) {
		LevelEvent.Unload.BUS.addListener(event -> {
			if (event.getLevel() instanceof ServerLevel level) {
				listener.accept(level);
			}
		});
	}

	public static void onPlayerChangeLevel(BiConsumer<ServerPlayer, ServerLevel> listener) {
		PlayerEvent.PlayerChangedDimensionEvent.BUS.addListener(event -> {
			if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
				listener.accept(player, level);
			}
		});
	}
}
