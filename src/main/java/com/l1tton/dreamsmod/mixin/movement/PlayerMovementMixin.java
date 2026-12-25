package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public abstract class PlayerMovementMixin {
	@Shadow
	@Final
	private Abilities abilities;

	/**
	 * Per-player creative flying horizontal speed (zero NBT mutation) & non-flying air acceleration multiplier.
	 * Target: Player.getFlyingSpeed() L1960-1966.
	 */
	@ModifyReturnValue(method = "getFlyingSpeed", at = @At("RETURN"))
	private float dreamsmod$modifyFlyingAndAirAccelSpeed(float original) {
		Player self = (Player) (Object) this;
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(self);
		if (cfg == null) {
			return original;
		}
		if (this.abilities.flying && !self.isPassenger()) {
			float flySpd = cfg.getFloat("creative_fly_spd");
			if (MovementConfigHelper.differs(flySpd, 0.05)) {
				return self.isSprinting() ? flySpd * 2.0F : flySpd;
			}
		} else {
			float airMult = cfg.getFloat("air_accel_mult");
			if (MovementConfigHelper.differs(airMult, 1.0)) {
				return original * airMult;
			}
		}
		return original;
	}

	/**
	 * Per-player block speed factor multiplier (never mutates global BlockBehaviour.Properties).
	 * Target: Player.getBlockSpeedFactor() L1840-1842.
	 */
	@ModifyReturnValue(method = "getBlockSpeedFactor", at = @At("RETURN"))
	private float dreamsmod$modifyBlockSpeedFactor(float original) {
		Player self = (Player) (Object) this;
		if (this.abilities.flying || self.isFallFlying()) {
			return original;
		}
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(self);
		if (cfg == null) {
			return original;
		}
		float mult = cfg.getFloat("blk_speed_mult");
		if (MovementConfigHelper.differs(mult, 1.0)) {
			return original * mult;
		}
		return original;
	}
}
