package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.widget.DreamEditBox;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ItemReappearConfig;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Creative-inventory-style 9-column virtual scrolling multi-select item picker modal.
 * Rendered above {@link DreamsItemReappearScreen} via {@code graphics.nextStratum()}.
 * <ul>
 *   <li>{@link Mode#FURNACE}: displays two top tabs ONLY — "烧炼产物" (default) and "全部物品".</li>
 *   <li>{@link Mode#CONTAINER}: displays NO top category tab bar — opens directly into the 9-column "全部物品" grid.</li>
 * </ul>
 */
public final class MultiItemPickerOverlay {
	public enum Mode {
		FURNACE,
		CONTAINER
	}

	private static final int GRID_COLS = 9;
	private static final int SLOT_SIZE = 18;
	private static final int PILL_HEIGHT = 16;
	private static final int PILL_GAP_X = 4;
	private static final int PILL_GAP_Y = 3;
	private static final ItemStack FURNACE_STACK = new ItemStack(Items.FURNACE);

	private final Minecraft minecraft;
	private final Font font;
	private final Mode mode;
	private final Consumer<Set<Identifier>> onConfirmItems;
	private final Runnable onSelectAllItems;
	private final Runnable onCancel;

	private final List<ItemRecord> allItems = new ArrayList<>();
	private final List<ItemRecord> filteredItems = new ArrayList<>();
	private final LinkedHashSet<Identifier> draftSelection = new LinkedHashSet<>();
	private Set<Identifier> smeltableIds = Set.of();

	// Furnace-only tab toggle: true = "烧炼产物" (default), false = "全部物品"
	private boolean furnaceSmeltableOnly;

	// Modal geometry
	private int modalX;
	private int modalY;
	private int modalW;
	private int modalH;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int slotsStartX;
	private int previewX;
	private int previewY;
	private int previewW;
	private int previewH;

	// Virtual scrolling state
	private double gridScroll;
	private boolean draggingGridScroll;
	private double previewScroll;
	private boolean draggingPreviewScroll;
	private int lastPreviewContentH;

	// Hitboxes for clickable selected-item capsule removal inside preview area
	private final List<PillHitbox> pillHitboxes = new ArrayList<>();

	// Child widgets
	private DreamEditBox searchBox;
	private @Nullable DreamStoneButton smeltableTabBtn;
	private @Nullable DreamStoneButton allTabBtn;
	private DreamStoneButton closeBtn;
	private DreamStoneButton allItemsBtn;
	private DreamStoneButton clearBtn;
	private DreamStoneButton cancelBtn;
	private DreamStoneButton confirmBtn;
	private @Nullable GuiEventListener focusedWidget;

	private record ItemRecord(Identifier id, ItemStack stack, String localizedName, String localizedLower, String idLower) {
	}

	private record PillHitbox(Identifier itemId, int x, int y, int w, int h, int rmX, int rmW) {
	}

	public MultiItemPickerOverlay(
		Minecraft minecraft,
		int screenWidth,
		int screenHeight,
		Mode mode,
		Collection<Identifier> initialSelection,
		Consumer<Set<Identifier>> onConfirmItems,
		Runnable onSelectAllItems,
		Runnable onCancel
	) {
		this.minecraft = minecraft;
		this.font = minecraft.font;
		this.mode = mode;
		this.furnaceSmeltableOnly = (mode == Mode.FURNACE);
		this.onConfirmItems = onConfirmItems;
		this.onSelectAllItems = onSelectAllItems;
		this.onCancel = onCancel;

		if (initialSelection != null) {
			for (Identifier id : initialSelection) {
				if (id != null && this.draftSelection.size() < ItemReappearConfig.MAX_WIRE_ITEMS) {
					this.draftSelection.add(id);
				}
			}
		}

		this.loadRegistries();
		this.initLayout(screenWidth, screenHeight);
		this.filterItems("");
		this.setFocusedWidget(this.searchBox);
	}

	private void loadRegistries() {
		this.allItems.clear();
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) {
				continue;
			}
			Identifier id = BuiltInRegistries.ITEM.getKey(item);
			ItemStack stack = new ItemStack(item);
			String name = stack.getHoverName().getString();
			this.allItems.add(new ItemRecord(
				id,
				stack,
				name,
				name.toLowerCase(Locale.ROOT),
				id.toString().toLowerCase(Locale.ROOT)
			));
		}
		this.smeltableIds = ClientConfigBridge.getSmeltableOutputIds();
	}

	public void refreshSmeltableCatalog() {
		this.smeltableIds = ClientConfigBridge.getSmeltableOutputIds();
		String q = this.searchBox != null ? this.searchBox.getValue() : "";
		this.filterItems(q);
	}

	public void resize(int screenWidth, int screenHeight) {
		String prevQ = this.searchBox != null ? this.searchBox.getValue() : "";
		this.initLayout(screenWidth, screenHeight);
		this.searchBox.setValue(prevQ);
		this.clampScrolls();
	}

	private void initLayout(int screenWidth, int screenHeight) {
		this.modalW = Math.min(screenWidth - 16, 304);
		if (this.modalW < 210) {
			this.modalW = Math.max(196, screenWidth - 8);
		}
		this.modalH = Math.min(screenHeight - 16, 286);
		if (this.modalH < 180) {
			this.modalH = Math.max(168, screenHeight - 8);
		}
		this.modalX = (screenWidth - this.modalW) / 2;
		this.modalY = (screenHeight - this.modalH) / 2;

		int pad = 8;
		int headerH = 24;
		int footerH = 26;
		int innerW = this.modalW - pad * 2;
		int cursorY = this.modalY + headerH + 4;

		// Search box
		this.searchBox = new DreamEditBox(this.font, this.modalX + pad, cursorY, innerW, 18, Component.literal("搜索物品"))
			.withHint("搜索中文 / 英文 / ID...");
		this.searchBox.setMaxLength(64);
		this.searchBox.setResponder(this::filterItems);
		cursorY += 21;

		// Furnace-only 2-tab bar (烧炼产物 | 全部物品); Container has NO category bar
		if (this.mode == Mode.FURNACE) {
			int tabW = (innerW - 4) / 2;
			this.smeltableTabBtn = new DreamStoneButton(this.modalX + pad, cursorY, tabW, 16, "烧炼产物", () -> {
				if (!this.furnaceSmeltableOnly) {
					this.furnaceSmeltableOnly = true;
					this.updateFurnaceTabThemes();
					this.filterItems(this.searchBox.getValue());
				}
			});
			this.allTabBtn = new DreamStoneButton(this.modalX + pad + tabW + 4, cursorY, innerW - tabW - 4, 16, "全部物品", () -> {
				if (this.furnaceSmeltableOnly) {
					this.furnaceSmeltableOnly = false;
					this.updateFurnaceTabThemes();
					this.filterItems(this.searchBox.getValue());
				}
			});
			this.updateFurnaceTabThemes();
			cursorY += 19;
		} else {
			this.smeltableTabBtn = null;
			this.allTabBtn = null;
		}

		// Selected preview strip above footer
		int footerTop = this.modalY + this.modalH - footerH;
		this.previewH = 38;
		this.previewX = this.modalX + pad;
		this.previewW = innerW;
		this.previewY = footerTop - 4 - this.previewH;

		// 9-column virtual grid fills space between tabs/search and preview strip
		this.gridX = this.modalX + pad;
		this.gridY = cursorY;
		this.gridW = innerW;
		this.gridH = Math.max(44, this.previewY - 4 - this.gridY);
		int slotsPixelW = GRID_COLS * SLOT_SIZE;
		int availForSlots = Math.max(slotsPixelW, this.gridW - 12);
		this.slotsStartX = this.gridX + 2 + Math.max(1, (availForSlots - slotsPixelW) / 2);

		// Header close & footer buttons ([全部物品] [清空] | [取消] [确定])
		this.closeBtn = new DreamStoneButton(this.modalX + this.modalW - 22, this.modalY + 4, 18, 16, "×", this::closeCancelled);

		int fBtnY = footerTop + 4;
		int allW = 54;
		int clrW = 36;
		int cnlW = 38;
		int okW = 42;
		this.allItemsBtn = new DreamStoneButton(this.modalX + pad, fBtnY, allW, 18, "全部物品", this::confirmAllItems)
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.clearBtn = new DreamStoneButton(this.allItemsBtn.getRight() + 3, fBtnY, clrW, 18, "清空", () -> {
			if (!DreamUiStyle.isReadOnlyLocked()) {
				this.draftSelection.clear();
				this.previewScroll = 0.0;
			}
		});
		this.confirmBtn = new DreamStoneButton(this.modalX + this.modalW - pad - okW, fBtnY, okW, 18, "确定", this::confirmSelection)
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.cancelBtn = new DreamStoneButton(this.confirmBtn.getX() - 3 - cnlW, fBtnY, cnlW, 18, "取消", this::closeCancelled);
	}

	private void updateFurnaceTabThemes() {
		if (this.smeltableTabBtn != null && this.allTabBtn != null) {
			this.smeltableTabBtn.setTheme(this.furnaceSmeltableOnly ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
			this.allTabBtn.setTheme(this.furnaceSmeltableOnly ? DreamStoneButton.Theme.NORMAL : DreamStoneButton.Theme.ACTIVE_TAB);
		}
	}

	private void filterItems(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		this.filteredItems.clear();
		for (ItemRecord rec : this.allItems) {
			if (this.mode == Mode.FURNACE && this.furnaceSmeltableOnly && !this.smeltableIds.contains(rec.id)) {
				continue;
			}
			if (q.isEmpty() || rec.localizedLower.contains(q) || rec.idLower.contains(q)) {
				this.filteredItems.add(rec);
			}
		}
		this.gridScroll = 0.0;
		this.clampScrolls();
	}

	private int maxGridScroll() {
		int rows = (this.filteredItems.size() + GRID_COLS - 1) / GRID_COLS;
		int contentH = rows * SLOT_SIZE + 4;
		return Math.max(0, contentH - (this.gridH - 4));
	}

	private int maxPreviewScroll() {
		int viewH = Math.max(16, this.previewH - 14);
		return Math.max(0, this.lastPreviewContentH - viewH);
	}

	private void clampScrolls() {
		this.gridScroll = Math.clamp(this.gridScroll, 0.0, this.maxGridScroll());
		this.previewScroll = Math.clamp(this.previewScroll, 0.0, this.maxPreviewScroll());
	}

	private void closeCancelled() {
		this.setFocusedWidget(null);
		this.onCancel.run();
	}

	private void confirmSelection() {
		this.setFocusedWidget(null);
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.onCancel.run();
			return;
		}
		this.onConfirmItems.accept(new LinkedHashSet<>(this.draftSelection));
	}

	private void confirmAllItems() {
		this.setFocusedWidget(null);
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.onCancel.run();
			return;
		}
		this.onSelectAllItems.run();
	}

	private List<GuiEventListener> interactiveWidgets() {
		List<GuiEventListener> list = new ArrayList<>(8);
		list.add(this.searchBox);
		if (this.smeltableTabBtn != null) {
			list.add(this.smeltableTabBtn);
		}
		if (this.allTabBtn != null) {
			list.add(this.allTabBtn);
		}
		list.add(this.closeBtn);
		list.add(this.allItemsBtn);
		list.add(this.clearBtn);
		list.add(this.cancelBtn);
		list.add(this.confirmBtn);
		return list;
	}

	public void clearFocus() {
		this.setFocusedWidget(null);
	}

	private void setFocusedWidget(@Nullable GuiEventListener target) {
		if (this.focusedWidget != target) {
			if (this.focusedWidget != null) {
				this.focusedWidget.setFocused(false);
			}
			this.focusedWidget = target;
			if (target != null) {
				target.setFocused(true);
			}
		}
	}

	public void extractRenderState(GuiGraphicsExtractor graphics) {
		int mx = graphics.mouseX();
		int my = graphics.mouseY();
		boolean locked = DreamUiStyle.isReadOnlyLocked();

		// Dimmed fullscreen backdrop + green-bordered modal box
		graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), DreamUiStyle.MODAL_BACKDROP);
		DreamUiStyle.drawGreenBorderBox(graphics, this.modalX, this.modalY, this.modalW, this.modalH, DreamUiStyle.MODAL_BG, DreamUiStyle.BORDER_GREEN);

		// Header
		graphics.fill(this.modalX + 2, this.modalY + 2, this.modalX + this.modalW - 2, this.modalY + 24, DreamUiStyle.HEADER_BG);
		graphics.fill(this.modalX + 2, this.modalY + 24, this.modalX + this.modalW - 2, this.modalY + 25, DreamUiStyle.DIVIDER_GREEN);
		graphics.item(this.mode == Mode.FURNACE ? FURNACE_STACK : DreamUiStyle.CHEST_STACK, this.modalX + 7, this.modalY + 4);
		String titleStr = this.mode == Mode.FURNACE ? "选择熔炉物品" : "选择容器物品";
		Component headerTitle = Component.literal(titleStr).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
		graphics.text(this.font, headerTitle, this.modalX + 27, this.modalY + 9, DreamUiStyle.TEXT_GREEN, true);
		String countStr = "(" + this.filteredItems.size() + ")";
		graphics.text(this.font, countStr, this.modalX + 31 + this.font.width(headerTitle), this.modalY + 9, DreamUiStyle.TEXT_GRAY, true);

		// Search box & optional Furnace 2-tab bar
		this.searchBox.extractRenderState(graphics);
		if (this.smeltableTabBtn != null && this.allTabBtn != null) {
			this.smeltableTabBtn.extractRenderState(graphics);
			this.allTabBtn.extractRenderState(graphics);
		}

		// 9-column virtual Creative slot grid
		this.extractItemGrid(graphics, mx, my, locked);

		// Bottom selected item capsule preview strip
		this.extractSelectedPreview(graphics, mx, my, locked);

		// Footer bar & buttons
		int footerY = this.modalY + this.modalH - 26;
		graphics.fill(this.modalX + 2, footerY, this.modalX + this.modalW - 2, footerY + 1, DreamUiStyle.DIVIDER_GREEN);

		this.closeBtn.extractRenderState(graphics);
		this.allItemsBtn.active = !locked;
		this.allItemsBtn.extractRenderState(graphics);
		this.clearBtn.active = !locked && !this.draftSelection.isEmpty();
		this.clearBtn.extractRenderState(graphics);
		this.cancelBtn.extractRenderState(graphics);
		this.confirmBtn.active = !locked;
		this.confirmBtn.extractRenderState(graphics);
	}

	private void extractItemGrid(GuiGraphicsExtractor graphics, int mx, int my, boolean locked) {
		DreamUiStyle.drawGreenBorderBox(graphics, this.gridX, this.gridY, this.gridW, this.gridH, DreamUiStyle.PANEL_BG_DARK, DreamUiStyle.BORDER_GREEN_DIM);

		int innerX = this.gridX + 2;
		int innerY = this.gridY + 2;
		int innerW = this.gridW - 10;
		int innerH = this.gridH - 4;
		graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);

		ItemRecord hoveredItem = null;
		if (this.filteredItems.isEmpty()) {
			graphics.centeredText(this.font, "无匹配物品", innerX + innerW / 2, innerY + innerH / 2 - 4, DreamUiStyle.TEXT_GRAY);
		} else {
			int totalRows = (this.filteredItems.size() + GRID_COLS - 1) / GRID_COLS;
			int firstRow = Math.max(0, (int) (this.gridScroll / SLOT_SIZE));
			int lastRow = Math.min(totalRows - 1, (int) ((this.gridScroll + innerH) / SLOT_SIZE) + 1);
			int scrollInt = (int) Math.round(this.gridScroll);

			for (int row = firstRow; row <= lastRow; row++) {
				int sy = innerY + 1 + row * SLOT_SIZE - scrollInt;
				for (int col = 0; col < GRID_COLS; col++) {
					int idx = row * GRID_COLS + col;
					if (idx >= this.filteredItems.size()) {
						break;
					}
					int sx = this.slotsStartX + col * SLOT_SIZE;
					ItemRecord rec = this.filteredItems.get(idx);
					boolean isSelected = this.draftSelection.contains(rec.id);
					Identifier slotSprite = isSelected ? DreamUiStyle.SPRITE_SLOT_SELECTED_GREEN : DreamUiStyle.VANILLA_SLOT;
					graphics.blitSprite(GuiPipeline.TEXTURED, slotSprite, sx, sy, SLOT_SIZE, SLOT_SIZE);
					graphics.item(rec.stack, sx + 1, sy + 1);

					if (isSelected) {
						graphics.text(this.font, "✓", sx + SLOT_SIZE - 6, sy + SLOT_SIZE - 8, DreamUiStyle.TEXT_GREEN, true);
					}

					if (graphics.containsPointInScissor(mx, my)
						&& mx >= sx && mx < sx + SLOT_SIZE && my >= sy && my < sy + SLOT_SIZE) {
						graphics.fill(sx + 1, sy + 1, sx + SLOT_SIZE - 1, sy + SLOT_SIZE - 1, 0x66FFFFFF);
						graphics.requestCursor(locked ? CursorTypes.NOT_ALLOWED : CursorTypes.POINTING_HAND);
						hoveredItem = rec;
					}
				}
			}
		}

		graphics.disableScissor();
		this.drawScrollbar(graphics, this.gridX + this.gridW - 8, innerY, innerH, this.gridScroll, this.maxGridScroll(), this.draggingGridScroll, mx, my);

		if (hoveredItem != null) {
			List<Component> lines = new ArrayList<>(3);
			lines.add(hoveredItem.stack.getHoverName());
			lines.add(Component.literal(hoveredItem.id.toString()).withStyle(ChatFormatting.DARK_GRAY));
			if (this.smeltableIds.contains(hoveredItem.id)) {
				lines.add(Component.literal("烧炼产物").withStyle(ChatFormatting.GOLD));
			}
			graphics.setComponentTooltipForNextFrame(this.font, lines, mx, my);
		}
	}

	private void extractSelectedPreview(GuiGraphicsExtractor graphics, int mx, int my, boolean locked) {
		DreamUiStyle.drawGreenBorderBox(graphics, this.previewX, this.previewY, this.previewW, this.previewH, DreamUiStyle.PANEL_BG_DARK, 0x88386838);

		graphics.text(this.font, "已选 " + this.draftSelection.size() + " 项", this.previewX + 5, this.previewY + 3, DreamUiStyle.TEXT_GREEN, true);

		int areaX = this.previewX + 4;
		int areaY = this.previewY + 13;
		int areaW = this.previewW - 14;
		int areaH = this.previewH - 16;

		this.pillHitboxes.clear();
		graphics.enableScissor(areaX, areaY, areaX + areaW, areaY + areaH);

		if (this.draftSelection.isEmpty()) {
			this.lastPreviewContentH = PILL_HEIGHT;
			graphics.text(this.font, "未选择物品", areaX + 2, areaY + 4, DreamUiStyle.TEXT_GRAY, true);
		} else {
			int curX = areaX;
			int curY = areaY - (int) Math.round(this.previewScroll);
			int rowTopRel = 0;

			for (Identifier id : this.draftSelection) {
				ItemStack stack = DreamUiStyle.getCachedItemStack(id);
				String name = stack.isEmpty() ? id.getPath() : stack.getHoverName().getString();
				int maxNameW = Math.max(24, areaW - 34);
				String trimmed = DreamUiStyle.trimToWidth(this.font, name, maxNameW);
				int rmW = 10;
				int pillW = 20 + this.font.width(trimmed) + rmW + 4;

				if (curX > areaX && curX + pillW > areaX + areaW) {
					curX = areaX;
					rowTopRel += PILL_HEIGHT + PILL_GAP_Y;
					curY = areaY + rowTopRel - (int) Math.round(this.previewScroll);
				}

				int px = curX;
				int py = curY;
				int rmX = px + pillW - rmW - 2;
				this.pillHitboxes.add(new PillHitbox(id, px, py, pillW, PILL_HEIGHT, rmX, rmW));

				if (py + PILL_HEIGHT >= areaY && py <= areaY + areaH) {
					graphics.fill(px, py, px + pillW, py + PILL_HEIGHT, 0xCC142C14);
					graphics.outline(px, py, pillW, PILL_HEIGHT, DreamUiStyle.STATUS_DREAM);
					if (!stack.isEmpty()) {
						graphics.item(stack, px + 1, py);
					}
					graphics.text(this.font, trimmed, px + 19, py + 4, DreamUiStyle.TEXT_WHITE, true);
					boolean rmHover = !locked && graphics.containsPointInScissor(mx, my)
						&& mx >= rmX && mx < rmX + rmW && my >= py && my < py + PILL_HEIGHT;
					graphics.text(this.font, "×", rmX + 2, py + 4, rmHover ? DreamUiStyle.TEXT_RED : DreamUiStyle.TEXT_GRAY, true);
					if (rmHover) {
						graphics.requestCursor(CursorTypes.POINTING_HAND);
					}
				}
				curX += pillW + PILL_GAP_X;
			}
			this.lastPreviewContentH = rowTopRel + PILL_HEIGHT + 2;
		}

		graphics.disableScissor();
		this.clampScrolls();
		this.drawScrollbar(graphics, this.previewX + this.previewW - 8, areaY, areaH, this.previewScroll, this.maxPreviewScroll(), this.draggingPreviewScroll, mx, my);
	}

	private void drawScrollbar(GuiGraphicsExtractor graphics, int barX, int barY, int barH, double scroll, int maxScroll, boolean dragging, int mx, int my) {
		if (maxScroll <= 0 || barH < 12) {
			return;
		}
		int barW = 6;
		graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.VANILLA_SCROLLER_BG, barX, barY, barW, barH);
		int contentH = barH + maxScroll;
		int thumbH = Math.clamp((int) ((float) (barH * barH) / contentH), 14, Math.max(14, barH - 2));
		int thumbY = barY + (int) Math.round((scroll / maxScroll) * (barH - thumbH));
		graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.VANILLA_SCROLLER, barX, thumbY, barW, thumbH);
		if (mx >= barX && mx < barX + barW && my >= barY && my < barY + barH) {
			graphics.requestCursor(dragging ? CursorTypes.RESIZE_NS : CursorTypes.POINTING_HAND);
		}
	}

	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		// Click outside modal closes cleanly
		if (mx < this.modalX || mx >= this.modalX + this.modalW || my < this.modalY || my >= this.modalY + this.modalH) {
			this.closeCancelled();
			return true;
		}

		for (GuiEventListener widget : this.interactiveWidgets()) {
			if (widget.mouseClicked(event, doubleClick)) {
				this.setFocusedWidget(widget);
				return true;
			}
		}

		// Grid scrollbar
		int gridBarX = this.gridX + this.gridW - 8;
		if (this.maxGridScroll() > 0 && mx >= gridBarX && mx < gridBarX + 6 && my >= this.gridY + 2 && my < this.gridY + this.gridH - 2) {
			this.draggingGridScroll = true;
			return true;
		}

		// Preview scrollbar
		int prevBarX = this.previewX + this.previewW - 8;
		if (this.maxPreviewScroll() > 0 && mx >= prevBarX && mx < prevBarX + 6 && my >= this.previewY + 13 && my < this.previewY + this.previewH - 3) {
			this.draggingPreviewScroll = true;
			return true;
		}

		boolean locked = DreamUiStyle.isReadOnlyLocked();

		// 9-column slot multi-select toggle
		int gInnerY = this.gridY + 2;
		int gInnerH = this.gridH - 4;
		if (!locked && event.isLeftMouse()
			&& mx >= this.slotsStartX && mx < this.slotsStartX + GRID_COLS * SLOT_SIZE
			&& my >= gInnerY && my < gInnerY + gInnerH) {
			int col = (int) ((mx - this.slotsStartX) / SLOT_SIZE);
			int row = (int) ((my - gInnerY - 1 + this.gridScroll) / SLOT_SIZE);
			if (col >= 0 && col < GRID_COLS && row >= 0) {
				int idx = row * GRID_COLS + col;
				if (idx >= 0 && idx < this.filteredItems.size()) {
					Identifier clickedId = this.filteredItems.get(idx).id;
					if (!this.draftSelection.remove(clickedId) && this.draftSelection.size() < ItemReappearConfig.MAX_WIRE_ITEMS) {
						this.draftSelection.add(clickedId);
					}
					DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
					this.setFocusedWidget(null);
					return true;
				}
			}
		}

		// Bottom preview capsule removal [×]
		int areaY = this.previewY + 13;
		int areaH = this.previewH - 16;
		if (!locked && event.isLeftMouse() && my >= areaY && my < areaY + areaH) {
			for (PillHitbox hit : this.pillHitboxes) {
				if (mx >= hit.rmX && mx < hit.rmX + hit.rmW && my >= hit.y && my < hit.y + hit.h) {
					this.draftSelection.remove(hit.itemId);
					DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
					this.setFocusedWidget(null);
					return true;
				}
			}
		}

		this.setFocusedWidget(null);
		return true;
	}

	public boolean mouseReleased(MouseButtonEvent event) {
		this.draggingGridScroll = false;
		this.draggingPreviewScroll = false;
		if (this.focusedWidget != null) {
			this.focusedWidget.mouseReleased(event);
		}
		return true;
	}

	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.draggingGridScroll) {
			int max = this.maxGridScroll();
			if (max > 0) {
				int innerH = this.gridH - 4;
				int thumbH = Math.clamp((int) ((float) (innerH * innerH) / (innerH + max)), 14, Math.max(14, innerH - 2));
				double scale = (double) max / Math.max(1, innerH - thumbH);
				this.gridScroll = Math.clamp(this.gridScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		if (this.draggingPreviewScroll) {
			int max = this.maxPreviewScroll();
			if (max > 0) {
				int areaH = this.previewH - 16;
				int thumbH = Math.clamp((int) ((float) (areaH * areaH) / (areaH + max)), 14, Math.max(14, areaH - 2));
				double scale = (double) max / Math.max(1, areaH - thumbH);
				this.previewScroll = Math.clamp(this.previewScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		if (this.focusedWidget != null) {
			return this.focusedWidget.mouseDragged(event, dx, dy);
		}
		return true;
	}

	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		if (mx >= this.gridX && mx < this.gridX + this.gridW && my >= this.gridY && my < this.gridY + this.gridH) {
			this.gridScroll = Math.clamp(this.gridScroll - scrollY * SLOT_SIZE * 2.0, 0.0, this.maxGridScroll());
			return true;
		}
		if (mx >= this.previewX && mx < this.previewX + this.previewW && my >= this.previewY && my < this.previewY + this.previewH) {
			this.previewScroll = Math.clamp(this.previewScroll - scrollY * PILL_HEIGHT, 0.0, this.maxPreviewScroll());
			return true;
		}
		return true;
	}

	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape()) {
			this.closeCancelled();
			return true;
		}
		if (this.focusedWidget != null && this.focusedWidget.keyPressed(event)) {
			return true;
		}
		if (event.isConfirmation() && this.focusedWidget == null) {
			this.confirmSelection();
			return true;
		}
		return true;
	}

	public boolean charTyped(CharacterEvent event) {
		if (this.focusedWidget != null) {
			return this.focusedWidget.charTyped(event);
		}
		return true;
	}

	public boolean preeditUpdated(@Nullable PreeditEvent event) {
		if (this.focusedWidget != null) {
			return this.focusedWidget.preeditUpdated(event);
		}
		return true;
	}
}
