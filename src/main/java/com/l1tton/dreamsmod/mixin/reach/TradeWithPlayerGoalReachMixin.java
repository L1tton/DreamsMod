package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TradeWithPlayerGoal.class)
public abstract class TradeWithPlayerGoalReachMixin {
	@Shadow
	@Final
	private AbstractVillager mob;

	@Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customWanderingTraderKeepDist(CallbackInfoReturnable<Boolean> cir) {
		Player trader = this.mob.getTradingPlayer();
		if (trader == null || !ReachLogic.hasCustomEntityKeep(trader)) {
			return;
		}
		if (!this.mob.isAlive() || this.mob.isInWater() || !this.mob.onGround() || this.mob.wasHurtRecently()) {
			cir.setReturnValue(false);
			return;
		}
		cir.setReturnValue(ReachLogic.isWithinWanderingTraderDistance(this.mob, trader));
	}
}
