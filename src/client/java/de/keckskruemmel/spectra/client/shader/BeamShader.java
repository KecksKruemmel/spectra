package de.keckskruemmel.spectra.client.shader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.systems.RenderSystem;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
//#if mc>=26.3
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//#else
import com.mojang.blaze3d.buffers.GpuBuffer;
//#endif

import de.keckskruemmel.spectra.Spectra;
import de.keckskruemmel.spectra.client.ClientBeamCache;
import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.network.BeamUpdatePayload.Segment;

/**
 * Drives the post effect in assets/spectra/post_effect/beam_light.json.
 *
 * The effect is a normal vanilla post chain. Vanilla only fills its uniform blocks once, when the chain is loaded,
 * so every frame this class packs the camera matrices and the nearby beams into a fresh buffer and swaps it into
 * the pass under the name the shader expects.
 */
public final class BeamShader {
	public static final Identifier EFFECT = Spectra.id("beam_light");
	private static final String BLOCK = "BeamConfig";
	private static final int MAX_SPOTS = 16;
	private static final int MAX_SEGMENTS = 24;
	private static final int BUFFER_SIZE = 4 * 64 + 2 * 16 + 3 * MAX_SPOTS * 16 + 3 * MAX_SEGMENTS * 16 + 32 + 80 + 96;

	private static GpuBuffer current;
	private static boolean failed;
	private static int missingFrames;
	private static boolean active;
	private static Matrix4f previousViewProjection;
	private static Vec3 previousCamera;

	private record Quality(int bounceRays, int bounceSteps, int shadowSteps, float range, int giRays, int giSteps, float giRange) {
	}

	private BeamShader() {
	}

	public static boolean isActive() {
		return active;
	}

	/** Called once per frame from the world render event with the matrices of the camera that draws the level. */
	public static void frame(Minecraft client, Matrix4f projection, Matrix4f viewRotation, Vec3 camera) {
		if (!wanted()) {
			release(client);
			return;
		}
		PostChain chain = client.getShaderManager().getPostChain(EFFECT, LevelTargetBundle.MAIN_TARGETS);
		if (chain == null) {
			if (++missingFrames > 120) {
				failed = true;
				Spectra.LOGGER.warn("Beam shader did not load, falling back to the overlay lighting");
				release(client);
			}
			return;
		}
		missingFrames = 0;
		GpuBuffer buffer = pack(projection, viewRotation, camera);
		for (PostPass pass : chain.passes) {
			Map<String, GpuBuffer> uniforms = pass.customUniforms;
			if (uniforms.containsKey(BLOCK)) {
				uniforms.put(BLOCK, buffer);
			}
		}
		if (current != null) {
			current.close();
		}
		current = buffer;
		active = true;
	}

	public static void reset() {
		current = null;
		active = false;
		missingFrames = 0;
	}

	private static boolean sceneEffects() {
		return ClientConfig.SHADER_GI.get() > 0.0 || ClientConfig.SHADER_AO.get() > 0.0 || ClientConfig.SHADER_BLOOM.get() > 0.0 || ClientConfig.SHADER_GRADE.get() > 0.0;
	}

	/** 0 no Iris installed, 1 Iris without a shader pack, 2 a shader pack is running. */
	public static int packStatus() {
		try {
			Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
			Object instance = api.getMethod("getInstance").invoke(null);
			return (boolean) api.getMethod("isShaderPackInUse").invoke(instance) ? 2 : 1;
		} catch (ReflectiveOperationException | LinkageError e) {
			return 0;
		}
	}

	/**
	 * A running shader pack takes over the frame, and in testing the post chain only half applied next to it. So while a
	 * pack is on the effect stays off unless shader.runWithIris is switched on. Iris without a pack changes nothing.
	 */
	private static boolean shaderPackActive() {
		return !ClientConfig.SHADER_WITH_IRIS.get() && packStatus() == 2;
	}

	public static boolean wanted() {
		return ClientConfig.SHADER.get() && !failed && !shaderPackActive() && (!ClientBeamCache.beams().isEmpty() || !LampScanner.lamps().isEmpty() || sceneEffects());
	}

	//#if mc<26.3
	/**
	 * Before 26.3 vanilla clears the depth buffer for the hand before it runs post effects, so the chain would see no
	 * depth at all. It is run here instead, straight after the world has been drawn.
	 */
	public static void runAfterWorld(Minecraft client) {
		if (!active || !wanted()) {
			return;
		}
		PostChain chain = client.getShaderManager().getPostChain(EFFECT, LevelTargetBundle.MAIN_TARGETS);
		if (chain != null) {
			//#if mc>=26.2
			chain.process(client.gameRenderer.mainRenderTarget(), client.gameRenderer.resourcePool);
			//#else
			chain.process(client.getMainRenderTarget(), client.gameRenderer.resourcePool);
			//#endif
		}
	}
	//#endif

