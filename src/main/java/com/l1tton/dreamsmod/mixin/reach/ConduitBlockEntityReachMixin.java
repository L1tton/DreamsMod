package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ConduitBlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ConduitBlockEntity.class)
public abstract class ConduitBlockEntityReachMixin {
	@Inject(method = "applyEffects", at = @At("HEAD"), cancellable = true)
	private static void dreamsmod$customPerPlayerConduitRange(Level level, BlockPos worldPosition, List<BlockPos> effectBlocks, CallbackInfo ci) {
		if (!(level instanceof ServerLevel serverLevel) || !ReachLogic.anyPlayerHasCustomBeaconConduitMultiplier(serverLevel)) {
			return;
		}
		ci.cancel();

		int effectRange = effectBlocks.size() / 7 * 16;
		if (effectRange <= 0) {
			return;
		}
		double maxMult = ReachLogic.getMaxBeaconConduitMultiplier(serverLevel);
		int x = worldPosition.getX();
		int y = worldPosition.getY();
		int z = worldPosition.getZ();
		AABB searchBox = new AABB(x, y, z, x + 1, y + 1, z + 1)
			.inflate(effectRange * maxMult)
			.expandTowards(0.0, level.getHeight(), 0.0);
		List<Player> players = level.getEntitiesOfClass(Player.class, searchBox);
		for (Player player : players) {
			double personalRange = effectRange * ReachLogic.getBeaconConduitMultiplier(player);
			if (personalRange > 0.0 && worldPosition.closerThan(player.blockPosition(), personalRange) && player.isInWaterOrRain()) {
				player.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 260, 0, true, true));
			}
		}
	}
}
