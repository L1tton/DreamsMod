package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import com.l1tton.dreamsmod.feature.rng.RngContextThreads;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [12] Grindstone disenchant XP return multiplier (targets {@code GrindstoneMenu$4}, the result slot).
 */
@Mixin(targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneMenuResultSlotMixin {
	@WrapOperation(
		method = "onTake",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/inventory/ContainerLevelAccess;execute(Ljava/util/function/BiConsumer;)V"
		)
	)
	private void dreamsmod$wrapGrindstonePlayer(
		ContainerLevelAccess access,
		BiConsumer<Level, BlockPos> action,
		Operation<Void> original,
		Player player,
		ItemStack carried
	) {
		UUID prev = RngContextThreads.pushGrindstonePlayer(player != null ? player.getUUID() : null);
		try {
			original.call(access, action);
		} finally {
			RngContextThreads.popGrindstonePlayer(prev);
		}
	}

	@ModifyReturnValue(method = "getExperienceAmount", at = @At("RETURN"))
	private int dreamsmod$scaleGrindstoneXp(int original) {
		if (original <= 0) {
			return original;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(RngContextThreads.currentGrindstonePlayer());
		if (cfg == null) {
			return original;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_GRINDSTONE_XP_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return original;
		}
		return RngConfigHelper.scalePositiveInt(original, mult);
	}
}
