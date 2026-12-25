package com.l1tton.dreamsmod.mixin.rng;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.feature.rng.RngConfigHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [05] Firework rocket boost lifetime multiplier.
 * Hooks the owner-assigning overloaded constructors AFTER {@code setOwner(owner)}
 * (in the 5-arg base constructor, {@code owner} and {@code attachedToEntity} are still null).
 */
@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin {
	@Shadow
	private int lifetime;

	@Inject(
		method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/world/item/ItemStack;)V",
		at = @At("TAIL")
	)
	private void dreamsmod$scaleOwnerLifetime(
		Level level, @Nullable Entity owner, double x, double y, double z, ItemStack sourceItemStack, CallbackInfo ci
	) {
		this.dreamsmod$applyLifetimeMultiplier(owner);
	}

	@Inject(
		method = "<init>(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/Entity;DDDZ)V",
		at = @At("TAIL")
	)
	private void dreamsmod$scaleAngledOwnerLifetime(
		Level level, ItemStack sourceItemStack, Entity owner, double x, double y, double z, boolean shotAtAngle, CallbackInfo ci
	) {
		this.dreamsmod$applyLifetimeMultiplier(owner);
	}

	@Unique
	private void dreamsmod$applyLifetimeMultiplier(@Nullable Entity owner) {
		PlayerDreamsConfig cfg = RngConfigHelper.getConfigIfTarget(owner);
		if (cfg == null) {
			return;
		}
		double mult = cfg.getDouble(RngConfigHelper.OPT_FIREWORK_BOOST_MULT);
		if (RngConfigHelper.isDefaultMultiplier(mult)) {
			return;
		}
		this.lifetime = RngConfigHelper.scalePositiveInt(this.lifetime, mult);
	}
}
