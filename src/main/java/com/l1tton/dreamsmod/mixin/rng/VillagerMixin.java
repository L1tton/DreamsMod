package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * [31] Villager trade XP orb multiplier (vanilla 3-6 XP, +5 on level-up).
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
	@ModifyVariable(
		method = "rewardTradeXp",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/trading/MerchantOffer;shouldRewardExp()Z"
		),
		ordinal = 0
	)
	private int dreamsmod$scaleTradeXp(int popXp) {
		Villager self = (Villager) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getTradingPlayer());
		if (cfg == null || popXp <= 0) {
			return popXp;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_MINING_XP_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return popXp;
		}
		return RngConfigHelper.scalePositiveInt(popXp, mult);
	}
}
