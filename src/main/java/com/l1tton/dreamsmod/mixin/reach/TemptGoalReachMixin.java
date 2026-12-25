package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TemptGoal.class)
public abstract class TemptGoalReachMixin {
	@Shadow
	@Final
	private TargetingConditions targetingConditions;

	@Shadow
	@Final
	protected Mob mob;

	@Shadow
	protected @Nullable Player player;

	@Shadow
	private int calmDown;

	@Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customPerPlayerTemptRange(CallbackInfoReturnable<Boolean> cir) {
		if (this.calmDown > 0 || !(this.mob.level() instanceof ServerLevel serverLevel)) {
			return;
		}
		if (!ReachLogic.anyPlayerHasCustomAnimalTempt(serverLevel)) {
			return;
		}

		double baseRange = this.mob.getAttributeValue(Attributes.TEMPT_RANGE);
		Player nearest = null;
		double bestDistSq = Double.MAX_VALUE;
		for (ServerPlayer candidate : serverLevel.players()) {
			double effRange = baseRange * ReachLogic.getAnimalTemptMultiplier(candidate);
			if (effRange <= 0.0) {
				continue;
			}
			double distSq = this.mob.distanceToSqr(candidate);
			if (distSq < bestDistSq && this.targetingConditions.copy().range(effRange).test(serverLevel, this.mob, candidate)) {
				bestDistSq = distSq;
				nearest = candidate;
			}
		}
		this.player = nearest;
		cir.setReturnValue(nearest != null);
	}
}
