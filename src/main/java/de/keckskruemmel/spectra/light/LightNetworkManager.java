package de.keckskruemmel.spectra.light;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;

import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;

public final class LightNetworkManager {
	private static final Map<ServerLevel, LightNetworkManager> MANAGERS = new IdentityHashMap<>();

	private final ServerLevel level;
	private final Long2ObjectMap<Emitter> emitters = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectMap<LongSet> cellIndex = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectMap<LongSet> chunkIndex = new Long2ObjectOpenHashMap<>();
	private final LongSet dirty = new LongOpenHashSet();
	private final LongList removed = new LongArrayList();
	private final Long2ObjectMap<Spectrum> receiverInput = new Long2ObjectOpenHashMap<>();
	private final Long2FloatMap damage = new Long2FloatOpenHashMap();
	private long ticks;

	static final class Emitter {
		final BlockPos pos;
		Spectrum emission;
		BeamTrace trace;
		List<BeamUpdatePayload.Segment> synced = List.of();

		Emitter(BlockPos pos) {
			this.pos = pos;
		}
	}

	private LightNetworkManager(ServerLevel level) {
		this.level = level;
	}

	public static LightNetworkManager get(ServerLevel level) {
		return MANAGERS.computeIfAbsent(level, LightNetworkManager::new);
	}

	public static void unload(ServerLevel level) {
		MANAGERS.remove(level);
	}

	public static void clear() {
		MANAGERS.clear();
	}

	public void addEmitter(BlockPos pos) {
		long key = pos.asLong();
		if (!emitters.containsKey(key)) {
			emitters.put(key, new Emitter(pos.immutable()));
		}
		dirty.add(key);
	}

	public void removeEmitter(BlockPos pos) {
		long key = pos.asLong();
		Emitter emitter = emitters.remove(key);
		dirty.remove(key);
		if (emitter == null) {
			return;
		}
		unindex(key, emitter.trace);
		emitter.trace = null;
		removed.add(key);
	}

	public void markDirty(BlockPos pos) {
		if (emitters.containsKey(pos.asLong())) {
			dirty.add(pos.asLong());
		}
	}

	public Spectrum measure(BlockPos pos) {
		Spectrum result = receiverInput.getOrDefault(pos.asLong(), Spectrum.DARK);
		LongSet through = cellIndex.get(pos.asLong());
		if (through == null) {
			return result;
		}
		for (long key : through) {
			Emitter emitter = emitters.get(key);
			if (emitter == null || emitter.trace == null) {
				continue;
			}
			for (BeamSegment segment : emitter.trace.segments()) {
				if (segment.covers(pos)) {
					result = result.max(segment.spectrum());
				}
			}
		}
		return result;
	}

	public void onBlockChanged(BlockPos pos, BlockState oldState, BlockState newState) {
		LongSet affected = cellIndex.get(pos.asLong());
		if (affected == null || affected.isEmpty()) {
			return;
		}
		if (oldState.getBlock() == newState.getBlock() && newState.getBlock() instanceof OpticalBlock optical) {
			if (!optical.affectsBeam(oldState, newState)) {
				return;
			}
		} else {
			BeamTracer.Medium before = BeamTracer.classify(level, pos, oldState);
			if (before != BeamTracer.Medium.OPTICAL && before == BeamTracer.classify(level, pos, newState)) {
				return;
			}
		}
		dirty.addAll(affected);
	}

	public void onChunkLoaded(long chunk) {
		LongSet waiting = chunkIndex.remove(chunk);
		if (waiting != null) {
			dirty.addAll(waiting);
		}
	}

	public void tick() {
		ticks++;
		if (ticks % SpectraConfig.CHECK_INTERVAL.get() == 0) {
			for (Emitter emitter : emitters.values()) {
				if (level.isLoaded(emitter.pos) && !currentEmission(emitter.pos).equals(emitter.emission)) {
					dirty.add(emitter.pos.asLong());
				}
			}
		}
		if (!dirty.isEmpty() || !removed.isEmpty()) {
			rebuild();
		}
		if (SpectraConfig.EFFECTS.get() && ticks % SpectraConfig.EFFECT_INTERVAL.get() == 0 && !emitters.isEmpty()) {
			BeamEffects.apply(level, emitters.values(), damage);
		}
	}

