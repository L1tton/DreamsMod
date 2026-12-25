package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
public abstract class AbstractVillagerReachMixin {
	@Shadow
	public abstract @Nullable Player getTradingPlayer();

	@Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customVillagerKeepValid(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (ReachLogic.hasCustomEntityKeep(player)) {
			AbstractVillager self = (AbstractVillager) (Object) this;
			cir.setReturnValue(this.getTradingPlayer() == player && self.isAlive() && ReachLogic.isWithinEntityKeepRange(player, self));
		}
	}
}
