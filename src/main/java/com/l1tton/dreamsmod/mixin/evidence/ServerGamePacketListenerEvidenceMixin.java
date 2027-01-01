package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CloseAnomalyTracker;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Evidence 2.5: Hooks active container close, container clicks, and recipe placements
 * strictly on the main server thread (after PacketUtils.ensureRunningOnSameThread).
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerEvidenceMixin {
	@Shadow
	public ServerPlayer player;

	@WrapOperation(
		method = "handleContainerClose",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;doCloseContainer()V")
	)
	private void dreamsmod$onActiveContainerClose(ServerPlayer serverPlayer, Operation<Void> original) {
		CloseAnomalyTracker.PendingCloseContext ctx = CloseAnomalyTracker.beforeActiveClose(serverPlayer);
		original.call(serverPlayer);
		CloseAnomalyTracker.afterActiveClose(serverPlayer, ctx);
	}

	@WrapOperation(
		method = "handleContainerClick",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;clicked(IILnet/minecraft/world/inventory/ContainerInput;Lnet/minecraft/world/entity/player/Player;)V"
		)
	)
	private void dreamsmod$trackContainerClickDiff(
		AbstractContainerMenu menu,
		int slotIndex,
		int buttonNum,
		ContainerInput containerInput,
		Player clickingPlayer,
		Operation<Void> original
	) {
		ItemStack[] before = CloseAnomalyTracker.captureExternalSlotSnapshot(this.player);
		CloseAnomalyTracker.FurnaceClickPreState furnaceBefore = CloseAnomalyTracker.captureFurnaceClickSnapshot(this.player);
		original.call(menu, slotIndex, buttonNum, containerInput, clickingPlayer);
		CloseAnomalyTracker.recordExternalSlotDiff(this.player, before);
		CloseAnomalyTracker.recordFurnaceResultTake(this.player, furnaceBefore);
	}

	@WrapOperation(
		method = "handlePlaceRecipe",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/RecipeBookMenu;handlePlacement(ZZLnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/player/Inventory;)Lnet/minecraft/world/inventory/RecipeBookMenu$PostPlaceAction;"
		)
	)
	private RecipeBookMenu.PostPlaceAction dreamsmod$trackPlaceRecipeDiff(
		RecipeBookMenu menu,
		boolean useMaxItems,
		boolean isCreative,
		RecipeHolder<?> recipe,
		ServerLevel level,
		Inventory inventory,
		Operation<RecipeBookMenu.PostPlaceAction> original
	) {
		ItemStack[] before = CloseAnomalyTracker.captureExternalSlotSnapshot(this.player);
		RecipeBookMenu.PostPlaceAction action = original.call(menu, useMaxItems, isCreative, recipe, level, inventory);
		CloseAnomalyTracker.recordExternalSlotDiff(this.player, before);
		return action;
	}
}
