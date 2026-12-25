package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import java.util.UUID;
import net.minecraft.world.entity.monster.zombie.ZombieVillager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * [17] Zombie villager curing speed multiplier (vanilla 3600-6000 ticks).
 * Strictly isolated to the {@code conversionStarter} player UUID.
 */
@Mixin(ZombieVillager.class)
public abstract class ZombieVillagerMixin {
	@ModifyVariable(method = "startConverting", at = @At("HEAD"), argsOnly = true)
	private int dreamsmod$scaleCureDuration(int time, @Nullable UUID player, int origTime) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(player);
		if (cfg == null) {
			return time;
		}
		double speed = cfg.getDouble(RngConfigHelper.OPT_ZOMBIE_CURE_SPEED);
		if (RngConfigHelper.isDefaultMultiplier(speed) || speed <= 0.0) {
			return time;
		}
		return Math.max(20, (int) Math.round(time / speed));
	}
}
