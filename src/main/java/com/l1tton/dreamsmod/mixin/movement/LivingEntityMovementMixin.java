package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMovementMixin {
	@Shadow
	public abstract boolean onClimbable();

	@Shadow
	public abstract boolean isSuppressingSlidingDownLadder();

	/**
	 * 1.1 Dream #1 & Extension: Elytra horizontal (0.99 -> 0.9929) and vertical (0.98) drag retention.
	 * Target: LivingEntity.updateFallFlyingMovement(Vec3) L2617.
	 */
	@WrapOperation(
		method = "updateFallFlyingMovement",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;")
	)
	private Vec3 dreamsmod$modifyElytraAirDrag(
		Vec3 instance, double factorX, double factorY, double factorZ, Operation<Vec3> original
	) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			double hDrag = cfg.getDouble("elytra_drag");
			double vDrag = cfg.getDouble("elytra_v_drag");
			if (MovementConfigHelper.differs(hDrag, 0.99)) {
				factorX = hDrag;
				factorZ = hDrag;
			}
			if (MovementConfigHelper.differs(vDrag, 0.98)) {
				factorY = vDrag;
			}
		}
		return original.call(instance, factorX, factorY, factorZ);
	}

	/**
	 * 1.1 Dream #3: Sprint-jump horizontal impulse boost (0.20 -> 0.23).
	 * Target: LivingEntity.jumpFromGround() L2396.
	 */
	@WrapOperation(
		method = "jumpFromGround",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;addDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V")
	)
	private void dreamsmod$modifySprintJumpBoost(LivingEntity instance, Vec3 delta, Operation<Void> original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(instance);
		if (cfg != null) {
			double boost = cfg.getDouble("sprint_jump");
			if (MovementConfigHelper.differs(boost, 0.20)) {
				double scale = boost / 0.2;
				delta = new Vec3(delta.x * scale, delta.y, delta.z * scale);
			}
		}
		original.call(instance, delta);
	}

	/**
	 * 1.1 Dream #4: Ground hurt knockback vertical speed cap (0.40 -> 0.46).
	 * Target: 26.4 6-arg LivingEntity.knockback L1678.
	 */
	@WrapOperation(
		method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V",
		at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D")
	)
	private double dreamsmod$modifyKnockbackVerticalCap(double cap, double candidate, Operation<Double> original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			double customCap = cfg.getDouble("kb_vcap");
			if (MovementConfigHelper.differs(customCap, 0.40)) {
				cap = customCap;
			}
		}
		return original.call(cap, candidate);
	}

	/**
	 * Hold-space ground jump cooldown (vanilla 10 ticks).
	 * Target: LivingEntity.aiStep() L3088 (PUTFIELD ordinal 1 on noJumpDelay).
	 */
	@WrapOperation(
		method = "aiStep",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/world/entity/LivingEntity;noJumpDelay:I",
			opcode = Opcodes.PUTFIELD,
			ordinal = 1
		)
	)
	private void dreamsmod$modifyJumpDelay(LivingEntity instance, int value, Operation<Void> original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(instance);
		if (cfg != null) {
			int delay = cfg.getInt("jump_delay");
			if (delay != 10) {
				value = Math.max(0, delay);
			}
		}
		original.call(instance, value);
	}

	/**
	 * Water movement thrust multiplier.
	 * Target: LivingEntity.travelInWater() L2522.
	 */
	@ModifyArg(
		method = "travelInWater",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"),
		index = 0
	)
	private float dreamsmod$modifyWaterSpeed(float speed) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			float mult = cfg.getFloat("water_spd_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				return speed * mult;
			}
		}
		return speed;
	}

	/**
	 * Lava movement thrust multiplier.
	 * Target: LivingEntity.travelInLava() L2536.
	 */
	@ModifyArg(
		method = "travelInLava",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveRelative(FLnet/minecraft/world/phys/Vec3;)V"),
		index = 0
	)
	private float dreamsmod$modifyLavaSpeed(float speed) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			float mult = cfg.getFloat("lava_spd_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				return speed * mult;
			}
		}
		return speed;
	}

	/**
	 * Climb horizontal/descent clamp multiplier (vanilla ±0.15).
	 * Target: LivingEntity.handleOnClimbable(Vec3) L2694-2708.
	 */
	@Inject(method = "handleOnClimbable", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$modifyClimbClamp(Vec3 delta, CallbackInfoReturnable<Vec3> cir) {
		if (!this.onClimbable()) {
			return;
		}
		Entity self = (Entity) (Object) this;
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull(self);
		if (cfg == null) {
			return;
		}
		double mult = cfg.getDouble("climb_spd_mult");
		if (!MovementConfigHelper.differs(mult, 1.0)) {
			return;
		}
		self.resetFallDistance();
		double limit = 0.15 * mult;
		double xd = Math.clamp(delta.x, -limit, limit);
		double zd = Math.clamp(delta.z, -limit, limit);
		double yd = Math.max(delta.y, -limit);
		if (yd < 0.0 && !self.getInBlockState().is(Blocks.SCAFFOLDING) && this.isSuppressingSlidingDownLadder() && self instanceof Player) {
			yd = 0.0;
		}
		cir.setReturnValue(new Vec3(xd, yd, zd));
	}

	/**
	 * Climb upward speed multiplier on land/ladders/vines (vanilla 0.2).
	 * Target: LivingEntity.handleRelativeFrictionAndCalculateMovement L2673.
	 */
	@WrapOperation(
		method = "handleRelativeFrictionAndCalculateMovement",
		at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;")
	)
	private Vec3 dreamsmod$modifyClimbAscentSpeed(double x, double y, double z, Operation<Vec3> original) {
		if (this.onClimbable()) {
			PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
			if (cfg != null) {
				double mult = cfg.getDouble("climb_spd_mult");
				if (MovementConfigHelper.differs(mult, 1.0)) {
					y *= mult;
				}
			}
		}
		return original.call(x, y, z);
	}

	/**
	 * Climb upward speed multiplier while in water against climbables (vanilla 0.2).
	 * Target: LivingEntity.travelInWater L2527.
	 */
	@WrapOperation(
		method = "travelInWater",
		at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;")
	)
	private Vec3 dreamsmod$modifyWaterClimbAscentSpeed(double x, double y, double z, Operation<Vec3> original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			double mult = cfg.getDouble("climb_spd_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				y *= mult;
			}
		}
		return original.call(x, y, z);
	}
}
