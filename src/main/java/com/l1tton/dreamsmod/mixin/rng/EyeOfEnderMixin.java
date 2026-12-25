package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.EyeOfEnderThrowerHolder;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import java.util.UUID;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [01] Eye of Ender shatter chance (vanilla 20% -> Dream preset 5%).
 * Strictly isolated to {@code targetPlayers} via {@link EyeOfEnderThrowerHolder}.
 */
@Mixin(EyeOfEnder.class)
public abstract class EyeOfEnderMixin implements EyeOfEnderThrowerHolder {
	@Shadow
	private boolean surviveAfterDeath;

	@Unique
	private @Nullable UUID dreamsmod$thrower;

	@Override
	public void dreamsmod$setThrower(@Nullable UUID throwerUuid) {
		this.dreamsmod$thrower = throwerUuid;
	}

	@Override
	public @Nullable UUID dreamsmod$getThrower() {
		return this.dreamsmod$thrower;
	}

	@Inject(method = "signalTo", at = @At("TAIL"))
	private void dreamsmod$applyEyeBreakChance(Vec3 target, CallbackInfo ci) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(this.dreamsmod$thrower);
		if (cfg == null) {
			return;
		}
		double breakPercent = cfg.getDouble(RngConfigHelper.OPT_EYE_BREAK);
		if (RngConfigHelper.isDefaultPercent(breakPercent, 20.0)) {
			return;
		}
		float breakProb = RngConfigHelper.clampProb((float) (breakPercent / 100.0));
		Entity self = (Entity) (Object) this;
		this.surviveAfterDeath = self.getRandom().nextFloat() >= breakProb;
	}
}
