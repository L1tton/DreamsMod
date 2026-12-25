package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enderman.class)
public abstract class EndermanReachMixin {
	@Inject(method = "isBeingStaredBy", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customEndermanStareRange(Player player, CallbackInfoReturnable<Boolean> cir) {
		Enderman self = (Enderman) (Object) this;
		if (TargetPlayerManager.isEffectiveTarget(player)) {
			double stareRange = ReachLogic.getEndermanStareRange(player);
			if (stareRange <= 0.0) {
				cir.setReturnValue(false);
				return;
			}
			if (Math.abs(stareRange - ReachLogic.VANILLA_ENDERMAN_STARE) > ReachLogic.EPS
				&& self.distanceToSqr(player) > stareRange * stareRange) {
				cir.setReturnValue(false);
			}
		} else {
			double vanillaFollow = self.getAttributeValue(Attributes.FOLLOW_RANGE);
			if (self.distanceToSqr(player) > vanillaFollow * vanillaFollow) {
				cir.setReturnValue(false);
			}
		}
	}
}
