package de.keckskruemmel.spectra.client;

import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
//#if modern
import net.minecraft.client.renderer.state.level.CameraRenderState;
//#endif
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

//#if modern
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
//#else
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//#endif

import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.light.BounceLighting;
import de.keckskruemmel.spectra.client.shader.BeamShader;
import de.keckskruemmel.spectra.client.shader.LampScanner;
import de.keckskruemmel.spectra.network.BeamUpdatePayload.Segment;

public final class BeamRenderer {
	private static final float GLOW_RATIO = 3.0F;
	private static final float HAZE_RATIO = 7.0F;
	private static final float TONE_CURVE = 1.3F;

	private BeamRenderer() {
	}

	public static void register() {
		//#if modern
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			CameraRenderState state = context.levelState().cameraRenderState;
			BeamShader.frame(Minecraft.getInstance(), state.projectionMatrix, state.viewRotationMatrix, state.pos);
			if (!anythingToDraw()) {
				return;
			}
			Vec3 camera = context.levelState().cameraRenderState.pos;
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(),
					(pose, buffer) -> draw(pose.pose(), buffer, camera));
		});
		//#else
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
			Minecraft client = Minecraft.getInstance();
			Camera view = client.gameRenderer.getMainCamera();
			float fov = client.gameRenderer.getFov(view, client.getDeltaTracker().getGameTimeDeltaPartialTick(true), true);
			BeamShader.frame(client, client.gameRenderer.getProjectionMatrix(fov), BeamShader.viewRotation(view.rotation()),
					context.worldState().cameraRenderState.pos);
			if (!anythingToDraw()) {
				return;
			}
			Vec3 camera = context.worldState().cameraRenderState.pos;
			PoseStack matrices = context.matrices();
			matrices.pushPose();
			draw(matrices.last().pose(), context.consumers().getBuffer(RenderTypes.lightning()), camera);
			matrices.popPose();
		});
		//#endif
	}

	private static boolean anythingToDraw() {
		return !ClientBeamCache.beams().isEmpty() && (ClientConfig.BEAMS.get() || !BounceLighting.layers().isEmpty());
	}

	private static void draw(Matrix4f base, VertexConsumer buffer, Vec3 camera) {
		Matrix4f pose = new Matrix4f(base).translate((float) -camera.x, (float) -camera.y, (float) -camera.z);
		if (ClientConfig.BEAMS.get()) {
			drawBeams(pose, buffer, camera);
		}
		drawBounce(pose, buffer, camera);
	}

	private static void drawBeams(Matrix4f pose, VertexConsumer buffer, Vec3 camera) {
		double reach = ClientConfig.BEAM_DISTANCE.get();
		double reachSq = reach * reach;
		float pulse = ClientConfig.PULSE.get() ? 0.85F + 0.15F * (float) Math.sin((System.currentTimeMillis() % 6283L) / 250.0) : 1.0F;
		float brightness = ClientConfig.BEAM_BRIGHTNESS.getF();
		float core = ClientConfig.CORE_WIDTH.getF();
		float haze = ClientConfig.HAZE.getF();
		boolean glow = ClientConfig.GLOW.get();
		for (List<Segment> beam : ClientBeamCache.beams()) {
			for (Segment segment : beam) {
				if (distanceSq(segment, camera.x, camera.y, camera.z) > reachSq) {
					continue;
				}
				float over = Math.max(0, segment.intensity() - 15) / 9.0F;
				float strength = (0.35F + 0.65F * Math.min(segment.intensity(), 15) / 15.0F + over * 0.5F) * brightness;
				float width = core * (1.0F + over * 1.5F);
				layer(buffer, pose, segment, width, argb(Math.min(1.0F, strength * 0.9F), lighten(segment.color(), 0.6F)));
				if (glow) {
					layer(buffer, pose, segment, width * GLOW_RATIO, argb(strength * 0.32F * pulse, segment.color()));
					if (haze > 0.0F) {
						layer(buffer, pose, segment, width * HAZE_RATIO, argb(strength * 0.1F * haze, segment.color()));
					}
				}
			}
		}
	}

	private static void drawBounce(Matrix4f pose, VertexConsumer buffer, Vec3 camera) {
		if (BeamShader.isActive() || BounceLighting.layers().isEmpty()) {
			return;
		}
		double reach = ClientConfig.BOUNCE_DISTANCE.get();
		double reachSq = reach * reach;
		float gain = ClientConfig.BOUNCE_INTENSITY.getF();
		float step = 1.0F / BounceLighting.SUBDIVISIONS;
		double eps = BounceLighting.surfaceOffset();
		for (Map<BounceLighting.Cell, float[]> layer : BounceLighting.layers()) {
			for (Map.Entry<BounceLighting.Cell, float[]> entry : layer.entrySet()) {
				BounceLighting.Cell cell = entry.getKey();
				BlockPos pos = BlockPos.of(cell.block());
				double dx = pos.getX() + 0.5 - camera.x;
				double dy = pos.getY() + 0.5 - camera.y;
				double dz = pos.getZ() + 0.5 - camera.z;
				if (dx * dx + dy * dy + dz * dz > reachSq) {
					continue;
				}
				float[] light = entry.getValue();
				float peak = Math.max(light[0], Math.max(light[1], light[2]));
				if (peak < 0.01F) {
					continue;
				}
				float alpha = (1.0F - (float) Math.exp(-peak * TONE_CURVE * gain)) * 0.8F;
				int color = (int) (light[0] / peak * 255) << 16 | (int) (light[1] / peak * 255) << 8 | (int) (light[2] / peak * 255);
				plane(buffer, pose, pos, BounceLighting.face(cell.face()), cell.u() * step, cell.v() * step, step, eps, argb(alpha, color));
			}
		}
	}

	private static void plane(VertexConsumer buffer, Matrix4f pose, BlockPos pos, Direction face, float u, float v, float size, double eps, int color) {
		float x = pos.getX();
		float y = pos.getY();
		float z = pos.getZ();
		float o = (float) eps;
		switch (face.getAxis()) {
			case Y -> {
				float h = y + (face == Direction.UP ? 1.0F + o : -o);
				quad(buffer, pose, color, x + u, h, z + v, x + u + size, h, z + v, x + u + size, h, z + v + size, x + u, h, z + v + size);
			}
			case X -> {
				float w = x + (face == Direction.EAST ? 1.0F + o : -o);
				quad(buffer, pose, color, w, y + v, z + u, w, y + v, z + u + size, w, y + v + size, z + u + size, w, y + v + size, z + u);
			}
			default -> {
				float d = z + (face == Direction.SOUTH ? 1.0F + o : -o);
				quad(buffer, pose, color, x + u, y + v, d, x + u + size, y + v, d, x + u + size, y + v + size, d, x + u, y + v + size, d);
			}
		}
	}

	public static void tickParticles(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null || client.player == null || client.isPaused()) {
			return;
		}
		BounceLighting.tick(level);
		LampScanner.tick(level, client.player.blockPosition());
		if (!ClientConfig.PARTICLES.get() || level.getGameTime() % ClientConfig.PARTICLE_INTERVAL.get() != 0) {
			return;
		}
		double reach = ClientConfig.PARTICLE_DISTANCE.get();
		Vec3 eye = client.player.position();
		RandomSource random = level.getRandom();
		for (List<Segment> beam : ClientBeamCache.beams()) {
			for (Segment segment : beam) {
				if (!segment.reflected() || eye.distanceToSqr(segment.x1(), segment.y1(), segment.z1()) > reach * reach) {
					continue;
				}
				DustParticleOptions dust = new DustParticleOptions(lighten(segment.color(), 0.3F), 0.45F);
				level.addParticle(dust,
						segment.x1() + (random.nextFloat() - 0.5F) * 0.3F,
						segment.y1() + (random.nextFloat() - 0.5F) * 0.3F,
						segment.z1() + (random.nextFloat() - 0.5F) * 0.3F,
						0.0, 0.01, 0.0);
			}
		}
	}

	private static void layer(VertexConsumer buffer, Matrix4f pose, Segment s, float width, int color) {
		float dx = s.x2() - s.x1();
		float dz = s.z2() - s.z1();
		float length = (float) Math.sqrt(dx * dx + dz * dz);
		if (length < 1.0E-4F) {
			return;
		}
		float px = -dz / length * width;
		float pz = dx / length * width;
		quad(buffer, pose, color,
				s.x1() - px, s.y1(), s.z1() - pz,
				s.x1() + px, s.y1(), s.z1() + pz,
				s.x2() + px, s.y2(), s.z2() + pz,
				s.x2() - px, s.y2(), s.z2() - pz);
		quad(buffer, pose, color,
				s.x1(), s.y1() - width, s.z1(),
				s.x1(), s.y1() + width, s.z1(),
				s.x2(), s.y2() + width, s.z2(),
				s.x2(), s.y2() - width, s.z2());
	}

	private static void quad(VertexConsumer buffer, Matrix4f pose, int color,
			float ax, float ay, float az, float bx, float by, float bz,
			float cx, float cy, float cz, float dx, float dy, float dz) {
		buffer.addVertex(pose, ax, ay, az).setColor(color);
		buffer.addVertex(pose, bx, by, bz).setColor(color);
		buffer.addVertex(pose, cx, cy, cz).setColor(color);
		buffer.addVertex(pose, dx, dy, dz).setColor(color);
		buffer.addVertex(pose, dx, dy, dz).setColor(color);
		buffer.addVertex(pose, cx, cy, cz).setColor(color);
		buffer.addVertex(pose, bx, by, bz).setColor(color);
		buffer.addVertex(pose, ax, ay, az).setColor(color);
	}

	private static double distanceSq(Segment s, double x, double y, double z) {
		double dx = s.x2() - s.x1();
		double dz = s.z2() - s.z1();
		double lengthSq = dx * dx + dz * dz;
		double t = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - s.x1()) * dx + (z - s.z1()) * dz) / lengthSq));
		double ox = x - (s.x1() + t * dx);
		double oy = y - s.y1();
		double oz = z - (s.z1() + t * dz);
		return ox * ox + oy * oy + oz * oz;
	}

	private static int lighten(int rgb, float amount) {
		int r = rgb >> 16 & 0xFF;
		int g = rgb >> 8 & 0xFF;
		int b = rgb & 0xFF;
		r += (int) ((255 - r) * amount);
		g += (int) ((255 - g) * amount);
		b += (int) ((255 - b) * amount);
		return r << 16 | g << 8 | b;
	}

	private static int argb(float alpha, int rgb) {
		int a = Math.max(0, Math.min(255, (int) (alpha * 255)));
		return a << 24 | rgb & 0xFFFFFF;
	}
}
