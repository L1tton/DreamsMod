package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [20] Mob spawner spawn-delay multiplier (vanilla 200-799 ticks).
 */
@Mixin(BaseSpawner.class)
public abstract class BaseSpawnerMixin {
	@Shadow
	private int spawnDelay;

	@Inject(
		method = "delay",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/BaseSpawner;broadcastEvent(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;I)V"
		)
	)
	private void dreamsmod$scaleSpawnerDelay(Level level, BlockPos pos, CallbackInfo ci) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(serverLevel, pos);
		if (cfg == null) {
			return;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_SPAWNER_DELAY_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return;
		}
		this.spawnDelay = RngConfigHelper.scalePositiveInt(this.spawnDelay, mult);
	}
}
