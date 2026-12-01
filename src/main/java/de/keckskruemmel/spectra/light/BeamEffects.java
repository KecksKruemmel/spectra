package de.keckskruemmel.spectra.light;

import java.util.Collection;

import it.unimi.dsi.fastutil.longs.Long2FloatMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import de.keckskruemmel.spectra.block.GrowLampBlock;
import de.keckskruemmel.spectra.config.SpectraConfig;
import de.keckskruemmel.spectra.registry.SpectraItems;
import de.keckskruemmel.spectra.registry.SpectraTags;

final class BeamEffects {
	private static final int FURNACE_HEAT_CAP = 100;

	private BeamEffects() {
	}

	static void apply(ServerLevel level, Collection<LightNetworkManager.Emitter> emitters, Long2FloatMap damage) {
		RandomSource random = level.getRandom();
		LongSet burning = new LongOpenHashSet();
		for (LightNetworkManager.Emitter emitter : emitters) {
			BeamTrace trace = emitter.trace;
			if (trace == null) {
				continue;
			}
			for (BeamSegment segment : trace.segments()) {
				if (SpectraConfig.LASER_HURTS.get()) {
					scorch(level, segment);
				}
				if (SpectraConfig.CROP_GROWTH.get() && segment.spectrum().visible() > 0) {
					grow(level, segment, random);
				}
				if (SpectraConfig.CRYSTAL_CHARGING.get() && segment.spectrum().ultraviolet() > 0) {
					charge(level, segment, random);
				}
			}
			for (Long2ObjectMap.Entry<Spectrum> hit : trace.hits().long2ObjectEntrySet()) {
				BlockPos pos = BlockPos.of(hit.getLongKey());
				if (level.isLoaded(pos)) {
					strike(level, pos, hit.getValue(), random);
					if (SpectraConfig.LASER_BREAK.get() && burn(level, pos, hit.getValue(), damage)) {
						burning.add(hit.getLongKey());
					}
				}
			}
		}
		cool(level, damage, burning);
	}