	private void rebuild() {
		long[] keys = dirty.toLongArray();
		dirty.clear();
		List<BeamUpdatePayload.Beam> changed = new ArrayList<>();
		for (long key : keys) {
			Emitter emitter = emitters.get(key);
			if (emitter == null) {
				continue;
			}
			unindex(key, emitter.trace);
			emitter.trace = traceFrom(emitter);
			index(key, emitter.trace);
			List<BeamUpdatePayload.Segment> segments = BeamUpdatePayload.Segment.of(emitter.trace.segments());
			if (!segments.equals(emitter.synced)) {
				emitter.synced = segments;
				changed.add(new BeamUpdatePayload.Beam(key, segments));
			}
		}
		refreshReceivers();
		broadcast(changed);
	}

	private Spectrum currentEmission(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof LightSource source ? source.emission(level, pos, state) : Spectrum.DARK;
	}

	private BeamTrace traceFrom(Emitter emitter) {
		BlockState state = level.getBlockState(emitter.pos);
		if (!(state.getBlock() instanceof LightSource source)) {
			emitter.emission = Spectrum.DARK;
			return BeamTracer.trace(level, emitter.pos, Octant.NORTH, Spectrum.DARK);
		}
		emitter.emission = source.emission(level, emitter.pos, state);
		return BeamTracer.trace(level, emitter.pos, source.direction(state), emitter.emission);
	}

	private void index(long emitter, BeamTrace trace) {
		trace.cells().forEach(cell -> cellIndex.computeIfAbsent(cell, k -> new LongOpenHashSet()).add(emitter));
		trace.pendingChunks().forEach(chunk -> chunkIndex.computeIfAbsent(chunk, k -> new LongOpenHashSet()).add(emitter));
	}

	private void unindex(long emitter, BeamTrace trace) {
		if (trace == null) {
			return;
		}
		trace.cells().forEach(cell -> detach(cellIndex, cell, emitter));
		trace.pendingChunks().forEach(chunk -> detach(chunkIndex, chunk, emitter));
	}

	private static void detach(Long2ObjectMap<LongSet> index, long key, long emitter) {
		LongSet set = index.get(key);
		if (set != null && set.remove(emitter) && set.isEmpty()) {
			index.remove(key);
		}
	}

	private void refreshReceivers() {
		Long2ObjectMap<Spectrum> input = new Long2ObjectOpenHashMap<>();
		for (Emitter emitter : emitters.values()) {
			if (emitter.trace != null) {
				emitter.trace.hits().long2ObjectEntrySet().forEach(entry -> input.merge(entry.getLongKey(), entry.getValue(), Spectrum::max));
			}
		}
		LongSet positions = new LongOpenHashSet(receiverInput.keySet());
		positions.addAll(input.keySet());
		receiverInput.clear();
		for (long key : positions.toLongArray()) {
			BlockPos pos = BlockPos.of(key);
			if (!level.isLoaded(pos)) {
				continue;
			}
			BlockState state = level.getBlockState(pos);
			Spectrum spectrum = input.get(key);
			if (spectrum != null) {
				receiverInput.put(key, spectrum);
			}
			if (state.getBlock() instanceof BeamReceiver receiver) {
				BlockState next = receiver.receive(state, spectrum == null ? Spectrum.DARK : spectrum);
				if (next != state) {
					level.setBlock(pos, next, Block.UPDATE_ALL);
				}
			}
		}
	}

	private void broadcast(List<BeamUpdatePayload.Beam> changed) {
		if (changed.isEmpty() && removed.isEmpty()) {
			return;
		}
		BeamUpdatePayload payload = new BeamUpdatePayload(false, changed, removed.toLongArray());
		removed.clear();
		for (ServerPlayer player : Platform.players(level)) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	public void sendSnapshot(ServerPlayer player) {
		List<BeamUpdatePayload.Beam> beams = new ArrayList<>();
		for (Long2ObjectMap.Entry<Emitter> entry : emitters.long2ObjectEntrySet()) {
			if (!entry.getValue().synced.isEmpty()) {
				beams.add(new BeamUpdatePayload.Beam(entry.getLongKey(), entry.getValue().synced));
			}
		}
		ServerPlayNetworking.send(player, new BeamUpdatePayload(true, beams, new long[0]));
	}
}
