package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Evidence 2.6.3: Guarantees that a target player's very first mined gravel block in a world
 * (persisted in {@code data/dreamsmod/state.dat}) never drops flint, replacing any flint drop
 * with gravel on a fresh mutable copy (safe against {@code Collections.emptyList()} and compatible with loot overrides).
 */
@Mixin(Block.class)
public abstract class GravelFirstDropMixin {
	@Inject(
		method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemInstance;)Ljava/util/List;",
		at = @At("RETURN"),
		cancellable = true
	)
	private static void dreamsmod$preventFirstGravelFlint(
		BlockState state,
		ServerLevel level,
		BlockPos pos,
		@Nullable BlockEntity blockEntity,
		@Nullable Entity breaker,
		ItemInstance tool,
		CallbackInfoReturnable<List<ItemStack>> cir
	) {
		if (!state.is(Blocks.GRAVEL) || !(breaker instanceof ServerPlayer player)) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null || !cfg.getBool("gravel_flint")) {
			return;
		}
		if (!TargetPlayerManager.markMinedFirstGravel(player.getUUID())) {
			return;
		}

		List<ItemStack> drops = cir.getReturnValue();
		if (drops == null || drops.isEmpty()) {
			return;
		}

		boolean hasFlint = false;
		for (ItemStack stack : drops) {
			if (stack.is(Items.FLINT)) {
				hasFlint = true;
				break;
			}
		}
		if (!hasFlint) {
			return;
		}

		List<ItemStack> mutable = new ArrayList<>(drops.size());
		for (ItemStack stack : drops) {
			if (stack.is(Items.FLINT)) {
				mutable.add(new ItemStack(Items.GRAVEL, stack.getCount()));
			} else {
				mutable.add(stack);
			}
		}
		cir.setReturnValue(mutable);
	}
}