	private static boolean burn(ServerLevel level, BlockPos pos, Spectrum spectrum, Long2FloatMap damage) {
		int tier = DamageTier.of(spectrum.peak(), SpectraConfig.LASER_THRESHOLD.get());
		BlockState state = level.getBlockState(pos);
		float hardness = state.getDestroySpeed(level, pos);
		float limit = Math.min(DamageTier.hardnessLimit(tier), SpectraConfig.LASER_MAX_HARDNESS.get().floatValue());
		if (tier < 2 || hardness < 0 || hardness > limit || state.getBlock() instanceof OpticalBlock || state.is(SpectraTags.LASER_PROOF)) {
			return false;
		}
		long key = pos.asLong();
		float progress = damage.get(key) + DamageTier.cutSpeed(tier) * DamageTier.heatFactor(spectrum) / (hardness * 1.5F + 1.0F);
		if (progress >= 1.0F) {
			damage.remove(key);
			level.destroyBlockProgress(pos.hashCode(), pos, -1);
			level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 14, 0.3, 0.3, 0.3, 0.04);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);
			level.destroyBlock(pos, true);
			return false;
		}
		damage.put(key, progress);
		level.destroyBlockProgress(pos.hashCode(), pos, (int) (progress * 10.0F));
		level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.3, 0.3, 0.3, 0.01);
		return true;
	}

	private static void scorch(ServerLevel level, BeamSegment segment) {
		Spectrum spectrum = segment.spectrum();
		int tier = DamageTier.of(spectrum.peak(), SpectraConfig.LASER_THRESHOLD.get());
		float hearts = DamageTier.damage(tier) * SpectraConfig.LASER_DAMAGE.get().floatValue();
		if (tier < 2 || hearts <= 0.0F) {
			return;
		}
		float[] line = segment.endpoints();
		AABB box = new AABB(line[0], line[1] - 0.5, line[2], line[3], line[4] + 0.5, line[5]).inflate(0.7, 0.4, 0.7);
		float amount = hearts * DamageTier.lifeFactor(spectrum) * 0.5F;
		for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
			if (distanceToLine(entity.getX(), entity.getZ(), line) > 0.7) {
				continue;
			}
			entity.hurtServer(level, tier >= 3 && spectrum.infrared() > 0 ? level.damageSources().inFire() : level.damageSources().magic(), amount);
			if (tier >= 3 && spectrum.infrared() > 0) {
				entity.igniteForSeconds(2.0F * (tier - 2));
			}
		}
	}

	private static double distanceToLine(double x, double z, float[] line) {
		double dx = line[3] - line[0];
		double dz = line[5] - line[2];
		double lengthSq = dx * dx + dz * dz;
		double t = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, ((x - line[0]) * dx + (z - line[2]) * dz) / lengthSq));
		return Math.hypot(x - (line[0] + t * dx), z - (line[2] + t * dz));
	}

	private static void cool(ServerLevel level, Long2FloatMap damage, LongSet burning) {
		LongIterator iterator = damage.keySet().iterator();
		while (iterator.hasNext()) {
			long key = iterator.nextLong();
			if (!burning.contains(key)) {
				BlockPos pos = BlockPos.of(key);
				level.destroyBlockProgress(pos.hashCode(), pos, -1);
				iterator.remove();
			}
		}
	}

	private static void grow(ServerLevel level, BeamSegment segment, RandomSource random) {
		int length = segment.end() == BeamSegment.End.FACE ? segment.length() - 1 : segment.length();
		if (length <= 0) {
			return;
		}
		float chance = segment.spectrum().visible() / 60.0F;
		for (int i = 0; i < SpectraConfig.GROWTH_SAMPLES.get(); i++) {
			BlockPos cell = segment.cell(1 + random.nextInt(length));
			for (BlockPos target : new BlockPos[] {cell, cell.below()}) {
				if (!level.isLoaded(target)) {
					continue;
				}
				BlockState state = level.getBlockState(target);
				if (state.is(SpectraTags.LIGHT_GROWABLE) && random.nextFloat() < chance) {
					state.randomTick(level, target, random);
					level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX() + 0.5, target.getY() + 0.6, target.getZ() + 0.5, 1, 0.25, 0.2, 0.25, 0.0);
				}
			}
		}
	}

	private static void charge(ServerLevel level, BeamSegment segment, RandomSource random) {
		float[] line = segment.endpoints();
		AABB box = new AABB(line[0], line[1], line[2], line[3], line[4], line[5]).inflate(0.6, 0.6, 0.6);
		float chance = segment.spectrum().ultraviolet() / 45.0F;
		for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box)) {
			ItemStack stack = item.getItem();
			if (stack.is(SpectraItems.RESONANCE_CRYSTAL) && distanceToLine(item, line) < 0.8 && random.nextFloat() < chance) {
				item.setItem(new ItemStack(SpectraItems.CHARGED_RESONANCE_CRYSTAL, stack.getCount()));
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, item.getX(), item.getY() + 0.2, item.getZ(), 6, 0.15, 0.15, 0.15, 0.02);
				level.playSound(null, item.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 1.6F);
			}
		}
	}

	private static double distanceToLine(ItemEntity item, float[] line) {
		double dx = line[3] - line[0];
		double dz = line[5] - line[2];
		double px = item.getX() - line[0];
		double pz = item.getZ() - line[2];
		double lengthSq = dx * dx + dz * dz;
		double t = lengthSq == 0 ? 0 : Math.max(0, Math.min(1, (px * dx + pz * dz) / lengthSq));
		double ox = px - t * dx;
		double oz = pz - t * dz;
		return Math.sqrt(ox * ox + oz * oz);
	}

	private static void strike(ServerLevel level, BlockPos pos, Spectrum spectrum, RandomSource random) {
		BlockState state = level.getBlockState(pos);
		if (spectrum.infrared() > 0) {
			heat(level, pos, state, spectrum.infrared(), random);
		}
		if (state.getBlock() instanceof GrowLampBlock) {
			shine(level, pos, Math.max(spectrum.visible(), spectrum.ultraviolet()), random);
		}
		if (SpectraConfig.AMETHYST_BUDDING.get() && spectrum.ultraviolet() > 0 && state.is(Blocks.AMETHYST_BLOCK) && random.nextFloat() < spectrum.ultraviolet() / 6000.0F) {
			level.setBlock(pos, Blocks.BUDDING_AMETHYST.defaultBlockState(), Block.UPDATE_ALL);
			level.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 12, 0.4, 0.4, 0.4, 0.02);
			level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 1.0F);
		}
	}

	private static void shine(ServerLevel level, BlockPos pos, int strength, RandomSource random) {
		int radius = SpectraConfig.GROW_LAMP_RADIUS.get();
		float chance = strength / 40.0F;
		for (int i = 0; i < SpectraConfig.GROWTH_SAMPLES.get(); i++) {
			BlockPos target = pos.offset(random.nextInt(radius * 2 + 1) - radius, random.nextInt(radius * 2 + 1) - radius, random.nextInt(radius * 2 + 1) - radius);
			if (!level.isLoaded(target)) {
				continue;
			}
			BlockState state = level.getBlockState(target);
			if (state.is(SpectraTags.LIGHT_GROWABLE) && random.nextFloat() < chance) {
				state.randomTick(level, target, random);
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX() + 0.5, target.getY() + 0.6, target.getZ() + 0.5, 1, 0.25, 0.2, 0.25, 0.0);
			}
		}
	}

	private static void heat(ServerLevel level, BlockPos pos, BlockState state, int infrared, RandomSource random) {
		if (level.getBlockEntity(pos) instanceof AbstractFurnaceBlockEntity furnace) {
			if (!SpectraConfig.FURNACE_HEATING.get()) {
				return;
			}
			furnace.litTimeRemaining = Math.min(FURNACE_HEAT_CAP, furnace.litTimeRemaining + infrared);
			furnace.litTotalTime = Math.max(furnace.litTotalTime, FURNACE_HEAT_CAP);
			furnace.setChanged();
			return;
		}
		float chance = infrared / 30.0F;
		if (!SpectraConfig.ICE_MELTING.get() || random.nextFloat() >= chance) {
			return;
		}
		BlockState melted = melt(state);
		if (melted != null) {
			level.setBlock(pos, melted, Block.UPDATE_ALL);
			hiss(level, pos);
		} else if (state.is(Blocks.POWDER_SNOW_CAULDRON)) {
			level.setBlock(pos, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, state.getValue(LayeredCauldronBlock.LEVEL)), Block.UPDATE_ALL);
			hiss(level, pos);
		} else if (state.is(Blocks.WATER_CAULDRON) && random.nextInt(6) == 0) {
			LayeredCauldronBlock.lowerFillLevel(state, level, pos);
			level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.01);
		}
	}

	private static BlockState melt(BlockState state) {
		if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
			return Blocks.WATER.defaultBlockState();
		}
		if (state.is(Blocks.PACKED_ICE)) {
			return Blocks.ICE.defaultBlockState();
		}
		if (state.is(Blocks.BLUE_ICE)) {
			return Blocks.PACKED_ICE.defaultBlockState();
		}
		if (state.is(BlockTags.SNOW)) {
			return Blocks.AIR.defaultBlockState();
		}
		return null;
	}

	private static void hiss(ServerLevel level, BlockPos pos) {
		level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.8F);
		level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 5, 0.3, 0.2, 0.3, 0.01);
	}
}
