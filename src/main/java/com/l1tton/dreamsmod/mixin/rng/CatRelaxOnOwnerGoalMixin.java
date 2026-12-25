package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [16] Cat morning gift trigger chance (vanilla 70% during dawn window via {@code Timelines.OVERWORLD_DAY}).
 */
@Mixin(targets = "net.minecraft.world.entity.animal.feline.Cat$CatRelaxOnOwnerGoal")
public abstract class CatRelaxOnOwnerGoalMixin {
	@Shadow
	private @Nullable Player ownerPlayer;

	@ModifyExpressionValue(
		method = "stop",
		at = @At(
			value = "INVOKE",
			target = "Ljava/lang/Float;floatValue()F"
		)
	)
	private float dreamsmod$modifyCatGiftChance(float original) {
		// Only override during active dawn window (original > 0) so daytime sleep aborts remain vanilla 0%.
		if (original <= 0.0F) {
			return original;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(this.ownerPlayer);
		if (cfg == null) {
			return original;
		}
		double chancePercent = cfg.getDouble(RngConfigHelper.OPT_CAT_GIFT_CHANCE);
		if (RngConfigHelper.isDefaultPercent(chancePercent, 70.0)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (chancePercent / 100.0));
	}
}
