package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * [08] Anvil usage damage/degrade chance (vanilla 12%).
 */
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuMixin {
	@ModifyConstant(method = "lambda$onTake$0", constant = @Constant(floatValue = 0.12F))
	private static float dreamsmod$modifyAnvilDamageChance(float original, Player player, Level level, BlockPos pos) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(player);
		if (cfg == null) {
			return original;
		}
		double chancePercent = cfg.getDouble(RngConfigHelper.OPT_ANVIL_DMG);
		if (RngConfigHelper.isDefaultPercent(chancePercent, 12.0)) {
			return original;
		}
		return RngConfigHelper.clampProb((float) (chancePercent / 100.0));
	}
}
