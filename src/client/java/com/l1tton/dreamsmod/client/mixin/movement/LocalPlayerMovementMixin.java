package com.l1tton.dreamsmod.client.mixin.movement;

import com.l1tton.dreamsmod.client.feature.movement.EdgeJumpHelper;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.feature.movement.MovementConfigHelper;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Abilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMovementMixin {
	@Shadow
	protected abstract boolean isControlledCamera();

	/**
	 * 1.1 Dream #2: Block-edge automatic jumping at LocalPlayer.applyInput() TAIL (L724-737).
	 * Runs after creative double-tap fly (L863-885), elytra rising-edge (L887-889), and vanilla
	 * this.jumping = this.input.keyPresses.jump() (L729), and before LivingEntity.aiStep() L3070-3089.
	 */
	@Inject(method = "applyInput", at = @At("TAIL"))
	private void dreamsmod$triggerEdgeAutoJump(CallbackInfo ci) {
		if (!this.isControlledCamera()) {
			return;
		}
		LocalPlayer self = (LocalPlayer) (Object) this;
		if (EdgeJumpHelper.shouldTriggerEdgeJump(self)) {
			self.noJumpDelay = 0;
			self.setJumping(true);
		}
	}

	/**
	 * Creative vertical flying speed override (zero NBT mutation).
	 * Target: LocalPlayer.aiStep() L914 (inputYa * abilities.getFlyingSpeed() * 3.0F).
	 */
	@WrapOperation(
		method = "aiStep",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Abilities;getFlyingSpeed()F")
	)
	private float dreamsmod$overrideCreativeVerticalFlySpeed(Abilities abilities, Operation<Float> original) {
		if (ClientConfigBridge.isFunctionalityEnabled()) {
			float flySpd = ClientConfigBridge.getConfig().getFloat("creative_fly_spd");
			if (MovementConfigHelper.differs(flySpd, 0.05)) {
				return flySpd;
			}
		}
		return original.call(abilities);
	}

	/**
	 * Item-use movement speed retention override (preserves 26.4 spears at 1.0F).
	 * Target: LocalPlayer.itemUseSpeedMultiplier() L592-594.
	 */
	@ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
	private float dreamsmod$modifyItemUseSpeed(float original) {
		if (ClientConfigBridge.isFunctionalityEnabled() && original < 1.0F) {
			float configured = ClientConfigBridge.getConfig().getFloat("item_use_spd");
			if (MovementConfigHelper.differs(configured, 0.20)) {
				return Math.max(original, configured);
			}
		}
		return original;
	}
}
