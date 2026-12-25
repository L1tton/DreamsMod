package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Enderman;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [22] Enderman teleport chance on non-living damage (vanilla 90%: {@code random.nextInt(10) != 0}).
 */
@Mixin(Enderman.class)
public abstract class EndermanMixin {
	@WrapOperation(
		method = "hurtServer",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/util/RandomSource;nextInt(I)I"
		)
	)
	private int dreamsmod$modifyEndermanHurtTeleport(
		RandomSource random, int bound, Operation<Integer> original, ServerLevel level, DamageSource source, float damage
	) {
		Enderman self = (Enderman) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, self.position());
		if (cfg == null) {
			return original.call(random, bound);
		}
		double tpPercent = cfg.getDouble(RngConfigHelper.OPT_ENDERMAN_TP_CHANCE);
		if (RngConfigHelper.isDefaultPercent(tpPercent, 90.0)) {
			return original.call(random, bound);
		}
		double prob = RngConfigHelper.clampProb(tpPercent / 100.0);
		// Checked via (!= 0); returning 1 teleports, returning 0 stays.
		return random.nextDouble() < prob ? 1 : 0;
	}
}
