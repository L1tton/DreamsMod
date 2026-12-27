package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Vanilla stone-brick button with Dream neon-green nine-slice hover/active/preset states,
 * optional left 16x16 item/sprite icon, and optional right green [N] modification counter.
 * Properly overrides 26.4's {@code extractContents(GuiGraphicsExtractor)} (since {@code extractWidgetRenderState} is final).
 */
public class DreamStoneButton extends AbstractButton {
	public enum Theme {
		NORMAL,
		DREAM,
		ACTIVE_TAB
	}

	private final Runnable onPressAction;
	private Theme theme = Theme.NORMAL;
	private DreamUiStyle.@Nullable IconDrawer iconDrawer;
	private @Nullable String rightBadgeText;
	private int rightBadgeColor = DreamUiStyle.TEXT_GREEN;
	private boolean leftAlign;
	private boolean takeFocusAfterInteraction = true;
	private int textColorOverride = 0;

	public DreamStoneButton(int x, int y, int width, int height, Component message, Runnable onPressAction) {
		super(x, y, width, height, message);
		this.onPressAction = onPressAction;
	}

	public DreamStoneButton(int x, int y, int width, int height, String label, Runnable onPressAction) {
		this(x, y, width, height, Component.literal(label), onPressAction);
	}

	public DreamStoneButton withTheme(Theme theme) {
		this.theme = theme == null ? Theme.NORMAL : theme;
		return this;
	}

	public DreamStoneButton withIcon(DreamUiStyle.@Nullable IconDrawer iconDrawer) {
		this.iconDrawer = iconDrawer;
		return this;
	}

	public DreamStoneButton withRightBadge(@Nullable String badgeText, int color) {
		this.rightBadgeText = badgeText;
		this.rightBadgeColor = color;
		return this;
	}

	public DreamStoneButton withLeftAlign(boolean leftAlign) {
		this.leftAlign = leftAlign;
		return this;
	}

	public DreamStoneButton withTextColor(int argb) {
		this.textColorOverride = argb;
		return this;
	}

	public DreamStoneButton withTakeFocus(boolean takeFocus) {
		this.takeFocusAfterInteraction = takeFocus;
		return this;
	}

	@Override
	public boolean shouldTakeFocusAfterInteraction() {
		return this.takeFocusAfterInteraction;
	}

	public void setTheme(Theme theme) {
		this.theme = theme == null ? Theme.NORMAL : theme;
	}

	public void setRightBadge(@Nullable String badgeText) {
		this.rightBadgeText = badgeText;
	}

	public void setRightBadge(@Nullable String badgeText, int color) {
		this.rightBadgeText = badgeText;
		this.rightBadgeColor = color;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		if (this.active && this.onPressAction != null) {
			this.onPressAction.run();
		}
	}

	private Identifier resolveSprite() {
		if (!this.active) {
			return DreamUiStyle.VANILLA_BUTTON_DISABLED;
		}
		boolean highlighted = this.isHovered() || this.isHighlighted();
		return switch (this.theme) {
			case ACTIVE_TAB -> DreamUiStyle.SPRITE_BUTTON_DREAM_HIGHLIGHTED;
			case DREAM -> highlighted
				? DreamUiStyle.SPRITE_BUTTON_DREAM_HIGHLIGHTED
				: DreamUiStyle.SPRITE_BUTTON_DREAM;
			case NORMAL -> highlighted
				? DreamUiStyle.SPRITE_BUTTON_HIGHLIGHTED_GREEN
				: DreamUiStyle.VANILLA_BUTTON;
		};
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics) {
		graphics.blitSprite(
			GuiPipeline.TEXTURED,
			resolveSprite(),
			this.getX(),
			this.getY(),
			this.getWidth(),
			this.getHeight(),
			ARGB.white(this.alpha)
		);

		Font font = Minecraft.getInstance().font;
		int baseColor;
		if (!this.active) {
			baseColor = DreamUiStyle.TEXT_DISABLED;
		} else if (this.textColorOverride != 0) {
			baseColor = this.textColorOverride;
		} else {
			baseColor = DreamUiStyle.TEXT_WHITE;
		}
		int finalColor = ARGB.color(Math.max(4, Math.round(this.alpha * 255.0F)), ARGB.red(baseColor), ARGB.green(baseColor), ARGB.blue(baseColor));
		int textY = this.getY() + (this.getHeight() - 8) / 2;

		int badgeReserve = 0;
		if (this.rightBadgeText != null && !this.rightBadgeText.isEmpty()) {
			int badgeW = font.width(this.rightBadgeText);
			badgeReserve = badgeW + 6;
			int badgeColor = this.active
				? ARGB.color(Math.max(4, Math.round(this.alpha * 255.0F)), ARGB.red(this.rightBadgeColor), ARGB.green(this.rightBadgeColor), ARGB.blue(this.rightBadgeColor))
				: finalColor;
			graphics.text(font, this.rightBadgeText, this.getRight() - badgeW - 5, textY, badgeColor, true);
		}

		Component msg = this.getMessage();
		if (this.iconDrawer != null && msg.getString().isEmpty()) {
			int iconX = this.getX() + (this.getWidth() - 16) / 2;
			int iconY = this.getY() + (this.getHeight() - 16) / 2;
			this.iconDrawer.draw(graphics, iconX, iconY);
		} else if (this.leftAlign) {
			int cursorX = this.getX() + 6;
			if (this.iconDrawer != null) {
				int iconY = this.getY() + (this.getHeight() - 16) / 2;
				this.iconDrawer.draw(graphics, cursorX, iconY);
				cursorX += 20;
			}
			int availW = Math.max(8, this.getRight() - 5 - badgeReserve - cursorX);
			drawClippedComponent(graphics, font, msg, cursorX, textY, availW, finalColor);
		} else if (this.iconDrawer != null) {
			int msgW = font.width(msg);
			int maxTextW = Math.max(8, this.getWidth() - 26 - badgeReserve);
			int drawnTextW = Math.min(msgW, maxTextW);
			int totalW = 18 + drawnTextW;
			int startX = this.getX() + Math.max(4, (this.getWidth() - badgeReserve - totalW) / 2);
			int iconY = this.getY() + (this.getHeight() - 16) / 2;
			this.iconDrawer.draw(graphics, startX, iconY);
			drawClippedComponent(graphics, font, msg, startX + 18, textY, maxTextW, finalColor);
		} else {
			int maxTextW = Math.max(8, this.getWidth() - 8 - badgeReserve);
			int msgW = font.width(msg);
			if (msgW <= maxTextW) {
				int centerX = this.getX() + (this.getWidth() - badgeReserve) / 2;
				graphics.centeredText(font, msg, centerX, textY, finalColor);
			} else {
				drawClippedComponent(graphics, font, msg, this.getX() + 4, textY, maxTextW, finalColor);
			}
		}
	}

	private static void drawClippedComponent(GuiGraphicsExtractor graphics, Font font, Component comp, int x, int y, int maxWidth, int color) {
		if (font.width(comp) <= maxWidth) {
			graphics.text(font, comp, x, y, color, true);
		} else {
			String trimmed = DreamUiStyle.trimToWidth(font, comp.getString(), maxWidth);
			graphics.text(font, trimmed, x, y, color, true);
		}
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		this.defaultButtonNarrationText(output);
	}
}
