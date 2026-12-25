package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [28] Passes the interacting {@link Player} UUID from {@code BoneMealItem.useOn} into
 * {@code BoneMealItem.growCrop} so dispensers and villagers stay strictly vanilla.
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealItemMixin {
	@WrapOperation(
		method = "useOn",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/BoneMealItem;growCrop(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"
		)
	)
	private boolean dreamsmod$wrapBonemealPlayer(
		ItemStack stack, Level level, BlockPos pos, Operation<Boolean> original, UseOnContext context
	) {
		Player player = context.getPlayer();
		UUID prev = RngContextThreads.pushBonemealPlayer(player != null ? player.getUUID() : null);
		try {
			return original.call(stack, level, pos);
		} finally {
			RngContextThreads.popBonemealPlayer(prev);
		}
	}
}
