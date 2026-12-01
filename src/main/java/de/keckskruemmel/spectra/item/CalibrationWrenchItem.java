package de.keckskruemmel.spectra.item;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import de.keckskruemmel.spectra.block.Calibratable;
import de.keckskruemmel.spectra.compat.Platform;

public class CalibrationWrenchItem extends Item {
	public CalibrationWrenchItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof Calibratable calibratable)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		BlockState calibrated = calibratable.calibrate(state, context.isSecondaryUseActive());
		level.setBlock(pos, calibrated, Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.SPYGLASS_USE, SoundSource.BLOCKS, 0.6F, 1.4F + level.getRandom().nextFloat() * 0.2F);
		Player player = context.getPlayer();
		if (player != null) {
			Platform.actionBar(player, calibratable.describe(calibrated));
		}
		return InteractionResult.SUCCESS;
	}
}
