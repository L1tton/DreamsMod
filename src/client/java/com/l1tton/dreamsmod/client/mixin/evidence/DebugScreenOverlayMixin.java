package com.l1tton.dreamsmod.client.mixin.evidence;

import com.l1tton.dreamsmod.client.feature.evidence.EvidenceClientController;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.client.gui.components.debug.DebugColumn;
import net.minecraft.client.gui.components.debug.DebugGroupContents;
import net.minecraft.client.gui.components.debug.DebugGroups;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.6.4: Recording-mod compact small F3 overlay (Dream HUD / F3 Lite):
 * - Strips ~90% of vanilla F3 lines (Day count, fabric tag, chunk, biome, right column, help footer)
 * - Displays only top-left compact XYZ + unwrapped continuously accumulating Yaw / Pitch
 * - Continuous float scaling (0.40x..1.00x, Dream default 0.65x)
 * - Single-frame 360*k Yaw unwind back to [-180, 180) on F3 close/reopen or 2.5 container close anomaly
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	private Font font;

	@Shadow
	@Final
	private DebugColumn leftColumn;

	@Shadow
	@Final
	private DebugColumn rightColumn;

	@Unique
	private boolean dreamsmod$wasOverlayVisible = false;

	@Unique
	private float dreamsmod$f3YawTurnBase = 0.0F;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void dreamsmod$extractDreamCompactF3(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		boolean dreamF3 = EvidenceClientController.isDreamF3Enabled();
		if (!dreamF3) {
			this.dreamsmod$wasOverlayVisible = false;
			return;
		}

		if (!this.minecraft.isGameLoadFinished()
			|| (this.minecraft.gui.hud.isHidden() && this.minecraft.gui.screen() == null)) {
			this.dreamsmod$wasOverlayVisible = false;
			return;
		}

		boolean overlayVisible = this.minecraft.debugEntries.isOverlayVisible();
		if (!overlayVisible) {
			this.dreamsmod$wasOverlayVisible = false;
			return;
		}

		Entity cameraEntity = this.minecraft.getCameraEntity();
		boolean resetRequested = EvidenceClientController.consumeF3YawResetRequest();
		if (cameraEntity != null && (!this.dreamsmod$wasOverlayVisible || resetRequested)) {
			// Unwind accumulated 360*k rotations back into [-180, 180) (e.g. 408.5 -> 48.5)
			float currentYRot = cameraEntity.getYRot();
			this.dreamsmod$f3YawTurnBase = currentYRot - Mth.wrapDegrees(currentYRot);
		}
		this.dreamsmod$wasOverlayVisible = true;

		graphics.nextStratum();
		ProfilerFiller profiler = Profiler.get();
		profiler.push("debug");

		float scale = EvidenceClientController.getDreamF3Scale();
		graphics.pose().pushMatrix();
		graphics.pose().scale(scale, scale);
		int scaledScreenWidth = Math.max(1, Mth.floor(graphics.guiWidth() / scale));

		this.leftColumn.newFrame();
		this.rightColumn.newFrame();

		if (cameraEntity != null) {
			float unwrappedYaw = cameraEntity.getYRot() - this.dreamsmod$f3YawTurnBase;
			float pitch = Mth.wrapDegrees(cameraEntity.getXRot());
			Direction direction = cameraEntity.getDirection();
			String faceString = switch (direction) {
				case NORTH -> "Towards negative Z";
				case SOUTH -> "Towards positive Z";
				case WEST -> "Towards negative X";
				case EAST -> "Towards positive X";
				default -> "Invalid";
			};

			DebugGroupContents compactPos = new DebugGroupContents(DebugGroups.PRIORITY);
			compactPos.lines().add(String.format(
				Locale.ROOT,
				"XYZ: %.3f / %.5f / %.3f",
				cameraEntity.getX(),
				cameraEntity.getY(),
				cameraEntity.getZ()
			));
			compactPos.lines().add(String.format(
				Locale.ROOT,
				"Facing: %s (%s) (%.1f / %.1f)",
				direction.toString(),
				faceString,
				unwrappedYaw,
				pitch
			));
			this.leftColumn.add(compactPos, graphics, this.font, scaledScreenWidth);
		}

		graphics.pose().popMatrix();
		profiler.pop();
		ci.cancel();
	}
}
