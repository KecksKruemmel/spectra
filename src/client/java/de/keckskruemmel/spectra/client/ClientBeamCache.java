package de.keckskruemmel.spectra.client;

import java.util.Collection;
import java.util.List;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;

import de.keckskruemmel.spectra.client.light.BounceLighting;
import de.keckskruemmel.spectra.client.shader.LampScanner;
import de.keckskruemmel.spectra.network.BeamUpdatePayload;

public final class ClientBeamCache {
	private static final Long2ObjectMap<List<BeamUpdatePayload.Segment>> BEAMS = new Long2ObjectOpenHashMap<>();

	private ClientBeamCache() {
	}

	public static void apply(BeamUpdatePayload payload) {
		if (payload.reset()) {
			clear();
		}
		for (long key : payload.removed()) {
			BEAMS.remove(key);
			BounceLighting.remove(key);
		}
		for (BeamUpdatePayload.Beam beam : payload.beams()) {
			if (beam.segments().isEmpty()) {
				BEAMS.remove(beam.emitter());
				BounceLighting.remove(beam.emitter());
			} else {
				BEAMS.put(beam.emitter(), beam.segments());
				BounceLighting.markDirty(beam.emitter());
			}
		}
	}

	public static void clear() {
		LampScanner.clear();
		BEAMS.clear();
		BounceLighting.clear();
	}

	public static Collection<List<BeamUpdatePayload.Segment>> beams() {
		return BEAMS.values();
	}

	public static LongSet emitters() {
		return BEAMS.keySet();
	}

	public static List<BeamUpdatePayload.Segment> beam(long emitter) {
		return BEAMS.get(emitter);
	}
}
