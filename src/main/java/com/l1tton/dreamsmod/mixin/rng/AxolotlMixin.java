package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [18] Blue Axolotl rare breeding mutation multiplier (vanilla 1/1200).
 */
@Mixin(Axolotl.class)
public abstract class AxolotlMixin {
	@WrapOperation(
		method = "getBreedOffspring",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/animal/axolotl/Axolotl;useRareVariant(Lnet/minecraft/util/RandomSource;)Z"
		)
	)
	private boolean dreamsmod$scaleBlueAxolotlMutation(
		RandomSource random, Operation<Boolean> original, ServerLevel level, AgeableMob partner
	) {
		Axolotl self = (Axolotl) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getBreedingTargetConfig(self, partner);
		if (cfg == null) {
			return original.call(random);
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_RARE_BREED_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original.call(random);
		}
		double prob = RngConfigHelper.clampProb((1.0 / 1200.0) * mult);
		return random.nextDouble() < prob;
	}
}
