package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerReachMixin {
	@Inject(method = "isReachableBedBlock", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$customBedReach(BlockPos bedBlockPos, CallbackInfoReturnable<Boolean> cir) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		double r = ReachLogic.getBedReachRange(self);
		if (Math.abs(r - ReachLogic.VANILLA_BED_REACH) <= ReachLogic.EPS) {
			return;
		}
		Vec3 center = Vec3.atBottomCenterOf(bedBlockPos);
		double v = r * (2.0 / 3.0);
		cir.setReturnValue(
			Math.abs(self.getX() - center.x()) <= r
				&& Math.abs(self.getY() - center.y()) <= v
				&& Math.abs(self.getZ() - center.z()) <= r
		);
	}

	@WrapOperation(
		method = "startSleepInBed",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/server/level/ServerLevel;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"
		)
	)
	private <T extends Entity> List<T> dreamsmod$customBedMonsterCheck(
		ServerLevel level,
		Class<T> entityClass,
		AABB aabb,
		Predicate<? super T> filter,
		Operation<List<T>> original,
		AbstractBedBlock bedBlock,
		BlockState bedBlockState,
		BedRule rule,
		BlockPos pos
	) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		double r = ReachLogic.getBedMonsterRange(self);
		if (Math.abs(r - ReachLogic.VANILLA_BED_MONSTER_RANGE) <= ReachLogic.EPS) {
			return original.call(level, entityClass, aabb, filter);
		}
		if (r <= 0.0) {
			return List.of();
		}
		Vec3 bedCenter = Vec3.atBottomCenterOf(pos);
		double v = r * (5.0 / 8.0);
		AABB customBox = new AABB(
			bedCenter.x() - r, bedCenter.y() - v, bedCenter.z() - r,
			bedCenter.x() + r, bedCenter.y() + v, bedCenter.z() + r
		);
		return original.call(level, entityClass, customBox, filter);
	}
}
