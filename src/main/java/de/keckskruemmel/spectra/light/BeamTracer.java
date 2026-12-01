package de.keckskruemmel.spectra.light;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.compat.Platform;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.registry.SpectraTags;

public final class BeamTracer {

	public enum Medium {
		PASS,
		OPTICAL,
		STOP
	}

	private record Ray(BlockPos origin, Octant direction, Spectrum spectrum, int travelled, boolean reflected) {
	}

	private record Visit(long pos, Octant direction) {
	}

	private BeamTracer() {
	}

	public static Medium classify(BlockGetter level, BlockPos pos, BlockState state) {
		if (state.getBlock() instanceof OpticalBlock) {
			return Medium.OPTICAL;
		}
		return passes(level, pos, state) ? Medium.PASS : Medium.STOP;
	}

	public static boolean passes(BlockGetter level, BlockPos pos, BlockState state) {
		if (state.isAir() || state.is(SpectraTags.BEAM_TRANSPARENT)) {
			return true;
		}
		if (state.is(BlockTags.ICE) || state.is(BlockTags.SNOW) || state.is(SpectraTags.BEAM_OPAQUE)) {
			return false;
		}
		return state.getCollisionShape(level, pos).isEmpty();
	}

	public static BeamTrace trace(ServerLevel level, BlockPos emitter, Octant direction, Spectrum spectrum) {
		int maxSegments = SpectraConfig.MAX_SEGMENTS.get();
		int maxSteps = SpectraConfig.MAX_LENGTH.get();
		int falloff = SpectraConfig.FALLOFF_DISTANCE.get();
		List<BeamSegment> segments = new ArrayList<>();
		LongSet cells = new LongOpenHashSet();
		Long2ObjectMap<Spectrum> hits = new Long2ObjectOpenHashMap<>();
		LongSet pending = new LongOpenHashSet();
		Set<Visit> visited = new HashSet<>();
		ArrayDeque<Ray> queue = new ArrayDeque<>();
		cells.add(emitter.asLong());
		if (!spectrum.isDark()) {
			queue.add(new Ray(emitter.immutable(), direction, spectrum, 0, false));
		}
		while (!queue.isEmpty() && segments.size() < maxSegments) {
			Ray ray = queue.poll();
			Octant dir = ray.direction();
			long origin = ray.origin().asLong();
			Spectrum current = ray.spectrum();
			int travelled = ray.travelled();
			BlockPos.MutableBlockPos cursor = ray.origin().mutable();
			for (int step = 1; ; step++) {
				cursor.move(dir.dx(), 0, dir.dz());
				travelled++;
				if (travelled % falloff == 0) {
					current = current.attenuate(1);
				}
				if (current.isDark() || step > maxSteps) {
					addOpen(segments, origin, dir, step - 1, ray);
					break;
				}
				if (!level.isLoaded(cursor)) {
					pending.add(Platform.chunkKey(cursor));
					addOpen(segments, origin, dir, step - 1, ray);
					break;
				}
				long key = cursor.asLong();
				cells.add(key);
				BlockState state = level.getBlockState(cursor);
				if (state.getBlock() instanceof OpticalBlock optical) {
					segments.add(new BeamSegment(origin, dir, step, ray.spectrum(), BeamSegment.End.CENTER, ray.reflected()));
					if (!visited.add(new Visit(key, dir))) {
						break;
					}
					BlockPos hit = cursor.immutable();
					int distance = travelled;
					optical.interact(state, dir, current, new BeamSink() {
						@Override
						public void emit(Octant out, Spectrum light, boolean collimate) {
							if (!light.isDark()) {
								queue.add(new Ray(hit, out, light, collimate ? 0 : distance, true));
							}
						}

						@Override
						public void absorb(Spectrum light) {
							hits.merge(key, light, Spectrum::max);
						}
					});
					break;
				}
				if (passes(level, cursor, state)) {
					continue;
				}
				hits.merge(key, current, Spectrum::max);
				segments.add(new BeamSegment(origin, dir, step, ray.spectrum(), BeamSegment.End.FACE, ray.reflected()));
				break;
			}
		}
		return new BeamTrace(List.copyOf(segments), cells, hits, pending);
	}

	private static void addOpen(List<BeamSegment> segments, long origin, Octant dir, int length, Ray ray) {
		if (length > 0) {
			segments.add(new BeamSegment(origin, dir, length, ray.spectrum(), BeamSegment.End.CENTER, ray.reflected()));
		}
	}
}
