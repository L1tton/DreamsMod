package com.l1tton.dreamsmod.mixin.loot;

import com.l1tton.dreamsmod.feature.loot.PiglinBarterTracker;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Tracks exact player ownership for Piglin bartering without ever leaking across players
 * or attributing dispenser/hopper-dropped unowned gold ingots to nearby target players.
 */
@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
	@Inject(method = "mobInteract", at = @At("RETURN"))
	private static void dreamsmod$trackHandGivenGold(
		ServerLevel level,
		Piglin body,
		Player player,
		InteractionHand hand,
		CallbackInfoReturnable<InteractionResult> cir
	) {
		if (cir.getReturnValue() == InteractionResult.SUCCESS) {
			((PiglinBarterTracker) body).dreamsmod$setBartererUuid(player.getUUID());
		}
	}

	@Inject(
		method = "pickUpItem",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/monster/piglin/PiglinAi;holdInOffhand(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/monster/piglin/Piglin;Lnet/minecraft/world/item/ItemStack;)V"
		)
	)
	private static void dreamsmod$trackPickedUpGold(ServerLevel level, Piglin body, ItemEntity itemEntity, CallbackInfo ci) {
		// Unconditionally overwrite: player-thrown gold always carries thrower (LivingEntity.createItemStackToDrop:3427-3428);
		// dispenser/hopper/container drops have thrower == null and MUST clear any prior UUID so they stay 100% vanilla.
		EntityReference<Entity> thrower = itemEntity.thrower;
		UUID bartererUuid = thrower != null ? thrower.getUUID() : null;
		((PiglinBarterTracker) body).dreamsmod$setBartererUuid(bartererUuid);
	}

	@Inject(method = "stopHoldingOffHandItem", at = @At("TAIL"))
	private static void dreamsmod$clearAfterBarter(ServerLevel level, Piglin body, boolean barteringEnabled, CallbackInfo ci) {
		((PiglinBarterTracker) body).dreamsmod$setBartererUuid(null);
	}

	@Inject(method = "cancelAdmiring", at = @At("TAIL"))
	private static void dreamsmod$clearOnCancelAdmiring(ServerLevel level, Piglin body, CallbackInfo ci) {
		((PiglinBarterTracker) body).dreamsmod$setBartererUuid(null);
	}
}
