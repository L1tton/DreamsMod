package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.HudClockState;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.2: Unified 4-mode decoupling of all Hud.tickCount-bound status bar animations:
 * 1) Hunger bar jitter (extractFood)
 * 2) Low-health heart jitter (extractHearts)
 * 3) Regeneration heart wave (extractPlayerHealth heartOffsetIndex)
 * 4) Drowning empty air bubble wobble (extractAirBubbles)
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@Shadow
	@Final
	private static Identifier FOOD_EMPTY_HUNGER_SPRITE;
	@Shadow
	@Final
	private static Identifier FOOD_HALF_HUNGER_SPRITE;
	@Shadow
	@Final
	private static Identifier FOOD_FULL_HUNGER_SPRITE;
	@Shadow
	@Final
	private static Identifier FOOD_EMPTY_SPRITE;
	@Shadow
	@Final
	private static Identifier FOOD_HALF_SPRITE;
	@Shadow
	@Final
	private static Identifier FOOD_FULL_SPRITE;

	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private RandomSource healthExtractionRandom;

	@Shadow
	private int tickCount;

	@Inject(method = "tick()V", at = @At("TAIL"))
	private void dreamsmod$onHudTick(CallbackInfo ci) {
		HudClockState.onHudTick(this.minecraft.player, this.tickCount);
	}

	@ModifyArg(
		method = "extractPlayerHealth",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;setSeed(J)V"),
		index = 0
	)
	private long dreamsmod$overrideHealthRandomSeed(long vanillaSeed) {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return vanillaSeed;
		}
		String mode = HudClockState.activeMode();
		if (HudClockState.MODE_TRUE_RANDOM.equals(mode)) {
			return HudClockState.getTrueRandomTickSeed();
		}
		if (HudClockState.MODE_NORMAL.equals(mode) || HudClockState.MODE_BACKWARD.equals(mode)) {
			long offset = HudClockState.getVirtualHudTickOffset();
			if (offset != 0L) {
				return ((long) this.tickCount + offset) * 312871L;
			}
		}
		return vanillaSeed;
	}

	@WrapOperation(
		method = "extractPlayerHealth",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"
		)
	)
	private void dreamsmod$adjustRegenWaveIndex(
		Hud instance,
		GuiGraphicsExtractor graphics,
		Player player,
		int xLeft,
		int yLineBase,
		int healthRowHeight,
		int heartOffsetIndex,
		float maxHealth,
		int currentHealth,
		int oldHealth,
		int absorption,
		boolean blink,
		Operation<Void> original
	) {
		int adjustedIndex = heartOffsetIndex;
		if (heartOffsetIndex >= 0 && ClientConfigBridge.isFunctionalityEnabled()) {
			String mode = HudClockState.activeMode();
			int waveMod = Math.max(1, Mth.ceil(maxHealth + 5.0F));
			if (HudClockState.MODE_DISABLED.equals(mode)) {
				adjustedIndex = -1;
			} else if (HudClockState.MODE_TRUE_RANDOM.equals(mode)) {
				adjustedIndex = Math.floorMod(HudClockState.getRegenWaveTick(), waveMod);
			} else {
				long offset = HudClockState.getVirtualHudTickOffset();
				if (offset != 0L) {
					adjustedIndex = (int) Math.floorMod((long) this.tickCount + offset, (long) waveMod);
				}
			}
		}
		original.call(
			instance, graphics, player, xLeft, yLineBase, healthRowHeight,
			adjustedIndex, maxHealth, currentHealth, oldHealth, absorption, blink
		);
	}

	@WrapOperation(
		method = "extractHearts",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I")
	)
	private int dreamsmod$suppressLowHealthHeartJitter(RandomSource random, int bound, Operation<Integer> original) {
		if (HudClockState.isDisabled()) {
			return 0;
		}
		return original.call(random, bound);
	}

	@WrapOperation(
		method = "extractAirBubbles",
		at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Hud;tickCount:I", opcode = Opcodes.GETFIELD)
	)
	private int dreamsmod$adjustAirBubbleTickParity(Hud instance, Operation<Integer> original) {
		int vanillaTick = original.call(instance);
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return vanillaTick;
		}
		String mode = HudClockState.activeMode();
		if (HudClockState.MODE_DISABLED.equals(mode)) {
			return 1; // Odd value guarantees tickCount % 2 == 0 is false
		}
		if (HudClockState.MODE_TRUE_RANDOM.equals(mode)) {
			return vanillaTick + HudClockState.getAirPhaseSalt();
		}
		long offset = HudClockState.getVirtualHudTickOffset();
		return offset != 0L ? (int) ((long) vanillaTick + offset) : vanillaTick;
	}

	@WrapOperation(
		method = "extractAirBubbles",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextInt(I)I")
	)
	private int dreamsmod$suppressAirBubbleWobble(RandomSource random, int bound, Operation<Integer> original) {
		if (HudClockState.isDisabled()) {
			return 0;
		}
		return original.call(random, bound);
	}

	@Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$extractFoodWithMode(GuiGraphicsExtractor graphics, Player player, int yLineBase, int xRight, CallbackInfo ci) {
		if (!ClientConfigBridge.isFunctionalityEnabled()) {
			return;
		}
		String mode = HudClockState.activeMode();
		boolean overdriveHit = HudClockState.isOverdriveJitterThisTick();
		long virtualOffset = HudClockState.getVirtualHudTickOffset();

		// Fast path: untouched vanilla in Normal mode when no virtual jump or visual food delta is active
		if (HudClockState.MODE_NORMAL.equals(mode)
			&& !overdriveHit
			&& virtualOffset == 0L
			&& HudClockState.getVisualFoodDelta() == 0) {
			return;
		}

		FoodData foodData = player.getFoodData();
		int realFood = foodData.getFoodLevel();
		int displayFood = HudClockState.getDisplayFood(realFood);
		int period = displayFood * 3 + 1;

		boolean shouldJitter;
		if (HudClockState.MODE_DISABLED.equals(mode)) {
			shouldJitter = false;
		} else if (HudClockState.MODE_TRUE_RANDOM.equals(mode)) {
			shouldJitter = foodData.getSaturationLevel() <= 0.0F
				&& Math.floorMod((long) this.tickCount + HudClockState.getFoodPhaseSalt(), (long) period) == 0L;
		} else if (overdriveHit && HudClockState.MODE_BACKWARD.equals(mode)) {
			// High-frequency (> 50%) overdrive: virtualHudTickOffset was aligned onto a future divisible tick,
			// so healthExtractionRandom already holds that exact future effectiveTick * 312871L deterministic pattern.
			shouldJitter = true;
		} else {
			// Authentic vanilla deterministic modulo rule driven by jumped effectiveTick = tickCount + virtualOffset
			long effectiveTick = (long) this.tickCount + virtualOffset;
			shouldJitter = foodData.getSaturationLevel() <= 0.0F
				&& Math.floorMod(effectiveTick, (long) period) == 0L;
		}

		boolean hasHunger = player.hasEffect(MobEffects.HUNGER);
		Identifier empty = hasHunger ? FOOD_EMPTY_HUNGER_SPRITE : FOOD_EMPTY_SPRITE;
		Identifier half = hasHunger ? FOOD_HALF_HUNGER_SPRITE : FOOD_HALF_SPRITE;
		Identifier full = hasHunger ? FOOD_FULL_HUNGER_SPRITE : FOOD_FULL_SPRITE;

		for (int i = 0; i < 10; i++) {
			int yo = yLineBase;
			if (shouldJitter) {
				yo += this.healthExtractionRandom.nextInt(3) - 1;
			}
			int xo = xRight - i * 8 - 9;
			graphics.blitSprite(GuiPipeline.TEXTURED, empty, xo, yo, 9, 9);
			if (i * 2 + 1 < displayFood) {
				graphics.blitSprite(GuiPipeline.TEXTURED, full, xo, yo, 9, 9);
			}
			if (i * 2 + 1 == displayFood) {
				graphics.blitSprite(GuiPipeline.TEXTURED, half, xo, yo, 9, 9);
			}
		}

		ci.cancel();
	}
}
