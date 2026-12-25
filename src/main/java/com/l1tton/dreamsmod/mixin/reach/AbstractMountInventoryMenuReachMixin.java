package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.Container;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractMountInventoryMenu.class)
public abstract class AbstractMountInventoryMenuReachMixin {
	@Shadow
	@Final
	protected Container mountContainer;

	@Shadow
	@Final
	protected LivingEntity mount;

	@Shadow
	protected abstract boolean hasInventoryChanged(Container container);

	@Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customMountKeepValid(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (ReachLogic.hasCustomEntityKeep(player)) {
			cir.setReturnValue(
				!this.hasInventoryChanged(this.mountContainer)
					&& this.mountContainer.stillValid(player)
					&& this.mount.isAlive()
					&& ReachLogic.isWithinEntityKeepRange(player, this.mount)
			);
		}
	}
}
