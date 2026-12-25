package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import java.util.Optional;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.piglin.StopAdmiringIfItemTooFarAway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(StopAdmiringIfItemTooFarAway.class)
public abstract class StopAdmiringIfItemTooFarAwayReachMixin {
	@Inject(method = "create", at = @At("HEAD"), cancellable = true)
	private static void dreamsmod$customPiglinStopAdmiringRange(int maxDistanceToItem, CallbackInfoReturnable<BehaviorControl<LivingEntity>> cir) {
		cir.setReturnValue(
			BehaviorBuilder.create(
				i -> i.group(i.present(MemoryModuleType.ADMIRING_ITEM), i.registered(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM))
					.apply(i, (admiring, nearest) -> (level, body, timestamp) -> {
						if (!body.getOffhandItem().isEmpty()) {
							return false;
						}
						Optional<ItemEntity> nearestVisibleWantedItem = i.tryGet(nearest);
						if (nearestVisibleWantedItem.isPresent()) {
							ItemEntity item = nearestVisibleWantedItem.get();
							double effectiveDist = ReachLogic.getPiglinGoldWalkRange(body, item, maxDistanceToItem);
							if (item.closerThan(body, effectiveDist)) {
								return false;
							}
						}
						admiring.erase();
						return true;
					})
			)
		);
	}
}
