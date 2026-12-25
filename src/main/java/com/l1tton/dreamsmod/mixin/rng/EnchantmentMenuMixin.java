package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [13] Captures {@code inventory.player} on {@link EnchantmentMenu} construction so both
 * {@code slotsChanged} preview and {@code clickMenuButton} execution share identical target-player context.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin {
	@Unique
	private @Nullable Player dreamsmod$player;

	@Inject(
		method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
		at = @At("TAIL")
	)
	private void dreamsmod$capturePlayer(int containerId, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
		this.dreamsmod$player = inventory.player;
	}

	@WrapOperation(
		method = "getEnchantmentList",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;selectEnchantment(Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/item/ItemStack;ILjava/util/stream/Stream;)Ljava/util/List;"
		)
	)
	private List<EnchantmentInstance> dreamsmod$wrapSelectEnchantment(
		RandomSource random,
		ItemStack itemStack,
		int enchantmentCost,
		Stream<Holder<Enchantment>> source,
		Operation<List<EnchantmentInstance>> original
	) {
		UUID prev = RngContextThreads.pushEnchantingPlayer(this.dreamsmod$player != null ? this.dreamsmod$player.getUUID() : null);
		try {
			return original.call(random, itemStack, enchantmentCost, source);
		} finally {
			RngContextThreads.popEnchantingPlayer(prev);
		}
	}
}
