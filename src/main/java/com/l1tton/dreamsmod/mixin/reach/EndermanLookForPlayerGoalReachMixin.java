package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "net.minecraft.world.entity.monster.Enderman$EndermanLookForPlayerGoal")
public abstract class EndermanLookForPlayerGoalReachMixin {
	@Shadow
	@Final
	private Enderman enderman;

	@Shadow
	private @Nullable Player pendingTarget;

	@Shadow
	@Final
	private TargetingConditions startAggroTargetConditions;

	/**
	 * When any online target player raises {@code enderman_stare_range} beyond vanilla FOLLOW_RANGE (64.0),
	 * evaluates each player with their own personal stare range so hunters beyond 64.0 are never aggroed.
	 */
	@Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customEndermanExtendedStareScan(CallbackInfoReturnable<Boolean> cir) {
		if (!(this.enderman.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		double baseFollow = this.enderman.getAttributeValue(Attributes.FOLLOW_RANGE);
		boolean needsExtendedScan = false;
		for (ServerPlayer sp : serverLevel.players()) {
			if (TargetPlayerManager.isTarget(sp) && ReachLogic.getEndermanStareRange(sp) > baseFollow + ReachLogic.EPS) {
				needsExtendedScan = true;
				break;
			}
		}
		if (!needsExtendedScan) {
			return;
		}

		Player best = null;
		double bestDistSq = Double.MAX_VALUE;
		for (ServerPlayer candidate : serverLevel.players()) {
			double effRange = TargetPlayerManager.isTarget(candidate)
				? Math.max(baseFollow, ReachLogic.getEndermanStareRange(candidate))
				: baseFollow;
			if (effRange <= 0.0) {
				continue;
			}
			double distSq = this.enderman.distanceToSqr(candidate);
			if (distSq < bestDistSq && this.startAggroTargetConditions.copy().range(effRange).test(serverLevel, this.enderman, candidate)) {
				bestDistSq = distSq;
				best = candidate;
			}
		}
		this.pendingTarget = best;
		cir.setReturnValue(best != null);
	}

	@ModifyConstant(method = "tick", constant = @Constant(doubleValue = 256.0))
	private double dreamsmod$customEndermanChaseTeleportRangeSqr(double vanilla) {
		double r = ReachLogic.getEndermanFreezeRange(this.enderman.getTarget());
		if (Math.abs(r - ReachLogic.VANILLA_ENDERMAN_FREEZE) <= ReachLogic.EPS) {
			return vanilla;
		}
		return r * r;
	}
}
