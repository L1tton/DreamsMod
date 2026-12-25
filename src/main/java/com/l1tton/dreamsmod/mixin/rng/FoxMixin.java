package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [18] Wild fox naturally holding an Emerald probability (vanilla 1.0% = 20% * 5%).
 * Uses lock-free async player snapshot because {@code Fox.finalizeSpawn} may execute during chunk generation.
 */
@Mixin(Fox.class)
public abstract class FoxMixin {
	@Inject(method = "populateDefaultEquipmentSlots", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$modifyFoxEmeraldChance(RandomSource random, DifficultyInstance difficulty, CallbackInfo ci) {
		Fox self = (Fox) (Object) this;
		if (self.level().isClientSide()) {
			return;
		}
		PlayerDreamsConfig cfg = RngConfigHelper.getNearestTargetConfigAsync(
			self.level().dimension(), self.getX(), self.getY(), self.getZ(), RngConfigHelper.PROXIMITY_RADIUS
		);
		if (cfg == null) {
			return;
		}
		double emeraldPercent = cfg.getDouble(RngConfigHelper.OPT_FOX_EMERALD_CHANCE);
		if (RngConfigHelper.isDefaultPercent(emeraldPercent, 1.0)) {
			return;
		}
		double emeraldProb = RngConfigHelper.clampProb(emeraldPercent / 100.0);
		if (random.nextDouble() < emeraldProb) {
			self.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.EMERALD));
		} else if (random.nextFloat() < 0.19F) {
			// Preserve exact vanilla distribution for the remaining 19% non-emerald mouth items.
			float odds = random.nextFloat() * 0.95F;
			ItemStack heldInMouth;
			if (odds < 0.15F) {
				heldInMouth = new ItemStack(Items.EGG);
			} else if (odds < 0.35F) {
				heldInMouth = random.nextBoolean() ? new ItemStack(Items.RABBIT_FOOT) : new ItemStack(Items.RABBIT_HIDE);
			} else if (odds < 0.55F) {
				heldInMouth = new ItemStack(Items.WHEAT);
			} else if (odds < 0.75F) {
				heldInMouth = new ItemStack(Items.LEATHER);
			} else {
				heldInMouth = new ItemStack(Items.FEATHER);
			}
			self.setItemSlot(EquipmentSlot.MAINHAND, heldInMouth);
		}
		ci.cancel();
	}
}
