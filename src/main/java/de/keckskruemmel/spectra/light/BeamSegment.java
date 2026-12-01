package de.keckskruemmel.spectra.light;

import net.minecraft.core.BlockPos;

public record BeamSegment(long origin, Octant direction, int length, Spectrum spectrum, End end, boolean reflected) {
	public enum End {
		CENTER,
		FACE
	}

	public BlockPos cell(int step) {
		return BlockPos.of(origin).offset(direction.dx() * step, 0, direction.dz() * step);
	}

	public boolean covers(BlockPos pos) {
		BlockPos start = BlockPos.of(origin);
		int dx = pos.getX() - start.getX();
		int dz = pos.getZ() - start.getZ();
		if (pos.getY() != start.getY() || (dx == 0 && dz == 0)) {
			return false;
		}
		int step = direction.dx() != 0 ? dx * direction.dx() : dz * direction.dz();
		return step >= 1 && step <= length && dx == direction.dx() * step && dz == direction.dz() * step;
	}

	public float[] endpoints() {
		BlockPos start = BlockPos.of(origin);
		float reach = end == End.FACE ? length - 0.5F : length;
		float x = start.getX() + 0.5F;
		float y = start.getY() + 0.5F;
		float z = start.getZ() + 0.5F;
		return new float[] {x, y, z, x + direction.dx() * reach, y, z + direction.dz() * reach};
	}
}
