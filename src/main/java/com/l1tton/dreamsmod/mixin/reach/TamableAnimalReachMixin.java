package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import net.minecraft.world.entity.TamableAnimal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(TamableAnimal.class)
public abstract class TamableAnimalReachMixin {
	@ModifyConstant(method = "shouldTryTeleportToOwner", constant = @Constant(doubleValue = 144.0))
	private double dreamsmod$customPetTeleportDistSqr(double vanilla) {
		return ReachLogic.getPetTeleportDistSqr(((TamableAnimal) (Object) this).getOwner());
	}
}
