package de.keckskruemmel.spectra.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.world.phys.Vec3;

import de.keckskruemmel.spectra.client.BeamRenderer;
import de.keckskruemmel.spectra.client.shader.BeamShader;

/** Forge has no event that hands out the submit collector, so the beams are submitted from here. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Inject(method = "submitFeatures", at = @At("HEAD"))
	private void spectra$submitBeams(LevelRenderState state, SubmitNodeCollector collector, boolean fabulous, CallbackInfo ci) {
		CameraRenderState view = state.cameraRenderState;
		BeamShader.frame(Minecraft.getInstance(), view.projectionMatrix, view.viewRotationMatrix, view.pos);
		if (!BeamRenderer.anythingToDraw()) {
			return;
		}
		Vec3 camera = view.pos;
		collector.submitCustomGeometry(new PoseStack(), RenderTypes.lightning(),
				(pose, buffer) -> BeamRenderer.draw(pose.pose(), buffer, camera));
	}
}
