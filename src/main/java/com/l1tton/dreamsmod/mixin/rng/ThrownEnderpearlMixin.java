package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * [02] Ender pearl Endermite spawn chance (vanilla 5%).
 */
@Mixin(ThrownEnderpearl.class)
public abstract class ThrownEnderpearlMixin {
	@ModifyConstant(method = "onHit", constant = @Constant(floatValue = 0.05F))
	private float dreamsmod$modifyEndermiteChance(float original) {
		ThrownEnderpearl self = (ThrownEnderpearl) (Object) this;
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(self.getOwner());
		if (cfg == null) {
			return original;
		}
		double chancePercent = cfg.getDouble(RngConfigHelper.OPT_PEARL_MITE);
		if (RngConfigHelper.isDefaultPercent(chancePercent, 5.0)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (chancePercent / 100.0));
	}
}
