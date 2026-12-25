package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;

/**
 * Centered bold white sub-group heading inside {@link DreamScrollList},
 * with optional mini group-level [Dream] and [重置] buttons (Level 4 of five-level preset tree).
 */
public class DreamGroupHeaderRow extends DreamOptionRowBase {
	private final Component titleComponent;
	private final boolean showButtons;
	private final DreamStoneButton dreamBtn;
	private final DreamStoneButton resetBtn;
	private final BooleanSupplier anyModifiedInGroup;

	public DreamGroupHeaderRow(
		String groupTitle,
		boolean showButtons,
		BooleanSupplier anyModifiedInGroup,
		Runnable onGroupDream,
		Runnable onGroupReset
	) {
		this.titleComponent = Component.literal(groupTitle).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD);
		this.showButtons = showButtons;
		this.anyModifiedInGroup = anyModifiedInGroup;
		this.dreamBtn = new DreamStoneButton(0, 0, 44, 16, "Dream", onGroupDream).withTheme(DreamStoneButton.Theme.DREAM);
		this.resetBtn = new DreamStoneButton(0, 0, 36, 16, "重置", onGroupReset);
	}

	@Override
	public void refreshState(boolean locked) {
		this.dreamBtn.active = !locked;
		this.resetBtn.active = !locked && this.anyModifiedInGroup.getAsBoolean();
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		int x = this.getContentX();
		int y = this.getContentY();
		int w = this.getContentWidth();
		int h = this.getContentHeight();

		graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, DreamUiStyle.DIVIDER_GREEN);
		Font font = Minecraft.getInstance().font;
		graphics.centeredText(font, this.titleComponent, x + w / 2, y + (h - 8) / 2, DreamUiStyle.TEXT_WHITE);

		if (this.showButtons) {
			int right = x + w - 4;
			int btnY = y + (h - 16) / 2;
			this.resetBtn.setPosition(right - this.resetBtn.getWidth(), btnY);
			this.dreamBtn.setPosition(this.resetBtn.getX() - 3 - this.dreamBtn.getWidth(), btnY);
			this.dreamBtn.extractRenderState(graphics);
			this.resetBtn.extractRenderState(graphics);
		}
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return this.showButtons ? List.of(this.dreamBtn, this.resetBtn) : List.of();
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return this.showButtons ? List.of(this.dreamBtn, this.resetBtn) : List.of();
	}
}
