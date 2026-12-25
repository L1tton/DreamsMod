package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.feature.rng.EyeOfEnderThrowerHolder;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * [01] Records the throwing {@link ServerPlayer}'s UUID on {@link EyeOfEnder}
 * immediately before {@code signalTo} rolls {@code surviveAfterDeath}.
 */
@Mixin(EnderEyeItem.class)
public abstract class EnderEyeItemMixin {
	@WrapOperation(
		method = "use",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/EyeOfEnder;signalTo(Lnet/minecraft/world/phys/Vec3;)V"
		)
	)
	private void dreamsmod$attachEyeThrower(
		EyeOfEnder eyeOfEnder, Vec3 target, Operation<Void> original, Level level, Player player, InteractionHand hand
	) {
		if (player instanceof ServerPlayer serverPlayer && eyeOfEnder instanceof EyeOfEnderThrowerHolder holder) {
			holder.dreamsmod$setThrower(serverPlayer.getUUID());
		}
		original.call(eyeOfEnder, target);
	}
}
