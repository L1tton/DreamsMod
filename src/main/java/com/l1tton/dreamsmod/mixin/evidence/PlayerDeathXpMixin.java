package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.PlayerDeathXpHandler;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.6.2: Intercepts {@code LivingEntity.dropExperience} (not overridden by Player/ServerPlayer in MC 26.4)
 * to implement the three-mode {@code death_xp} option strictly for target {@link ServerPlayer}s.
 */
@Mixin(LivingEntity.class)
public abstract class PlayerDeathXpMixin {
	@Inject(
		method = "dropExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/Entity;)V",
		at = @At("HEAD"),
		cancellable = true
	)
	private void dreamsmod$handlePlayerDeathExperience(ServerLevel level, @Nullable Entity killer, CallbackInfo ci) {
		if (!((Object) this instanceof ServerPlayer player)) {
			return;
		}
		if (PlayerDeathXpHandler.handlePlayerDeathExperience(player, level)) {
			ci.cancel();
		}
	}
}
