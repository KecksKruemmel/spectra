package de.keckskruemmel.spectra.light;

import net.minecraft.core.Direction;

public enum Octant {
	NORTH(0, -1),
	NORTH_EAST(1, -1),
	EAST(1, 0),
	SOUTH_EAST(1, 1),
	SOUTH(0, 1),
	SOUTH_WEST(-1, 1),
	WEST(-1, 0),
	NORTH_WEST(-1, -1);

	private static final Octant[] VALUES = values();

	private final int dx;
	private final int dz;

	Octant(int dx, int dz) {
		this.dx = dx;
		this.dz = dz;
	}

	public int dx() {
		return dx;
	}

	public int dz() {
		return dz;
	}

	/** Positive when the beam travels in the direction of the given facing, negative when it travels against it. */
	public int along(Direction facing) {
		return dx * facing.getStepX() + dz * facing.getStepZ();
	}

	public boolean diagonal() {
		return dx != 0 && dz != 0;
	}

	public Octant rotate(int steps) {
		return VALUES[Math.floorMod(ordinal() + steps, 8)];
	}

	public Octant reflect(int normal) {
		return VALUES[Math.floorMod(2 * (normal + 2) - ordinal(), 8)];
	}

	public static Octant byIndex(int index) {
		return VALUES[Math.floorMod(index, 8)];
	}

	public static Octant of(Direction direction) {
		return switch (direction) {
			case EAST -> EAST;
			case SOUTH -> SOUTH;
			case WEST -> WEST;
			default -> NORTH;
		};
	}
}
