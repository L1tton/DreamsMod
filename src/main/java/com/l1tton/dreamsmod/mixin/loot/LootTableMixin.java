package com.l1tton.dreamsmod.mixin.loot;

import com.l1tton.dreamsmod.feature.loot.LootOverrideManager;
import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Single zero-restart runtime entry point for all MC 26.4 loot generation
 * (entities, blocks, chests, piglin bartering, fishing, archaeology, vaults, shearing, gifts, nested tables).
 */
@Mixin(LootTable.class)
public abstract class LootTableMixin {
	@Inject(
		method = "getRandomItemsRaw(Lnet/minecraft/world/level/storage/loot/LootContext;Ljava/util/function/Consumer;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void dreamsmod$redirectToPlayerOverride(LootContext context, Consumer<ItemStack> output, CallbackInfo ci) {
		LootTable self = (LootTable) (Object) this;
		LootTable override = LootOverrideManager.resolveOverrideTable(self, context);
		if (override != null && override != self) {
			override.getRandomItemsRaw(context, output);
			ci.cancel();
		}
	}
}
