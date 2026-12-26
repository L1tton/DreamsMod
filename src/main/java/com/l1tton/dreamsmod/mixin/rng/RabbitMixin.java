package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [18] Rabbit biome coat mutation multiplier (vanilla 5%: {@code random.nextInt(20) != 0} inherits parent).
 */
@Mixin(Rabbit.class)
public abstract class RabbitMixin {
	@WrapOperation(
		method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/animal/rabbit/Rabbit;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$scaleRabbitMutation(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level, AgeableMob partner
	) {
		Rabbit self = (Rabbit) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getBreedingTargetConfig(self, partner);
		if (cfg == null) {
			return original.call(random, bound);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_RARE_BREED_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb((1.0 / (double) bound) * mult);
		// Returning 0 skips parent inheritance -> keeps biome variant mutation.
		return random.nextDouble() < prob ? 0 : 1;
	}
}
