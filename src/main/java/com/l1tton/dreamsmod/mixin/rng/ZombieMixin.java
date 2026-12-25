package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [17] Normal-difficulty zombie villager infection probability (vanilla 50%).
 * Note: in {@code Zombie.killedEntity}, {@code nextBoolean() == true} aborts conversion!
 */
@Mixin(Zombie.class)
public abstract class ZombieMixin {
	@WrapOperation(
		method = "killedEntity",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextBoolean()Z"
		)
	)
	private boolean dreamsmod$modifyNormalInfectionRoll(
		RandomSource random, Operation<Boolean> original, ServerLevel level, LivingEntity entity, DamageSource source
	) {
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, entity.position());
		if (cfg == null) {
			return original.call(random);
		}
		double infectPercent = cfg.getDouble(RngConfigHelper.OPT_ZOMBIE_INFECT_CHANCE);
		if (RngConfigHelper.isDefaultPercent(infectPercent, 50.0)) {
			return original.call(random);
		}
		double infectProb = RngConfigHelper.clampProb(infectPercent / 100.0);
		// Returning true skips conversion; returning false converts the villager.
		return random.nextDouble() >= infectProb;
	}
}
