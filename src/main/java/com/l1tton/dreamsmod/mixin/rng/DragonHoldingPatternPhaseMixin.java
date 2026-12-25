package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import net.minecraft.world.level.dimension.end.EnderDragonFight;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [19] Ender Dragon perch rate multiplier ({@code 1 / (crystals + 3)})
 * & fireball strafe interruption multiplier in {@code DragonHoldingPatternPhase.findNewTarget}.
 */
@Mixin(DragonHoldingPatternPhase.class)
public abstract class DragonHoldingPatternPhaseMixin extends AbstractDragonPhaseInstance {
	protected DragonHoldingPatternPhaseMixin(EnderDragon dragon) {
		super(dragon);
	}

	@WrapOperation(
		method = "findNewTarget",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 0
		)
	)
	private int dreamsmod$scalePerchChance(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level
	) {
		PlayerDreamsConfig cfg = this.dreamsmod$getPodiumTargetConfig(level);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_DRAGON_PERCH_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) Math.max(1, bound)) * mult);
		return random.nextDouble() < prob ? 0 : 1;
	}

	@WrapOperation(
		method = "findNewTarget",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 1
		)
	)
	private int dreamsmod$scaleStrafeDistanceRoll(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level
	) {
		return this.dreamsmod$scaleStrafeRoll(random, bound, original, level);
	}

	@WrapOperation(
		method = "findNewTarget",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I",
			ordinal = 2
		)
	)
	private int dreamsmod$scaleStrafeCrystalRoll(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level
	) {
		return this.dreamsmod$scaleStrafeRoll(random, bound, original, level);
	}

	@Unique
	private int dreamsmod$scaleStrafeRoll(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level
	) {
		PlayerDreamsConfig cfg = this.dreamsmod$getPodiumTargetConfig(level);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_DRAGON_STRAFE_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) Math.max(1, bound)) * mult);
		return random.nextDouble() < prob ? 0 : 1;
	}

	@Unique
	private @Nullable PlayerDreamsConfig dreamsmod$getPodiumTargetConfig(ServerLevel level) {
		BlockPos podium = level.getHeightmapPos(
			Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
			EnderDragonFight.getPodiumLocation(this.dragon.getFightOrigin())
		);
		return RngConfigHelper.getNearestTargetConfig(level, podium);
	}
}
