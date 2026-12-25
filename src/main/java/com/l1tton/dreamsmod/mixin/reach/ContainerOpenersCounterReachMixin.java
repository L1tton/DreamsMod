package com.l1tton.dreamsmod.mixin.reach;

import com.l1tton.dreamsmod.feature.reach.ReachLogic;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.ContainerOpenersCounter;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ContainerOpenersCounter.class)
public abstract class ContainerOpenersCounterReachMixin {
	@Shadow
	private int openCount;

	@Shadow
	public abstract boolean isOwnContainer(Player player);

	/**
	 * Preserves remote target players who keep a block container open beyond vanilla range without expanding
	 * the shared AABB search box (so 26.4 {@code CopperGolemAi} scanning is unaffected).
	 */
	@Inject(method = "getEntitiesWithContainerOpen", at = @At("RETURN"))
	private void dreamsmod$includeRemoteTargetOpeners(Level level, BlockPos pos, CallbackInfoReturnable<List<ContainerUser>> cir) {
		if (!(level instanceof ServerLevel serverLevel)) {
			return;
		}
		List<ContainerUser> users = cir.getReturnValue();
		for (ServerPlayer player : serverLevel.players()) {
			if (!player.isSpectator()
				&& ReachLogic.hasCustomBlockKeep(player)
				&& this.isOwnContainer(player)
				&& !users.contains(player)
				&& ReachLogic.isWithinBlockKeepRange(player, pos, 4.0)) {
				users.add(player);
			}
		}
	}

	/**
	 * Prevents {@code openCount} from ever underflowing to -1 (which breaks chest lid animation and trapped chest
	 * redstone until chunk reload) if a remote opener closed right after toggling keep-open off.
	 */
	@Inject(method = "decrementOpeners", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$guardOpenCountUnderflow(LivingEntity entity, Level level, BlockPos pos, BlockState blockState, CallbackInfo ci) {
		if (this.openCount <= 0) {
			ci.cancel();
		}
	}
}
