package de.keckskruemmel.spectra.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
//#if modern
import net.minecraft.client.renderer.state.level.CameraRenderState;
//#endif

//#if modern
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
//#else
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
//#endif

import de.keckskruemmel.spectra.client.shader.BeamShader;

/** Hooks the beam renderer into Fabric's world render events. */
public final class FabricRenderHooks {
	private FabricRenderHooks() {
	}

	public static void register() {
		//#if mc<26.3
		//#if modern
		LevelRenderEvents.END_MAIN.register(context -> BeamShader.runAfterWorld(Minecraft.getInstance()));
		//#else
		WorldRenderEvents.END_MAIN.register(context -> BeamShader.runAfterWorld(Minecraft.getInstance()));
		//#endif
		//#endif
		//#if modern
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			CameraRenderState state = context.levelState().cameraRenderState;
			BeamShader.frame(Minecraft.getInstance(), state.projectionMatrix, state.viewRotationMatrix, state.pos);
			if (!BeamRenderer.anythingToDraw()) {
				return;
			}
			Vec3 camera = context.levelState().cameraRenderState.pos;
			context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(),
					(pose, buffer) -> BeamRenderer.draw(pose.pose(), buffer, camera));
		});
		//#else
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(context -> {
			Minecraft client = Minecraft.getInstance();
			Camera view = client.gameRenderer.getMainCamera();
			float fov = client.gameRenderer.getFov(view, client.getDeltaTracker().getGameTimeDeltaPartialTick(true), true);
			BeamShader.frame(client, client.gameRenderer.getProjectionMatrix(fov), BeamShader.viewRotation(view.rotation()),
					context.worldState().cameraRenderState.pos);
			if (!BeamRenderer.anythingToDraw()) {
				return;
			}
			Vec3 camera = context.worldState().cameraRenderState.pos;
			PoseStack matrices = context.matrices();
			matrices.pushPose();
			BeamRenderer.draw(matrices.last().pose(), context.consumers().getBuffer(RenderTypes.lightning()), camera);
			matrices.popPose();
		});
		//#endif
	}

}
