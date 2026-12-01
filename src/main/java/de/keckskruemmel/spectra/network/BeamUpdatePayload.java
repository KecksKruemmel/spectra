package de.keckskruemmel.spectra.network;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.light.BeamSegment;

public record BeamUpdatePayload(boolean reset, List<Beam> beams, long[] removed) implements CustomPacketPayload {
	public static final Type<BeamUpdatePayload> TYPE = new Type<>(Spectra.id("beam_update"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BeamUpdatePayload> CODEC = StreamCodec.of(BeamUpdatePayload::write, BeamUpdatePayload::read);

	public record Beam(long emitter, List<Segment> segments) {
	}

	public record Segment(float x1, float y1, float z1, float x2, float y2, float z2, int color, int intensity, boolean reflected, boolean hitsFace) {
		public static List<Segment> of(List<BeamSegment> segments) {
			List<Segment> result = new ArrayList<>(segments.size());
			for (BeamSegment segment : segments) {
				float[] p = segment.endpoints();
				result.add(new Segment(p[0], p[1], p[2], p[3], p[4], p[5], segment.spectrum().color(), segment.spectrum().peak(), segment.reflected(), segment.end() == BeamSegment.End.FACE));
			}
			return List.copyOf(result);
		}
	}

	private static void write(RegistryFriendlyByteBuf buf, BeamUpdatePayload payload) {
		buf.writeBoolean(payload.reset);
		buf.writeVarInt(payload.beams.size());
		for (Beam beam : payload.beams) {
			buf.writeLong(beam.emitter);
			buf.writeVarInt(beam.segments.size());
			for (Segment s : beam.segments) {
				buf.writeFloat(s.x1);
				buf.writeFloat(s.y1);
				buf.writeFloat(s.z1);
				buf.writeFloat(s.x2);
				buf.writeFloat(s.y2);
				buf.writeFloat(s.z2);
				buf.writeInt(s.color);
				buf.writeByte(s.intensity);
				buf.writeBoolean(s.reflected);
				buf.writeBoolean(s.hitsFace);
			}
		}
		buf.writeVarInt(payload.removed.length);
		for (long key : payload.removed) {
			buf.writeLong(key);
		}
	}

	private static BeamUpdatePayload read(RegistryFriendlyByteBuf buf) {
		boolean reset = buf.readBoolean();
		int beamCount = buf.readVarInt();
		List<Beam> beams = new ArrayList<>(beamCount);
		for (int i = 0; i < beamCount; i++) {
			long emitter = buf.readLong();
			int segmentCount = buf.readVarInt();
			List<Segment> segments = new ArrayList<>(segmentCount);
			for (int j = 0; j < segmentCount; j++) {
				segments.add(new Segment(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
						buf.readInt(), buf.readByte(), buf.readBoolean(), buf.readBoolean()));
			}
			beams.add(new Beam(emitter, segments));
		}
		long[] removed = new long[buf.readVarInt()];
		for (int i = 0; i < removed.length; i++) {
			removed[i] = buf.readLong();
		}
		return new BeamUpdatePayload(reset, beams, removed);
	}

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
