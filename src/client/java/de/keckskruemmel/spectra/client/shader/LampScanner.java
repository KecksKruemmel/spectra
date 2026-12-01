package de.keckskruemmel.spectra.client.shader;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.block.GrowLampBlock;
import de.keckskruemmel.spectra.block.PhotonLampBlock;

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
					} else if (state.getBlock() instanceof GrowLampBlock && state.getValue(GrowLampBlock.LIT)) {
						found.add(new Lamp(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, GROW_LAMP_COLOR, 1.2F));
					}
				}
			}
		}
		lamps = found;
	}
}
