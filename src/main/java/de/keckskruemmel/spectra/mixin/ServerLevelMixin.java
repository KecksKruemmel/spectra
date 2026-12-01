package de.keckskruemmel.spectra.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.light.LightNetworkManager;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
	@Inject(method = "updatePOIOnBlockStateChange", at = @At("HEAD"))
	private void spectra$onBlockStateChange(BlockPos pos, BlockState oldState, BlockState newState, CallbackInfo ci) {
		LightNetworkManager.get((ServerLevel) (Object) this).onBlockChanged(pos, oldState, newState);
	}
}
