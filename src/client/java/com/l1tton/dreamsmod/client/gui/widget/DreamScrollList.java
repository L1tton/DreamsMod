package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Litematica-style semi-transparent dark green-black scrolling container with a Dream neon-green border,
 * built natively on MC 26.4 {@link ContainerObjectSelectionList}.
 */
public class DreamScrollList<E extends ContainerObjectSelectionList.Entry<E>> extends ContainerObjectSelectionList<E> {
	private int bgColor = DreamUiStyle.PANEL_BG;
	private int borderColor = DreamUiStyle.BORDER_GREEN;
	private boolean drawFrame = true;

	public DreamScrollList(Minecraft minecraft, int x, int y, int width, int height, int itemHeight) {
		super(minecraft, width, height, y, itemHeight);
		this.setX(x);
	}

	public DreamScrollList<E> withFrameColors(int bgColor, int borderColor) {
		this.bgColor = bgColor;
		this.borderColor = borderColor;
		return this;
	}

	public DreamScrollList<E> withDrawFrame(boolean drawFrame) {
		this.drawFrame = drawFrame;
		return this;
	}

	public int addListEntry(E entry) {
		return this.addEntry(entry);
	}

	public int addListEntry(E entry, int height) {
		return this.addEntry(entry, height);
	}

	public void clearListEntries() {
		this.clearEntries();
	}

	public List<E> getListEntries() {
		return this.children();
	}

	@Override
	public int getRowLeft() {
		return this.getX() + 4;
	}

	@Override
	public int getRowWidth() {
		return Math.max(40, this.getWidth() - 16);
	}

	@Override
	protected int scrollBarX() {
		return this.getRight() - 8;
	}

	@Override
	protected void extractListBackground(GuiGraphicsExtractor graphics) {
		if (this.drawFrame) {
			DreamUiStyle.drawGreenBorderBox(graphics, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.bgColor, this.borderColor);
		}
	}

	@Override
	protected void extractListSeparators(GuiGraphicsExtractor graphics) {
		// Intentionally omitted: framed by Dream neon-green border instead of vanilla dirt strips.
	}

	@Override
	protected void enableScissor(GuiGraphicsExtractor graphics) {
		int pad = this.drawFrame ? 2 : 0;
		graphics.enableScissor(
			Math.clamp(this.getX() + pad, 0, graphics.guiWidth()),
			Math.clamp(this.getY() + pad, 0, graphics.guiHeight()),
			Math.clamp(this.getRight() - pad, 0, graphics.guiWidth()),
			Math.clamp(this.getBottom() - pad, 0, graphics.guiHeight())
		);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!this.isVisible() || !this.isMouseOver(event.x(), event.y())) {
			return false;
		}
		if (this.updateScrolling(event)) {
			return true;
		}
		int pad = this.drawFrame ? 2 : 0;
		if (event.y() < this.getY() + pad || event.y() >= this.getBottom() - pad) {
			return false;
		}
		return super.mouseClicked(event, doubleClick);
	}
}
