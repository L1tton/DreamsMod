package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Dream neon-green slider built on MC 26.4 {@link AbstractSliderButton}.
 * Throttles network sync strictly: dragging updates local memory preview ONLY;
 * C2S sync fires once on mouse release ({@code onRelease}), keyboard step, or screen close flush.
 */
public class DreamSliderWidget extends AbstractSliderButton {
	private final DoubleFunction<String> labelFormatter;
	private final DoubleConsumer onPreviewRatio;
	private final Runnable onCommit;
	private boolean userDragging;
	private boolean dirtySincePress;
	private boolean dreamHighlighted;

	public DreamSliderWidget(
		int x,
		int y,
		int width,
		int height,
		double initialRatio,
		DoubleFunction<String> labelFormatter,
		DoubleConsumer onPreviewRatio,
		Runnable onCommit
	) {
		super(x, y, width, height, Component.empty(), Math.clamp(initialRatio, 0.0, 1.0));
		this.labelFormatter = labelFormatter;
		this.onPreviewRatio = onPreviewRatio;
		this.onCommit = onCommit;
		this.updateMessage();
	}

	public void setDreamHighlighted(boolean dreamHighlighted) {
		this.dreamHighlighted = dreamHighlighted;
	}

	public void setRatioSilently(double ratio) {
		this.value = Math.clamp(ratio, 0.0, 1.0);
		this.updateMessage();
	}

	public void refreshLabel() {
		this.updateMessage();
	}

	public void flushPendingCommit() {
		if (this.dirtySincePress) {
			this.dirtySincePress = false;
			this.userDragging = false;
			if (this.active && !DreamUiStyle.isReadOnlyLocked()) {
				this.onCommit.run();
			}
		}
	}

	public void discardPendingCommit() {
		this.dirtySincePress = false;
		this.userDragging = false;
	}

	@Override
	protected void updateMessage() {
		this.setMessage(Component.literal(this.labelFormatter.apply(this.value)));
	}

	@Override
	protected void applyValue() {
		if (!this.active || DreamUiStyle.isReadOnlyLocked()) {
			this.dirtySincePress = false;
			this.userDragging = false;
			return;
		}
		this.dirtySincePress = true;
		this.onPreviewRatio.accept(this.value);
		this.updateMessage();
	}

	@Override
	public void onClick(MouseButtonEvent event, boolean doubleClick) {
		if (!this.active || DreamUiStyle.isReadOnlyLocked()) {
			this.userDragging = false;
			return;
		}
		this.userDragging = true;
		double prev = this.value;
		super.onClick(event, doubleClick);
		if (this.value != prev) {
			this.dirtySincePress = true;
		}
	}

	@Override
	public void onRelease(MouseButtonEvent event) {
		this.userDragging = false;
		super.onRelease(event);
		if (this.dirtySincePress) {
			this.dirtySincePress = false;
			if (this.active && !DreamUiStyle.isReadOnlyLocked()) {
				this.onCommit.run();
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!this.active || DreamUiStyle.isReadOnlyLocked()) {
			return false;
		}
		double prev = this.value;
		boolean handled = super.keyPressed(event);
		if (handled && this.value != prev) {
			this.dirtySincePress = false;
			this.onCommit.run();
		}
		return handled;
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		boolean highlighted = this.isActive() && (this.isHovered() || this.userDragging || this.isFocused());
		Identifier trackSprite = highlighted
			? DreamUiStyle.SPRITE_SLIDER_HIGHLIGHTED_GREEN
			: DreamUiStyle.VANILLA_SLIDER;
		Identifier handleSprite = highlighted
			? DreamUiStyle.SPRITE_SLIDER_HANDLE_HIGHLIGHTED_GREEN
			: DreamUiStyle.VANILLA_SLIDER_HANDLE;

		int tint = ARGB.white(this.alpha);
		graphics.blitSprite(GuiPipeline.TEXTURED, trackSprite, this.getX(), this.getY(), this.getWidth(), this.getHeight(), tint);
		int handleX = this.getX() + (int) Math.round(this.value * (this.width - HANDLE_WIDTH));
		graphics.blitSprite(GuiPipeline.TEXTURED, handleSprite, handleX, this.getY(), HANDLE_WIDTH, this.getHeight(), tint);

		Font font = Minecraft.getInstance().font;
		int baseColor;
		if (!this.active) {
			baseColor = DreamUiStyle.TEXT_DISABLED;
		} else if (this.dreamHighlighted) {
			baseColor = DreamUiStyle.TEXT_GREEN;
		} else {
			baseColor = DreamUiStyle.TEXT_WHITE;
		}
		int finalColor = ARGB.color(Math.max(4, Math.round(this.alpha * 255.0F)), ARGB.red(baseColor), ARGB.green(baseColor), ARGB.blue(baseColor));
		String text = DreamUiStyle.trimToWidth(font, this.getMessage().getString(), Math.max(8, this.width - 8));
		graphics.centeredText(font, text, this.getX() + this.width / 2, this.getY() + (this.height - 8) / 2, finalColor);

		if (this.isHovered()) {
			graphics.requestCursor(this.isActive() ? (this.userDragging ? CursorTypes.RESIZE_EW : CursorTypes.POINTING_HAND) : CursorTypes.NOT_ALLOWED);
		}
	}
}
