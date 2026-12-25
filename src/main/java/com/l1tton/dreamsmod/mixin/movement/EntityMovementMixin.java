package com.l1tton.dreamsmod.mixin.movement;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMovementMixin {
	@Shadow
	protected Vec3 stuckSpeedMultiplier;

	@Shadow
	public abstract void resetFallDistance();

	/**
	 * Per-player block jump factor multiplier (never mutates global BlockBehaviour.Properties).
	 * Target: Entity.getBlockJumpFactor() L1104-1108.
	 */
	@ModifyReturnValue(method = "getBlockJumpFactor", at = @At("RETURN"))
	private float dreamsmod$modifyBlockJumpFactor(float original) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			float mult = cfg.getFloat("blk_jump_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				return original * mult;
			}
		}
		return original;
	}

	/**
	 * Per-player block bounce restitution multiplier (slime/bed/shelf_mushroom).
	 * Target: Entity.getBlockBounciness(Block) L859-866.
	 */
	@ModifyReturnValue(method = "getBlockBounciness", at = @At("RETURN"))
	private double dreamsmod$modifyBlockBounciness(double original) {
		if (original <= 0.0) {
			return original;
		}
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg != null) {
			double mult = cfg.getDouble("blk_bounce_mult");
			if (MovementConfigHelper.differs(mult, 1.0)) {
				return Math.max(0.0, original * mult);
			}
		}
		return original;
	}

	/**
	 * Per-player resistance to stuck blocks (cobweb, powder snow, sweet berry bush).
	 * At 1.0 resistance we skip setting stuckSpeedMultiplier so Entity.move() does not zero deltaMovement,
	 * while still resetting fallDistance so cobweb MLG saves keep working.
	 * Target: Entity.makeStuckInBlock(BlockState, Vec3) L3043-3046.
	 */
	@Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$modifyStuckInBlock(BlockState blockState, Vec3 speedMultiplier, CallbackInfo ci) {
		PlayerDreamsConfig cfg = MovementConfigHelper.configOrNull((Entity) (Object) this);
		if (cfg == null) {
			return;
		}
		double resist = Math.clamp(cfg.getDouble("stuck_resist"), 0.0, 1.0);
		if (resist <= MovementConfigHelper.EPSILON) {
			return;
		}
		this.resetFallDistance();
		if (resist < 0.9999) {
			double mx = speedMultiplier.x < 1.0 ? Mth.lerp(resist, speedMultiplier.x, 1.0) : speedMultiplier.x;
			double my = speedMultiplier.y < 1.0 ? Mth.lerp(resist, speedMultiplier.y, 1.0) : speedMultiplier.y;
			double mz = speedMultiplier.z < 1.0 ? Mth.lerp(resist, speedMultiplier.z, 1.0) : speedMultiplier.z;
			this.stuckSpeedMultiplier = new Vec3(mx, my, mz);
		}
		ci.cancel();
	}
}
