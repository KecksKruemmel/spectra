package de.keckskruemmel.spectra.client.mixin;

//#if mc>=26.3
import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.Identifier;

import de.keckskruemmel.spectra.client.shader.BeamShader;

/**
 * GameRenderer rebuilds its list of post effects at the start of every frame, so the beam effect has to be put
 * back right after that.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Shadow
	public abstract List<Identifier> getRequestedPostEffects();

	@Inject(method = "update", at = @At("TAIL"))
	private void spectra$requestBeamEffect(DeltaTracker deltaTracker, CallbackInfo ci) {
		if (BeamShader.wanted()) {
			getRequestedPostEffects().add(BeamShader.EFFECT);
		}
	}
}
//#endif
