package de.keckskruemmel.spectra.client.light;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.client.ClientBeamCache;
import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.shader.BeamShader;
import de.keckskruemmel.spectra.network.BeamUpdatePayload.Segment;
import de.keckskruemmel.spectra.registry.SpectraTags;

/**
 * Works out where the light of the beams ends up after it hits the world.
 *
 * A beam that stops on a surface turns that spot into a small light source facing away from the wall. Every
 * exposed block face inside the gather radius that the spot can see receives light by the usual cosine and
 * distance rules, tinted by the colour of the face it lands on. The brightest of those faces then act as light
 * sources for the next bounce. Beams also spill a little light onto walls right next to them.
 *
 * Results are stored per surface cell and drawn by {@link de.keckskruemmel.spectra.client.BeamRenderer}.
 */
public final class BounceLighting {
	public static final int SUBDIVISIONS = 8;
	private static final long BUDGET_NANOS = 2_000_000L;
	private static final int REFRESH_INTERVAL = 100;
	private static final int SECONDARY_EMITTERS = 14;
	private static final int SPILL_SAMPLES = 36;
	private static final float SOURCE_GAIN = 2.2F;
	private static final float FALLOFF = 0.16F;
	private static final double SURFACE_OFFSET = 0.002;
	private static final Direction[] FACES = Direction.values();

	public record Cell(long block, int face, int u, int v) {
	}

	private record Emitter(double x, double y, double z, Direction normal, float[] energy) {
	}

	private record Hit(BlockPos pos, Direction face, double x, double y, double z) {
	}

	private static final Long2ObjectMap<Map<Cell, float[]>> LIGHT = new Long2ObjectOpenHashMap<>();
	private static final LongSet DIRTY = new LongOpenHashSet();
	private static int ticks;

	private BounceLighting() {
	}

	public static void markDirty(long emitter) {
		DIRTY.add(emitter);
	}

	public static void remove(long emitter) {
		DIRTY.remove(emitter);
		LIGHT.remove(emitter);
	}

	public static void clear() {
		DIRTY.clear();
		LIGHT.clear();
		ticks = 0;
	}

	public static Collection<Map<Cell, float[]>> layers() {
		return LIGHT.values();
	}

	public static Direction face(int ordinal) {
		return FACES[ordinal];
	}

	public static double surfaceOffset() {
		return SURFACE_OFFSET;
	}

	public static void tick(ClientLevel level) {
		BounceSettings settings = BounceSettings.current();
		if (BeamShader.isActive() || !settings.enabled() || ClientConfig.BOUNCE_INTENSITY.get() <= 0.0) {
			if (!LIGHT.isEmpty()) {
				LIGHT.clear();
			}
			return;
		}
		if (++ticks % REFRESH_INTERVAL == 0) {
			ClientBeamCache.emitters().forEach(DIRTY::add);
		}
		long deadline = System.nanoTime() + BUDGET_NANOS;
		for (long emitter : new LongArrayList(DIRTY)) {
			if (System.nanoTime() > deadline) {
				break;
			}
			DIRTY.remove(emitter);
			List<Segment> beam = ClientBeamCache.beam(emitter);
			if (beam == null) {
				LIGHT.remove(emitter);
			} else {
				LIGHT.put(emitter, compute(level, beam, settings));
			}
		}
	}

	private static Map<Cell, float[]> compute(ClientLevel level, List<Segment> beam, BounceSettings settings) {
		Map<Cell, float[]> cells = new HashMap<>();
		int budget = Math.max(256, ClientConfig.BOUNCE_MAX_CELLS.get() / Math.max(1, ClientBeamCache.emitters().size()));
		boolean bleed = ClientConfig.BOUNCE_COLOR_BLEED.get();
		List<Emitter> next = new ArrayList<>();
		int spillBudget = SPILL_SAMPLES;
		for (Segment segment : beam) {
			float scale = segment.intensity() / 15.0F * SOURCE_GAIN;
			float[] tint = rgb(segment.color());
			float[] energy = {tint[0] * scale, tint[1] * scale, tint[2] * scale};
			float dx = segment.x2() - segment.x1();
			float dz = segment.z2() - segment.z1();
			float length = (float) Math.sqrt(dx * dx + dz * dz);
			if (segment.hitsFace() && length > 0.01F) {
				Direction normal = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.WEST : Direction.EAST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
				BlockPos wall = BlockPos.containing(segment.x2() - normal.getStepX() * 0.01, segment.y2(), segment.z2() - normal.getStepZ() * 0.01);
				glow(cells, budget, wall, normal, segment.x2(), segment.y2(), segment.z2(), tinted(energy, albedo(level, wall, bleed)));
				Emitter spot = new Emitter(segment.x2() + normal.getStepX() * 0.12, segment.y2(), segment.z2() + normal.getStepZ() * 0.12, normal, energy);
				gather(level, cells, budget, bleed, spot, settings.radius(), next);
			}
			if (settings.spill() && spillBudget > 0 && length > 1.0F) {
				int samples = Math.min(spillBudget, Math.max(1, (int) (length / 3.0F)));
				spillBudget -= samples;
				float[] faint = scaled(energy, 0.12F);
				for (int i = 0; i < samples; i++) {
					float t = (i + 0.5F) / samples;
					Emitter point = new Emitter(segment.x1() + dx * t, segment.y1(), segment.z1() + (segment.z2() - segment.z1()) * t, null, faint);
					gather(level, cells, budget, bleed, point, Math.min(5, settings.radius()), null);
				}
			}
		}
		for (int pass = 1; pass < settings.bounces() && !next.isEmpty(); pass++) {
			next.sort(Comparator.comparingDouble((Emitter e) -> -peak(e.energy())));
			List<Emitter> sources = new ArrayList<>(next.subList(0, Math.min(SECONDARY_EMITTERS, next.size())));
			next.clear();
			for (Emitter source : sources) {
				gather(level, cells, budget, bleed, source, Math.max(4, settings.radius() * 3 / 4), pass + 1 < settings.bounces() ? next : null);
			}
		}
		return cells;
	}

