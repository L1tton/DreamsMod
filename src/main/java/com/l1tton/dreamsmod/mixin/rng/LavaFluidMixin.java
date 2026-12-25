package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [30] Lava randomTick fire-ignition efficiency multiplier (speedrun Nether portal wood ignition).
 * Strictly gated by 128-block nearest non-spectator target player; recursion-guarded via {@link ThreadLocal}.
 */
@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {
	@Unique
	private static final ThreadLocal<Boolean> DREAMSMOD_EXTRA_PASS = ThreadLocal.withInitial(() -> Boolean.FALSE);

	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$gateSubOneLavaIgnite(
		ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random, CallbackInfo ci
	) {
		if (Boolean.TRUE.equals(DREAMSMOD_EXTRA_PASS.get())) {
			return;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, pos);
		if (cfg == null) {
			return;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_LAVA_IGNITE_MULT);
		if (mult >= 1.0) {
			return;
		}
		if (mult <= 0.0 || random.nextDouble() >= mult) {
			ci.cancel();
		}
	}

	@Inject(method = "randomTick", at = @At("TAIL"))
	private void dreamsmod$runExtraLavaIgnitePasses(
		ServerLevel level, BlockPos pos, FluidState fluidState, RandomSource random, CallbackInfo ci
	) {
		if (Boolean.TRUE.equals(DREAMSMOD_EXTRA_PASS.get())) {
			return;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfig(level, pos);
		if (cfg == null) {
			return;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_LAVA_IGNITE_MULT);
		if (mult <= 1.0) {
			return;
		}
		int whole = (int) Math.floor(mult);
		double frac = mult - whole;
		int extraPasses = (whole - 1) + (random.nextDouble() < frac ? 1 : 0);
		if (extraPasses <= 0) {
			return;
		}
		LavaFluid self = (LavaFluid) (Object) this;
		DREAMSMOD_EXTRA_PASS.set(Boolean.TRUE);
		try {
			for (int i = 0; i < extraPasses; i++) {
				self.randomTick(level, pos, fluidState, random);
			}
		} finally {
			DREAMSMOD_EXTRA_PASS.set(Boolean.FALSE);
		}
	}
}
