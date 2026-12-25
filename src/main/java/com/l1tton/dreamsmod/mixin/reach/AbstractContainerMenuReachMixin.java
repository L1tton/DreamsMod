package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuReachMixin {
	@Inject(
		method = "stillValid(Lnet/minecraft/world/inventory/ContainerLevelAccess;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/block/Block;)Z",
		at = @At("HEAD"),
		cancellable = true
	)
	private static void dreamsmod$customBlockKeepValid(
		ContainerLevelAccess access, Player player, Block block, CallbackInfoReturnable<Boolean> cir
	) {
		if (ReachLogic.hasCustomBlockKeep(player)) {
			cir.setReturnValue(
				access.evaluate((level, pos) -> level.isLoaded(pos) && level.getBlockState(pos).is(block) && ReachLogic.isWithinBlockKeepRange(player, pos, 4.0), true)
			);
		}
	}
}
