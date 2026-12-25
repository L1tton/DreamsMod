package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCombinerMenu.class)
public abstract class ItemCombinerMenuReachMixin {
	@Shadow
	@Final
	protected ContainerLevelAccess access;

	@Shadow
	protected abstract boolean isValidBlock(BlockState state);

	@Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customCombinerKeepValid(Player player, CallbackInfoReturnable<Boolean> cir) {
		if (ReachLogic.hasCustomBlockKeep(player)) {
			cir.setReturnValue(
				this.access.evaluate((level, pos) -> level.isLoaded(pos) && this.isValidBlock(level.getBlockState(pos)) && ReachLogic.isWithinBlockKeepRange(player, pos, 4.0), true)
			);
		}
	}
}
