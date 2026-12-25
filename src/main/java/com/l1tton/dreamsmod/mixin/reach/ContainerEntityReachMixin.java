package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ContainerEntity.class)
public interface ContainerEntityReachMixin {
	@Inject(method = "isChestVehicleStillValid", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customChestVehicleKeepValid(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (ReachLogic.hasCustomEntityKeep(player)) {
			ContainerEntity self = (ContainerEntity) (Object) this;
			cir.setReturnValue(!self.isRemoved() && ReachLogic.isWithinEntityKeepRange(player, self.getBoundingBox()));
		}
	}
}