	private static void glow(Map<Cell, float[]> cells, int budget, BlockPos wall, Direction face, double x, double y, double z, float[] energy) {
		double[] spot = faceCoordinates(face, x, y, z);
		double sigma = 0.42;
		for (int u = 0; u < SUBDIVISIONS; u++) {
			for (int v = 0; v < SUBDIVISIONS; v++) {
				double du = (u + 0.5) / SUBDIVISIONS - spot[0];
				double dv = (v + 0.5) / SUBDIVISIONS - spot[1];
				float weight = (float) Math.exp(-(du * du + dv * dv) / (2 * sigma * sigma)) * 0.4F;
				add(cells, budget, new Cell(wall.asLong(), face.ordinal(), u, v), scaled(energy, weight));
			}
		}
	}

	private static void gather(ClientLevel level, Map<Cell, float[]> cells, int budget, boolean bleed, Emitter source, int radius, List<Emitter> collect) {
		BlockPos origin = BlockPos.containing(source.x(), source.y(), source.z());
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();
		int radiusSq = radius * radius;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (dx * dx + dy * dy + dz * dz > radiusSq) {
						continue;
					}
					pos.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
					if (!blocks(level, pos)) {
						continue;
					}
					for (Direction face : FACES) {
						beside.set(pos).move(face);
						if (blocks(level, beside)) {
							continue;
						}
						lightFace(level, cells, budget, bleed, source, pos.immutable(), face, radius, collect);
					}
				}
			}
		}
	}

	private static void lightFace(ClientLevel level, Map<Cell, float[]> cells, int budget, boolean bleed, Emitter source, BlockPos pos, Direction face,
			int radius, List<Emitter> collect) {
		double cx = pos.getX() + 0.5 + face.getStepX() * 0.5;
		double cy = pos.getY() + 0.5 + face.getStepY() * 0.5;
		double cz = pos.getZ() + 0.5 + face.getStepZ() * 0.5;
		double lx = cx - source.x();
		double ly = cy - source.y();
		double lz = cz - source.z();
		double distance = Math.sqrt(lx * lx + ly * ly + lz * lz);
		if (distance > radius + 0.9 || distance < 0.05) {
			return;
		}
		double toFace = -(lx * face.getStepX() + ly * face.getStepY() + lz * face.getStepZ()) / distance;
		if (toFace <= 0.02) {
			return;
		}
		double fromSourceCos = 1.0;
		if (source.normal() != null) {
			fromSourceCos = (lx * source.normal().getStepX() + ly * source.normal().getStepY() + lz * source.normal().getStepZ()) / distance;
			if (fromSourceCos <= 0.02) {
				return;
			}
		}
		if (!sees(level, source, cx, cy, cz, pos)) {
			return;
		}
		float[] tintedEnergy = tinted(source.energy(), albedo(level, pos, bleed));
		for (int u = 0; u < SUBDIVISIONS; u++) {
			for (int v = 0; v < SUBDIVISIONS; v++) {
				double[] point = cellCenter(pos, face, u, v);
				double px = point[0] - source.x();
				double py = point[1] - source.y();
				double pz = point[2] - source.z();
				double d = Math.sqrt(px * px + py * py + pz * pz);
				double cosFace = Math.max(0.0, -(px * face.getStepX() + py * face.getStepY() + pz * face.getStepZ()) / d);
				float irradiance = (float) (cosFace * fromSourceCos / (1.0 + FALLOFF * d * d));
				if (irradiance > 0.002F) {
					add(cells, budget, new Cell(pos.asLong(), face.ordinal(), u, v), scaled(tintedEnergy, irradiance));
				}
			}
		}
		if (collect != null) {
			float centre = (float) (toFace * fromSourceCos / (1.0 + FALLOFF * distance * distance)) * 0.55F;
			Emitter relay = new Emitter(cx + face.getStepX() * 0.12, cy + face.getStepY() * 0.12, cz + face.getStepZ() * 0.12, face, scaled(tintedEnergy, centre));
			if (peak(relay.energy()) > 0.04F) {
				collect.add(relay);
			}
		}
	}

	private static boolean sees(ClientLevel level, Emitter source, double tx, double ty, double tz, BlockPos target) {
		double dx = tx - source.x();
		double dy = ty - source.y();
		double dz = tz - source.z();
		double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
		Hit hit = cast(level, source.x(), source.y(), source.z(), dx / length, dy / length, dz / length, length + 1.5);
		return hit != null && hit.pos().equals(target);
	}

	private static Hit cast(ClientLevel level, double ox, double oy, double oz, double dx, double dy, double dz, double range) {
		int bx = (int) Math.floor(ox);
		int by = (int) Math.floor(oy);
		int bz = (int) Math.floor(oz);
		int stepX = dx > 0 ? 1 : -1;
		int stepY = dy > 0 ? 1 : -1;
		int stepZ = dz > 0 ? 1 : -1;
		double tDeltaX = dx == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dx);
		double tDeltaY = dy == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dy);
		double tDeltaZ = dz == 0 ? Double.MAX_VALUE : Math.abs(1.0 / dz);
		double tMaxX = dx == 0 ? Double.MAX_VALUE : (dx > 0 ? bx + 1 - ox : ox - bx) * tDeltaX;
		double tMaxY = dy == 0 ? Double.MAX_VALUE : (dy > 0 ? by + 1 - oy : oy - by) * tDeltaY;
		double tMaxZ = dz == 0 ? Double.MAX_VALUE : (dz > 0 ? bz + 1 - oz : oz - bz) * tDeltaZ;
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		double travelled = 0;
		while (travelled <= range) {
			Direction entered;
			if (tMaxX < tMaxY && tMaxX < tMaxZ) {
				bx += stepX;
				travelled = tMaxX;
				tMaxX += tDeltaX;
				entered = stepX > 0 ? Direction.WEST : Direction.EAST;
			} else if (tMaxY < tMaxZ) {
				by += stepY;
				travelled = tMaxY;
				tMaxY += tDeltaY;
				entered = stepY > 0 ? Direction.DOWN : Direction.UP;
			} else {
				bz += stepZ;
				travelled = tMaxZ;
				tMaxZ += tDeltaZ;
				entered = stepZ > 0 ? Direction.NORTH : Direction.SOUTH;
			}
			cursor.set(bx, by, bz);
			if (blocks(level, cursor)) {
				return new Hit(cursor.immutable(), entered, ox + dx * travelled, oy + dy * travelled, oz + dz * travelled);
			}
		}
		return null;
	}

	private static boolean blocks(ClientLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return !state.isAir() && !state.is(SpectraTags.BEAM_TRANSPARENT) && state.isCollisionShapeFullBlock(level, pos);
	}

	private static float[] albedo(ClientLevel level, BlockPos pos, boolean bleed) {
		if (!bleed) {
			return new float[] {0.6F, 0.6F, 0.6F};
		}
		float[] base = rgb(level.getBlockState(pos).getMapColor(level, pos).col);
		return new float[] {0.2F + base[0] * 0.75F, 0.2F + base[1] * 0.75F, 0.2F + base[2] * 0.75F};
	}

	private static void add(Map<Cell, float[]> cells, int budget, Cell key, float[] energy) {
		float[] stored = cells.get(key);
		if (stored == null) {
			if (cells.size() >= budget) {
				return;
			}
			stored = new float[3];
			cells.put(key, stored);
		}
		stored[0] += energy[0];
		stored[1] += energy[1];
		stored[2] += energy[2];
	}

	private static double[] faceCoordinates(Direction face, double x, double y, double z) {
		return switch (face.getAxis()) {
			case Y -> new double[] {x - Math.floor(x), z - Math.floor(z)};
			case X -> new double[] {z - Math.floor(z), y - Math.floor(y)};
			default -> new double[] {x - Math.floor(x), y - Math.floor(y)};
		};
	}

	private static double[] cellCenter(BlockPos pos, Direction face, int u, int v) {
		double a = (u + 0.5) / SUBDIVISIONS;
		double b = (v + 0.5) / SUBDIVISIONS;
		return switch (face.getAxis()) {
			case Y -> new double[] {pos.getX() + a, pos.getY() + (face == Direction.UP ? 1.0 : 0.0), pos.getZ() + b};
			case X -> new double[] {pos.getX() + (face == Direction.EAST ? 1.0 : 0.0), pos.getY() + b, pos.getZ() + a};
			default -> new double[] {pos.getX() + a, pos.getY() + b, pos.getZ() + (face == Direction.SOUTH ? 1.0 : 0.0)};
		};
	}

	private static float peak(float[] energy) {
		return Math.max(energy[0], Math.max(energy[1], energy[2]));
	}

	private static float[] tinted(float[] energy, float[] albedo) {
		return new float[] {energy[0] * albedo[0], energy[1] * albedo[1], energy[2] * albedo[2]};
	}

	private static float[] scaled(float[] energy, float factor) {
		return new float[] {energy[0] * factor, energy[1] * factor, energy[2] * factor};
	}

	private static float[] rgb(int color) {
		return new float[] {(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
	}
}
