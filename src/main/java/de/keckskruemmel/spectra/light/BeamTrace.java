package de.keckskruemmel.spectra.light;

import java.util.List;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongSet;

public record BeamTrace(List<BeamSegment> segments, LongSet cells, Long2ObjectMap<Spectrum> hits, LongSet pendingChunks) {
}
