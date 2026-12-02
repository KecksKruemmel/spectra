package de.keckskruemmel.spectra.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.light.LightNetworkManager;
import de.keckskruemmel.spectra.registry.SpectraBlockEntities;

/** Forge has no block entity load event, so the emitter registers itself with the light network. */
public class LightSourceBlockEntity extends BlockEntity {
	public LightSourceBlockEntity(BlockPos pos, BlockState state) {
		super(SpectraBlockEntities.LIGHT_SOURCE, pos, state);
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (level instanceof ServerLevel serverLevel) {
			LightNetworkManager.get(serverLevel).addEmitter(worldPosition);
		}
	}

	@Override
	public void onChunkUnloaded() {
		super.onChunkUnloaded();
		forget();
	}

	@Override
	public void setRemoved() {
		super.setRemoved();
		forget();
	}

	private void forget() {
		if (level instanceof ServerLevel serverLevel) {
			LightNetworkManager.get(serverLevel).removeEmitter(worldPosition);
		}
	}
}
