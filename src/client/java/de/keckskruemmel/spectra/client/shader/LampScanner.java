package de.keckskruemmel.spectra.client.shader;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.block.GrowLampBlock;
import de.keckskruemmel.spectra.block.PhotonLampBlock;
import de.keckskruemmel.spectra.block.QuartzPrismBlock;
import de.keckskruemmel.spectra.client.ClientBeamCache;
import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.network.BeamUpdatePayload.Segment;

/** Finds lit lamps around the player so the beam shader can treat them as coloured light sources. */
public final class LampScanner {
	/** x, y, z of the lamp centre, packed colour, intensity. */
	public record Lamp(double x, double y, double z, int rgb, float intensity) {
	}

	private static final int RADIUS = 14;
	private static final int INTERVAL = 10;
	private static final int GROW_LAMP_COLOR = 0xC480FF;

	private static List<Lamp> lamps = List.of();

	private LampScanner() {
	}

	public static List<Lamp> lamps() {
		return lamps;
	}

	public static void clear() {
		lamps = List.of();
	}

	public static void tick(ClientLevel level, BlockPos center) {
		if (level.getGameTime() % INTERVAL != 0) {
			return;
		}
		List<Lamp> found = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dy = -RADIUS; dy <= RADIUS; dy++) {
				for (int dz = -RADIUS; dz <= RADIUS; dz++) {
					pos.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
					BlockState state = level.getBlockState(pos);
					if (state.getBlock() instanceof PhotonLampBlock && state.getValue(PhotonLampBlock.LEVEL) > 0) {
						found.add(new Lamp(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
								state.getValue(PhotonLampBlock.COLOR).rgb(), state.getValue(PhotonLampBlock.LEVEL) / 15.0F * 2.2F));
					} else if (state.getBlock() instanceof QuartzPrismBlock && ClientConfig.LOOK_RAINBOW.get() > 0.0 && lit(pos)) {
						rainbow(found, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
					} else if (state.getBlock() instanceof GrowLampBlock && state.getValue(GrowLampBlock.LIT)) {
						found.add(new Lamp(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, GROW_LAMP_COLOR, 1.2F));
					}
				}
			}
		}
		lamps = found;
	}

	private static final int[] SPECTRUM = {0xFF3A2A, 0xFFB030, 0x5CFF6A, 0x38B8FF, 0x8A5CFF};

	/** A prism counts as lit while a beam segment starts or ends next to it. */
	private static boolean lit(BlockPos pos) {
		for (List<Segment> beam : ClientBeamCache.beams()) {
			for (Segment s : beam) {
				if (near(s.x1(), s.y1(), s.z1(), pos) || near(s.x2(), s.y2(), s.z2(), pos)) {
					return true;
				}
			}
		}
		return false;
	}

	private static boolean near(double x, double y, double z, BlockPos pos) {
		double dx = x - (pos.getX() + 0.5);
		double dy = y - (pos.getY() + 0.5);
		double dz = z - (pos.getZ() + 0.5);
		return dx * dx + dy * dy + dz * dz < 1.2;
	}

	/** Throws the colours of the spectrum in a fan around the prism, the way a real prism spreads a beam. */
	private static void rainbow(List<Lamp> found, double x, double y, double z) {
		float strength = (float) (double) ClientConfig.LOOK_RAINBOW.get();
		for (int i = 0; i < SPECTRUM.length; i++) {
			double angle = (i - 2) * 0.42 + 0.6;
			found.add(new Lamp(x + Math.cos(angle) * 1.6, y - 0.2, z + Math.sin(angle) * 1.6, SPECTRUM[i], 1.1F * strength));
		}
	}
}
