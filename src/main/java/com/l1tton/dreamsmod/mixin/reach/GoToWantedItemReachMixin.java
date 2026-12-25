package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.mojang.datafixers.kinds.K1;
import java.util.function.Predicate;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.GoToWantedItem;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.behavior.declarative.MemoryAccessor;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GoToWantedItem.class)
public abstract class GoToWantedItemReachMixin {
	@Inject(
		method = "create(Ljava/util/function/Predicate;FZI)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;",
		at = @At("HEAD"),
		cancellable = true
	)
	private static <E extends LivingEntity> void dreamsmod$customPiglinGoldWalkRange(
		Predicate<E> predicate,
		float speedModifier,
		boolean interruptOngoingWalk,
		int maxDistToWalk,
		CallbackInfoReturnable<BehaviorControl<E>> cir
	) {
		cir.setReturnValue(
			BehaviorBuilder.create(i -> {
				BehaviorBuilder<E, ? extends MemoryAccessor<? extends K1, WalkTarget>> walkCondition = interruptOngoingWalk
					? i.registered(MemoryModuleType.WALK_TARGET)
					: i.absent(MemoryModuleType.WALK_TARGET);
				return i.group(
						i.registered(MemoryModuleType.LOOK_TARGET),
						walkCondition,
						i.present(MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM),
						i.registered(MemoryModuleType.ITEM_PICKUP_COOLDOWN_TICKS)
					)
					.apply(
						i,
						(lookTarget, walkTarget, wantedItem, cooldown) -> (level, body, timestamp) -> {
							ItemEntity item = i.get(wantedItem);
							double effectiveDist = ReachLogic.getPiglinGoldWalkRange(body, item, maxDistToWalk);
							if (i.tryGet(cooldown).isEmpty()
								&& predicate.test(body)
								&& item.closerThan(body, effectiveDist)
								&& body.level().getWorldBorder().isWithinBounds(item.blockPosition())
								&& body.canPickUpLoot()) {
								WalkTarget target = new WalkTarget(new EntityTracker(item, false), speedModifier, 0);
								lookTarget.set(new EntityTracker(item, true));
								walkTarget.set(target);
								return true;
							}
							return false;
						}
					);
			})
		);
	}
}
