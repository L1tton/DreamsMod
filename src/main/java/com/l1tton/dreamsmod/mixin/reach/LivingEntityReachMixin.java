package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.AttackRange;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityReachMixin {
	@Inject(method = "getAttackRangeWith", at = @At("RETURN"), cancellable = true)
	private void dreamsmod$adjustAttackRange(ItemStack weaponItem, CallbackInfoReturnable<AttackRange> cir) {
		LivingEntity self = (LivingEntity) (Object) this;
		AttackRange raw = cir.getReturnValue();
		if (raw == null) {
			return;
		}
		if (weaponItem.get(DataComponents.ATTACK_RANGE) != null) {
			AttackRange adjusted = ReachLogic.adjustItemAttackRange(self, raw);
			if (adjusted != raw) {
				cir.setReturnValue(adjusted);
			}
			return;
		}
		float marginExtra = ReachLogic.getHitboxMarginExtra(self);
		if (marginExtra > 1.0E-5F) {
			cir.setReturnValue(
				new AttackRange(
					raw.minReach(),
					raw.maxReach(),
					raw.minCreativeReach(),
					raw.maxCreativeReach(),
					raw.hitboxMargin() + marginExtra,
					raw.mobFactor()
				)
			);
		}
	}
}
