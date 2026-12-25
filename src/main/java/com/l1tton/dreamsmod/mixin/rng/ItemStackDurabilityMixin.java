package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [09] Passes the owning {@link ServerPlayer} UUID from {@code ItemStack.processDurabilityChange}
 * into {@code EnchantmentHelper.processDurabilityChange -> RemoveBinomial.process}.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackDurabilityMixin {
	@WrapOperation(
		method = "processDurabilityChange",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processDurabilityChange(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;I)I"
		)
	)
	private int dreamsmod$wrapDurabilityPlayer(
		ServerLevel serverLevel,
		ItemStack itemStack,
		int amount,
		Operation<Integer> original,
		int rawAmount,
		ServerLevel levelArg,
		@Nullable ServerPlayer player
	) {
		UUID prev = RngContextThreads.pushDurabilityPlayer(player != null ? player.getUUID() : null);
		try {
			return original.call(serverLevel, itemStack, amount);
		} finally {
			RngContextThreads.popDurabilityPlayer(prev);
		}
	}
}
