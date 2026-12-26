package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.goat.Goat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [18] Screaming Goat rare breeding mutation multiplier (vanilla 2%).
 */
@Mixin(Goat.class)
public abstract class GoatMixin {
	@WrapOperation(
		method = "getBreedOffspring(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/AgeableMob;)Lnet/minecraft/world/entity/animal/goat/Goat;",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextDouble()D"
		)
	)
	private double dreamsmod$scaleScreamingGoatMutation(
		RandomSource random, Operation<Double> original, ServerLevel level, AgeableMob partner
	) {
		Goat self = (Goat) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getBreedingTargetConfig(self, partner);
		if (cfg == null) {
			return original.call(random);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_RARE_BREED_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random);
		}
		double prob = RngConfigHelper.clampProb(Goat.GOAT_SCREAMING_CHANCE * mult);
		// Compared via (< 0.02); 0.0 always triggers screaming, 1.0 never triggers.
		return random.nextDouble() < prob ? 0.0 : 1.0;
	}
}
