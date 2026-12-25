package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import java.util.UUID;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SignBlockEntity.class)
public abstract class SignBlockEntityReachMixin {
	@Inject(method = "playerIsTooFarAwayToEdit", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customSignKeepEdit(UUID player, CallbackInfoReturnable<Boolean> cir) {
		Boolean override = ReachLogic.overrideSignTooFarAway((SignBlockEntity) (Object) this, player);
		if (override != null) {
			cir.setReturnValue(override);
		}
	}
}