	private static void release(Minecraft client) {
		active = false;
		//#if mc<26.3
		if (EFFECT.equals(client.gameRenderer.postEffectId)) {
			client.gameRenderer.postEffectId = null;
		}
		//#endif
	}

	private static Quality quality() {
		return switch (ClientConfig.SHADER_QUALITY.get()) {
			case 1 -> new Quality(0, 6, 8, 10.0F, 2, 6, 5.0F);
			case 2 -> new Quality(3, 8, 10, 12.0F, 3, 8, 6.0F);
			case 3 -> new Quality(6, 12, 14, 16.0F, 5, 10, 7.0F);
			case 4 -> new Quality(10, 16, 18, 20.0F, 8, 14, 8.0F);
			default -> new Quality(16, 24, 24, 26.0F, 14, 20, 10.0F);
		};
	}

	private static GpuBuffer pack(Matrix4f projection, Matrix4f viewRotation, Vec3 camera) {
		Quality quality = quality();
		ByteBuffer data = ByteBuffer.allocateDirect(BUFFER_SIZE).order(ByteOrder.nativeOrder());

		Matrix4f inverseProjection = new Matrix4f(projection).invert();
		Matrix4f inverseView = new Matrix4f(viewRotation).invert();
		projection.get(0, data);
		inverseProjection.get(64, data);
		viewRotation.get(128, data);
		inverseView.get(192, data);

		List<Segment> hits = new ArrayList<>();
		List<Segment> lines = new ArrayList<>();
		for (List<Segment> beam : ClientBeamCache.beams()) {
			for (Segment segment : beam) {
				lines.add(segment);
				if (segment.hitsFace()) {
					hits.add(segment);
				}
			}
		}
		lines.sort(Comparator.comparingDouble(s -> distanceSq((s.x1() + s.x2()) / 2, s.y1(), (s.z1() + s.z2()) / 2, camera)));
		int segments = ClientConfig.SHADER_HAZE.get() ? Math.min(MAX_SEGMENTS, lines.size()) : 0;

		// Each spot: x, y, z, intensity, normal x, normal y, normal z, unused, r, g, b, unused. A zero normal lights in all directions.
		List<float[]> candidates = new ArrayList<>();
		for (Segment s : hits) {
			float dx = s.x2() - s.x1();
			float dz = s.z2() - s.z1();
			float nx = 0;
			float nz = 0;
			if (Math.abs(dx) > Math.abs(dz)) {
				nx = dx > 0 ? -1 : 1;
			} else {
				nz = dz > 0 ? -1 : 1;
			}
			float[] rgb = rgb(s.color());
			candidates.add(new float[] {(float) (s.x2() - camera.x) + nx * 0.1F, (float) (s.y2() - camera.y), (float) (s.z2() - camera.z) + nz * 0.1F,
					s.intensity() / 15.0F * 3.0F, nx, 0, nz, 0, rgb[0], rgb[1], rgb[2], 0});
		}
		for (LampScanner.Lamp lamp : LampScanner.lamps()) {
			float[] rgb = rgb(lamp.rgb());
			candidates.add(new float[] {(float) (lamp.x() - camera.x), (float) (lamp.y() - camera.y), (float) (lamp.z() - camera.z),
					lamp.intensity(), 0, 0, 0, 0, rgb[0], rgb[1], rgb[2], 0});
		}
		candidates.sort(Comparator.comparingDouble(d -> d[0] * d[0] + d[1] * d[1] + d[2] * d[2]));
		int spots = Math.min(MAX_SPOTS, candidates.size());

		data.position(256);
		data.putFloat(spots).putFloat(spots == 0 ? 0 : quality.bounceRays()).putFloat(segments).putFloat(ClientConfig.SHADER_GAIN.getF());
		data.putFloat(quality.bounceSteps()).putFloat(ClientConfig.SHADER_SHADOWS.get() ? quality.shadowSteps() : 0)
				.putFloat(quality.range()).putFloat(ClientConfig.SHADER_DEBUG.get());

		float[][] spotData = new float[MAX_SPOTS][12];
		for (int i = 0; i < spots; i++) {
			spotData[i] = candidates.get(i);
		}
		for (int i = 0; i < MAX_SPOTS; i++) {
			data.putFloat(spotData[i][0]).putFloat(spotData[i][1]).putFloat(spotData[i][2]).putFloat(spotData[i][3]);
		}
		for (int i = 0; i < MAX_SPOTS; i++) {
			data.putFloat(spotData[i][4]).putFloat(spotData[i][5]).putFloat(spotData[i][6]).putFloat(0.0F);
		}
		for (int i = 0; i < MAX_SPOTS; i++) {
			data.putFloat(spotData[i][8]).putFloat(spotData[i][9]).putFloat(spotData[i][10]).putFloat(0.0F);
		}

		for (int i = 0; i < MAX_SEGMENTS; i++) {
			if (i < segments) {
				Segment s = lines.get(i);
				data.putFloat((float) (s.x1() - camera.x)).putFloat((float) (s.y1() - camera.y)).putFloat((float) (s.z1() - camera.z)).putFloat(s.intensity() / 15.0F);
			} else {
				data.putFloat(0).putFloat(0).putFloat(0).putFloat(0);
			}
		}
		for (int i = 0; i < MAX_SEGMENTS; i++) {
			if (i < segments) {
				Segment s = lines.get(i);
				data.putFloat((float) (s.x2() - camera.x)).putFloat((float) (s.y2() - camera.y)).putFloat((float) (s.z2() - camera.z)).putFloat(0.0F);
			} else {
				data.putFloat(0).putFloat(0).putFloat(0).putFloat(0);
			}
		}
		for (int i = 0; i < MAX_SEGMENTS; i++) {
			if (i < segments) {
				float[] rgb = rgb(lines.get(i).color());
				data.putFloat(rgb[0]).putFloat(rgb[1]).putFloat(rgb[2]).putFloat(0.0F);
			} else {
				data.putFloat(0).putFloat(0).putFloat(0).putFloat(0);
			}
		}
		float giStrength = ClientConfig.SHADER_GI.getF();
		data.putFloat(giStrength > 0 ? quality.giRays() : 0).putFloat(giStrength).putFloat(quality.giRange()).putFloat(quality.giSteps());
		//#if mc>=26.2
		data.putFloat(1.0F).putFloat(ClientConfig.SHADER_AO.getF()).putFloat(ClientConfig.SHADER_BLOOM.getF()).putFloat(ClientConfig.SHADER_GRADE.getF());
		//#else
		data.putFloat(0.0F).putFloat(ClientConfig.SHADER_AO.getF()).putFloat(ClientConfig.SHADER_BLOOM.getF()).putFloat(ClientConfig.SHADER_GRADE.getF());
		//#endif
		Matrix4f viewProjection = new Matrix4f(projection).mul(viewRotation);
		Matrix4f history = previousViewProjection != null ? previousViewProjection : viewProjection;
		history.get(data.position(), data);
		data.position(data.position() + 64);
		Vec3 moved = previousCamera == null ? Vec3.ZERO : camera.subtract(previousCamera);
		boolean reset = previousCamera == null || moved.lengthSqr() > 64.0;
		data.putFloat((float) moved.x).putFloat((float) moved.y).putFloat((float) moved.z).putFloat(reset ? 1.0F : 0.0F);
		data.putFloat(ClientConfig.LOOK_EXPOSURE.getF()).putFloat(ClientConfig.LOOK_SATURATION.getF())
				.putFloat(ClientConfig.LOOK_CONTRAST.getF()).putFloat(ClientConfig.LOOK_WARMTH.getF());
		data.putFloat(ClientConfig.LOOK_SHARPEN.getF()).putFloat(ClientConfig.LOOK_TONEMAP.getF())
				.putFloat(ClientConfig.LOOK_VIGNETTE.getF()).putFloat(ClientConfig.LOOK_GRAIN.getF());
		net.minecraft.client.multiplayer.ClientLevel level = Minecraft.getInstance().level;
		float rain = level == null ? 0.0F : level.getRainLevel(1.0F);
		data.putFloat(ClientConfig.LOOK_REFLECT.getF()).putFloat(ClientConfig.LOOK_WET.getF() * rain)
				.putFloat(ClientConfig.LOOK_PUDDLES.getF() * rain).putFloat(ClientConfig.LOOK_FOG.getF());
		double sunAngle = level == null ? 0.0 : Math.toRadians(level.environmentAttributes().getValue(net.minecraft.world.attribute.EnvironmentAttributes.SUN_ANGLE, camera));
		double sunX = -Math.sin(sunAngle);
		double sunY = Math.cos(sunAngle);
		float daylight = (float) Math.max(0.0, Math.min(1.0, (sunY + 0.08) / 0.4)) * (1.0F - rain * 0.7F);
		data.putFloat(ClientConfig.LOOK_SHAFTS.getF()).putFloat(0.0F).putFloat(daylight).putFloat(0.0F);
		data.putFloat((float) sunX).putFloat((float) sunY).putFloat(0.0F).putFloat(0.0F);
		data.putFloat((float) (camera.x % 4096.0)).putFloat((float) camera.y).putFloat((float) (camera.z % 4096.0)).putFloat(0.0F);
		previousViewProjection = viewProjection;
		previousCamera = camera;
		data.position(0).limit(BUFFER_SIZE);
		return RenderSystem.getDevice().createBuffer(() -> "Spectra beam config", GpuBuffer.USAGE_UNIFORM, data);
	}

	public static Matrix4f viewRotation(Quaternionf cameraRotation) {
		return new Matrix4f().rotation(cameraRotation.conjugate(new Quaternionf()));
	}

	private static double distanceSq(double x, double y, double z, Vec3 camera) {
		double dx = x - camera.x;
		double dy = y - camera.y;
		double dz = z - camera.z;
		return dx * dx + dy * dy + dz * dz;
	}

	private static float[] rgb(int color) {
		return new float[] {(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
	}
}
