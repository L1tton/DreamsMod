package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * {@link EditBox} subclass using Dream's green-bordered nine-slice sprite
 * ({@code dreamsmod:widget/text_field_highlighted_green}) when focused or hovered,
 * with zero AccessWidener or Mixin intrusion.
 */
public class DreamEditBox extends EditBox {
	private boolean suppressVanillaBorder;
	private @Nullable Runnable onEnterAction;
	private @Nullable Runnable onEscapeAction;
	private @Nullable Runnable onBlurAction;

	public DreamEditBox(Font font, int x, int y, int width, int height, Component narration) {
		super(font, x, y, width, height, narration);
	}

	public DreamEditBox withHint(String hintText) {
		this.setHint(Component.literal(hintText).withStyle(EditBox.SEARCH_HINT_STYLE));
		return this;
	}

	public DreamEditBox withOnEnter(@Nullable Runnable action) {
		this.onEnterAction = action;
		return this;
	}

	public DreamEditBox withOnEscape(@Nullable Runnable action) {
		this.onEscapeAction = action;
		return this;
	}

	public DreamEditBox withOnBlur(@Nullable Runnable action) {
		this.onBlurAction = action;
		return this;
	}

	@Override
	public boolean isBordered() {
		return !this.suppressVanillaBorder && super.isBordered();
	}

	@Override
	public int getInnerWidth() {
		return super.isBordered() ? this.width - 8 : this.width;
	}

	@Override
	public void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
		if (!this.isVisible()) {
			return;
		}
		if (super.isBordered()) {
			boolean highlighted = this.isActive() && (this.isFocused() || this.isHovered() || this.isHighlighted());
			Identifier sprite = highlighted
				? DreamUiStyle.SPRITE_TEXT_FIELD_HIGHLIGHTED_GREEN
				: DreamUiStyle.VANILLA_TEXT_FIELD;
			graphics.blitSprite(GuiPipeline.TEXTURED, sprite, this.getX(), this.getY(), this.getWidth(), this.getHeight());
		}
		this.suppressVanillaBorder = true;
		try {
			super.extractWidgetRenderState(graphics);
		} finally {
			this.suppressVanillaBorder = false;
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.isFocused()) {
			if (event.isConfirmation() && this.onEnterAction != null) {
				this.onEnterAction.run();
				return true;
			}
			if (event.isEscape() && this.onEscapeAction != null) {
				this.onEscapeAction.run();
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public void setFocused(boolean focused) {
		boolean wasFocused = this.isFocused();
		super.setFocused(focused);
		if (wasFocused && !focused && this.onBlurAction != null) {
			this.onBlurAction.run();
		}
	}
}
