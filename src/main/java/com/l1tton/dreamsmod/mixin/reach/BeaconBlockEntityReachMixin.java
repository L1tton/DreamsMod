package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconBlockEntityReachMixin {
	@WrapOperation(
		method = "applyEffects",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"
		)
	)
	private static <T extends Entity> List<T> dreamsmod$customPerPlayerBeaconRange(
		Level level,
		Class<T> entityClass,
		AABB vanillaBox,
		Operation<List<T>> original,
		Level outerLevel,
		BlockPos worldPosition,
		int levels,
		@Nullable Holder<MobEffect> primaryPower,
		@Nullable Holder<MobEffect> secondaryPower
	) {
		if (!(level instanceof ServerLevel serverLevel) || !ReachLogic.anyPlayerHasCustomBeaconConduitMultiplier(serverLevel)) {
			return original.call(level, entityClass, vanillaBox);
		}
		double vanillaRange = levels * 10 + 10;
		double maxMult = ReachLogic.getMaxBeaconConduitMultiplier(serverLevel);
		AABB searchBox = new AABB(worldPosition).inflate(vanillaRange * maxMult).expandTowards(0.0, level.getHeight(), 0.0);
		List<T> candidates = original.call(level, entityClass, searchBox);
		List<T> filtered = new ArrayList<>(candidates.size());
		for (T entity : candidates) {
			if (entity instanceof Player player) {
				double mult = ReachLogic.getBeaconConduitMultiplier(player);
				double personalRange = vanillaRange * mult;
				if (personalRange > 0.0) {
					AABB personalBox = new AABB(worldPosition).inflate(personalRange).expandTowards(0.0, level.getHeight(), 0.0);
					if (personalBox.intersects(player.getBoundingBox())) {
						filtered.add(entity);
					}
				}
			}
		}
		return filtered;
	}
}
