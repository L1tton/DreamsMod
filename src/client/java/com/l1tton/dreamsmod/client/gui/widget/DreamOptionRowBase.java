package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.OptionSpec;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * Base list entry for {@link DreamScrollList} in {@code DreamsCategoryScreen}.
 * Provides aligned label + optional 16x16 icon + 2px status bar + fixed 136px control slot + [重置] button.
 */
public abstract class DreamOptionRowBase extends ContainerObjectSelectionList.Entry<DreamOptionRowBase> {
	public static final int CONTROL_WIDTH = 136;
	public static final int RESET_WIDTH = 36;
	public static final int CONTROL_HEIGHT = 18;
	public static final int STATUS_BAR_WIDTH = 2;
	public static final int RIGHT_AREA_WIDTH = STATUS_BAR_WIDTH + 4 + CONTROL_WIDTH + 4 + RESET_WIDTH;

	public abstract void refreshState(boolean locked);

	public void flushPending() {
	}

	public void discardPending() {
	}

	public boolean isEditingInline() {
		return false;
	}

	public boolean cancelInlineEdit() {
		return false;
	}

	protected static int resetX(int contentRight) {
		return contentRight - RESET_WIDTH;
	}

	protected static int controlX(int contentRight) {
		return resetX(contentRight) - 4 - CONTROL_WIDTH;
	}

	protected static int statusBarX(int contentRight) {
		return controlX(contentRight) - 4 - STATUS_BAR_WIDTH;
	}

	protected static void extractOptionRowFrame(
		GuiGraphicsExtractor graphics,
		int x,
		int y,
		int width,
		int height,
		boolean hovered,
		OptionSpec spec,
		PlayerDreamsConfig config,
		boolean depOff
	) {
		if (hovered) {
			graphics.fill(x, y, x + width, y + height, DreamUiStyle.ROW_HOVER_BG);
		}
		// Subtle bottom divider
		graphics.fill(x + 2, y + height - 1, x + width - 2, y + height, 0x26FFFFFF);

		int contentRight = x + width - 4;
		int barX = statusBarX(contentRight);
		boolean dreamMatch = config.isDreamMatch(spec);
		boolean modified = config.isModified(spec);
		if (dreamMatch) {
			graphics.fill(barX, y + 2, barX + STATUS_BAR_WIDTH, y + height - 3, DreamUiStyle.STATUS_DREAM);
		} else if (modified) {
			graphics.fill(barX, y + 2, barX + STATUS_BAR_WIDTH, y + height - 3, DreamUiStyle.STATUS_CUSTOM);
		}

		// Left icon + parameter label (zero verbose descriptions)
		int labelX = x + 4;
		if (spec.iconItemId() != null) {
			DreamUiStyle.drawItemIcon(graphics, spec.iconItemId(), labelX, y + (height - 16) / 2);
			labelX += 20;
		}
		int maxLabelW = Math.max(24, barX - 6 - labelX);
		Font font = Minecraft.getInstance().font;
		int labelY = y + (height - 8) / 2;

		if (spec.dreamRecommendedBool()) {
			String recSuffix = " (Dream 推荐)";
			int recW = font.width(recSuffix);
			String mainTrim = DreamUiStyle.trimToWidth(font, spec.name(), Math.max(12, maxLabelW - recW));
			MutableComponent full = Component.literal(mainTrim)
				.withStyle(depOff ? ChatFormatting.DARK_GRAY : ChatFormatting.WHITE)
				.append(Component.literal(recSuffix).withStyle(depOff ? ChatFormatting.DARK_GREEN : ChatFormatting.GREEN));
			graphics.text(font, full, labelX, labelY, depOff ? DreamUiStyle.TEXT_DARK_GRAY : DreamUiStyle.TEXT_WHITE, true);
		} else {
			String trimmed = DreamUiStyle.trimToWidth(font, spec.name(), maxLabelW);
			graphics.text(font, trimmed, labelX, labelY, depOff ? DreamUiStyle.TEXT_DARK_GRAY : DreamUiStyle.TEXT_WHITE, true);
		}
	}
}
