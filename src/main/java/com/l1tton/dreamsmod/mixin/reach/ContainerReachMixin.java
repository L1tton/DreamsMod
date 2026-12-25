package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Container.class)
public interface ContainerReachMixin {
	@Inject(
		method = "stillValidBlockEntity(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/player/Player;F)Z",
		at = @At("HEAD"),
		cancellable = true
	)
	private static void dreamsmod$customBlockEntityKeepValid(
		BlockEntity blockEntity, Player player, float distanceBuffer, CallbackInfoReturnable<Boolean> cir
	) {
		if (ReachLogic.hasCustomBlockKeep(player)) {
			Level level = blockEntity.getLevel();
			BlockPos worldPosition = blockEntity.getBlockPos();
			if (level == null || !level.isLoaded(worldPosition) || level.getBlockEntity(worldPosition) != blockEntity) {
				cir.setReturnValue(false);
			} else {
				cir.setReturnValue(ReachLogic.isWithinBlockKeepRange(player, worldPosition, distanceBuffer));
			}
		}
	}
}
