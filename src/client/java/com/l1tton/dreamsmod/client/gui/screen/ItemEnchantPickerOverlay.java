package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.widget.DreamEditBox;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.config.loot.BonusLootEntryDto;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jspecify.annotations.Nullable;

/**
 * Creative-inventory-style 9-column virtual scrolling item & dynamic enchantment picker modal.
 * Rendered above {@link DreamsLootScreen} via {@code graphics.nextStratum()}.
 * Enumerates {@link BuiltInRegistries#ITEM} and {@code clientLevel.registryAccess().lookup(Registries.ENCHANTMENT)} dynamically.
 */
public final class ItemEnchantPickerOverlay {
	private static final int GRID_COLS = 9;
	private static final int SLOT_SIZE = 18;
	private static final int ENCH_ROW_HEIGHT = 20;

	private final Minecraft minecraft;
	private final Font font;
	private final Consumer<BonusLootEntryDto> onConfirm;
	private final Runnable onCancel;

	private final List<ItemRecord> allItems = new ArrayList<>();
	private final List<ItemRecord> filteredItems = new ArrayList<>();
	private final List<EnchantRecord> allEnchants = new ArrayList<>();
	private final List<EnchantRecord> filteredEnchants = new ArrayList<>();

	private ItemRecord selectedItem;
	private final Map<Identifier, Integer> selectedEnchants = new LinkedHashMap<>();

	// Modal geometry
	private int modalX;
	private int modalY;
	private int modalW;
	private int modalH;
	private int gridX;
	private int gridY;
	private int gridW;
	private int gridH;
	private int rightX;
	private int rightW;
	private int badgeAreaY;
	private int badgeAreaH;
	private int enchListX;
	private int enchListY;
	private int enchListW;
	private int enchListH;

	// Virtual scrolling state
	private double itemScroll;
	private boolean draggingItemScroll;
	private double enchScroll;
	private boolean draggingEnchScroll;

	// Widgets
	private DreamEditBox itemSearchBox;
	private DreamEditBox weightBox;
	private DreamEditBox minBox;
	private DreamEditBox maxBox;
	private DreamEditBox enchSearchBox;
	private DreamStoneButton closeBtn;
	private DreamStoneButton clearEnchBtn;
	private DreamStoneButton cancelBtn;
	private DreamStoneButton confirmBtn;
	private @Nullable GuiEventListener focusedWidget;

	private record ItemRecord(Identifier id, ItemStack stack, String localizedName, String localizedLower, String idLower) {
	}

	private record EnchantRecord(Identifier id, String displayName, String displayLower, String idLower, int maxLevel) {
	}

	public ItemEnchantPickerOverlay(
		Minecraft minecraft,
		int screenWidth,
		int screenHeight,
		Consumer<BonusLootEntryDto> onConfirm,
		Runnable onCancel
	) {
		this.minecraft = minecraft;
		this.font = minecraft.font;
		this.onConfirm = onConfirm;
		this.onCancel = onCancel;

		this.loadRegistries();
		this.initLayout(screenWidth, screenHeight);
		this.filterItems("");
		this.filterEnchants("");
		this.setFocusedWidget(this.itemSearchBox);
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
		if (!this.allItems.isEmpty()) {
			// Default to Golden Boots or first available item
			ItemRecord def = this.allItems.getFirst();
			for (ItemRecord rec : this.allItems) {
				if (rec.id.getPath().equals("golden_boots")) {
					def = rec;
					break;
				}
			}
			this.selectedItem = def;
		}

		this.allEnchants.clear();
		if (this.minecraft.level != null) {
			this.minecraft.level.registryAccess().lookup(Registries.ENCHANTMENT).ifPresent(this::populateEnchantLookup);
		}
	}

	private void populateEnchantLookup(HolderLookup.RegistryLookup<Enchantment> lookup) {
		lookup.listElements().forEach((Holder.Reference<Enchantment> holder) -> {
			Identifier id = holder.key().identifier();
			Enchantment ench = holder.value();
			String name = ench.description().getString();
			int maxLvl = Math.max(1, Math.min(10, ench.getMaxLevel()));
			this.allEnchants.add(new EnchantRecord(
				id,
				name,
				name.toLowerCase(Locale.ROOT),
				id.toString().toLowerCase(Locale.ROOT),
				maxLvl
			));
		});
		this.allEnchants.sort(Comparator.comparing(EnchantRecord::displayLower));
	}

	public void resize(int screenWidth, int screenHeight) {
		String prevItemQ = this.itemSearchBox != null ? this.itemSearchBox.getValue() : "";
		String prevW = this.weightBox != null ? this.weightBox.getValue() : "1";
		String prevMin = this.minBox != null ? this.minBox.getValue() : "1";
		String prevMax = this.maxBox != null ? this.maxBox.getValue() : "1";
		String prevEnchQ = this.enchSearchBox != null ? this.enchSearchBox.getValue() : "";

		this.initLayout(screenWidth, screenHeight);
		this.itemSearchBox.setValue(prevItemQ);
		this.weightBox.setValue(prevW);
		this.minBox.setValue(prevMin);
		this.maxBox.setValue(prevMax);
		this.enchSearchBox.setValue(prevEnchQ);
		this.clampScrolls();
	}

	private void initLayout(int screenWidth, int screenHeight) {
		this.modalW = Math.min(screenWidth - 20, 500);
		if (this.modalW < 360) {
			this.modalW = Math.max(300, screenWidth - 8);
		}
		this.modalH = Math.min(screenHeight - 20, 292);
		if (this.modalH < 200) {
			this.modalH = Math.max(180, screenHeight - 8);
		}
		this.modalX = (screenWidth - this.modalW) / 2;
		this.modalY = (screenHeight - this.modalH) / 2;

		int pad = 8;
		int headerH = 24;
		int footerH = 26;
		int bodyTop = this.modalY + headerH + 4;
		int bodyBottom = this.modalY + this.modalH - footerH - 4;
		int bodyH = Math.max(100, bodyBottom - bodyTop);

		// Left side: 9-column Creative Inventory grid (9 * 18 = 162 + 8 scrollbar + 4 frame = 174)
		int leftX = this.modalX + pad;
		int leftW = GRID_COLS * SLOT_SIZE + 12; // 174
		if (leftW > this.modalW / 2 - 4) {
			leftW = GRID_COLS * SLOT_SIZE + 10;
		}
		this.itemSearchBox = new DreamEditBox(this.font, leftX, bodyTop, leftW, 18, Component.literal("搜索物品"))
			.withHint("搜索物品中文 / ID...");
		this.itemSearchBox.setMaxLength(64);
		this.itemSearchBox.setResponder(this::filterItems);

		this.gridX = leftX;
		this.gridY = bodyTop + 22;
		this.gridW = leftW;
		this.gridH = Math.max(54, bodyH - 22);

		// Right side: selected item card + weight/min/max + enchant badges + enchant search + enchant list
		this.rightX = leftX + leftW + 10;
		this.rightW = Math.max(120, this.modalX + this.modalW - pad - this.rightX);

		int numRowY = bodyTop + 28;
		int boxGap = 6;
		int numBoxW = Math.max(32, (this.rightW - boxGap * 2) / 3);
		this.weightBox = new DreamEditBox(this.font, this.rightX, numRowY + 10, numBoxW, 16, Component.literal("权重"));
		this.weightBox.setMaxLength(5);
		this.weightBox.setValue("1");

		this.minBox = new DreamEditBox(this.font, this.rightX + numBoxW + boxGap, numRowY + 10, numBoxW, 16, Component.literal("最小数量"));
		this.minBox.setMaxLength(3);
		this.minBox.setValue("1");

		this.maxBox = new DreamEditBox(this.font, this.rightX + (numBoxW + boxGap) * 2, numRowY + 10, this.rightW - (numBoxW + boxGap) * 2, 16, Component.literal("最大数量"));
		this.maxBox.setMaxLength(3);
		this.maxBox.setValue("1");

		this.badgeAreaY = numRowY + 30;
		this.badgeAreaH = 18;
		int clearW = 36;
		this.clearEnchBtn = new DreamStoneButton(
			this.rightX + this.rightW - clearW, this.badgeAreaY, clearW, 16, "清空",
			() -> this.selectedEnchants.clear()
		);

		int enchSearchY = this.badgeAreaY + this.badgeAreaH + 3;
		this.enchSearchBox = new DreamEditBox(this.font, this.rightX, enchSearchY, this.rightW, 18, Component.literal("搜索附魔"))
			.withHint("搜索附魔 (冰霜行者/冲击/击退...)");
		this.enchSearchBox.setMaxLength(48);
		this.enchSearchBox.setResponder(this::filterEnchants);

		this.enchListX = this.rightX;
		this.enchListY = enchSearchY + 21;
		this.enchListW = this.rightW;
		this.enchListH = Math.max(40, bodyBottom - this.enchListY);

		// Header close & footer buttons
		this.closeBtn = new DreamStoneButton(this.modalX + this.modalW - 22, this.modalY + 4, 18, 16, "×", this::closeCancelled);
		int footerBtnY = this.modalY + this.modalH - footerH + 3;
		int confirmW = 76;
		int cancelW = 54;
		this.confirmBtn = new DreamStoneButton(
			this.modalX + this.modalW - pad - confirmW, footerBtnY, confirmW, 18, "✓ 确认注入", this::confirmInjection
		).withTheme(DreamStoneButton.Theme.DREAM);
		this.cancelBtn = new DreamStoneButton(
			this.confirmBtn.getX() - 4 - cancelW, footerBtnY, cancelW, 18, "取消", this::closeCancelled
		);
	}

	private void filterItems(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		this.filteredItems.clear();
		for (ItemRecord rec : this.allItems) {
			if (q.isEmpty() || rec.localizedLower.contains(q) || rec.idLower.contains(q)) {
				this.filteredItems.add(rec);
			}
		}
		this.itemScroll = 0.0;
		this.clampScrolls();
	}

	private void filterEnchants(String query) {
		String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
		this.filteredEnchants.clear();
		for (EnchantRecord rec : this.allEnchants) {
			if (q.isEmpty() || rec.displayLower.contains(q) || rec.idLower.contains(q)) {
				this.filteredEnchants.add(rec);
			}
		}
		this.enchScroll = 0.0;
		this.clampScrolls();
	}

	private int maxItemScroll() {
		int rows = (this.filteredItems.size() + GRID_COLS - 1) / GRID_COLS;
		int contentH = rows * SLOT_SIZE + 4;
		return Math.max(0, contentH - (this.gridH - 4));
	}

	private int maxEnchScroll() {
		int contentH = this.filteredEnchants.size() * ENCH_ROW_HEIGHT + 4;
		return Math.max(0, contentH - (this.enchListH - 4));
	}

	private void clampScrolls() {
		this.itemScroll = Math.clamp(this.itemScroll, 0.0, this.maxItemScroll());
		this.enchScroll = Math.clamp(this.enchScroll, 0.0, this.maxEnchScroll());
	}

	private void closeCancelled() {
		this.setFocusedWidget(null);
		this.onCancel.run();
	}

	private void confirmInjection() {
		this.setFocusedWidget(null);
		if (DreamUiStyle.isReadOnlyLocked() || this.selectedItem == null) {
			this.onCancel.run();
			return;
		}
		int weight = Math.max(1, parseIntOr(this.weightBox.getValue(), 1));
		int minC = Math.clamp(parseIntOr(this.minBox.getValue(), 1), 1, 64);
		int maxC = Math.clamp(parseIntOr(this.maxBox.getValue(), minC), minC, 64);
		BonusLootEntryDto dto = new BonusLootEntryDto(
			this.selectedItem.id,
			weight,
			minC,
			maxC,
			new LinkedHashMap<>(this.selectedEnchants)
		);
		this.onConfirm.accept(dto);
	}

	private static int parseIntOr(String raw, int fallback) {
		if (raw == null || raw.isBlank()) {
			return fallback;
		}
		try {
			return Integer.parseInt(raw.trim());
		} catch (NumberFormatException ignored) {
			return fallback;
		}
	}

	private List<GuiEventListener> interactiveWidgets() {
		return List.of(
			this.itemSearchBox,
			this.weightBox,
			this.minBox,
			this.maxBox,
			this.enchSearchBox,
			this.closeBtn,
			this.clearEnchBtn,
			this.cancelBtn,
			this.confirmBtn
		);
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

		// Fullscreen dim backdrop + Dream green-bordered modal
		graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), DreamUiStyle.MODAL_BACKDROP);
		DreamUiStyle.drawGreenBorderBox(graphics, this.modalX, this.modalY, this.modalW, this.modalH, DreamUiStyle.MODAL_BG, DreamUiStyle.BORDER_GREEN);

		// Header
		graphics.fill(this.modalX + 2, this.modalY + 2, this.modalX + this.modalW - 2, this.modalY + 24, DreamUiStyle.HEADER_BG);
		graphics.fill(this.modalX + 2, this.modalY + 24, this.modalX + this.modalW - 2, this.modalY + 25, DreamUiStyle.DIVIDER_GREEN);
		graphics.item(DreamUiStyle.CHEST_STACK, this.modalX + 7, this.modalY + 4);
		Component headerTitle = Component.literal("物品与附魔选择器").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
		graphics.text(this.font, headerTitle, this.modalX + 27, this.modalY + 9, DreamUiStyle.TEXT_GREEN, true);
		String countStr = "(" + this.filteredItems.size() + "/" + this.allItems.size() + ")";
		graphics.text(this.font, countStr, this.modalX + 32 + this.font.width(headerTitle), this.modalY + 9, DreamUiStyle.TEXT_GRAY, true);

		// Left search + 9-column virtual Creative Inventory slot grid
		this.itemSearchBox.extractRenderState(graphics);
		this.extractItemGrid(graphics, mx, my);

		// Right: Selected item card
		int cardY = this.modalY + 28;
		graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.SPRITE_SLOT_SELECTED_GREEN, this.rightX, cardY, SLOT_SIZE, SLOT_SIZE);
		if (this.selectedItem != null) {
			graphics.item(this.selectedItem.stack, this.rightX + 1, cardY + 1);
			int textX = this.rightX + SLOT_SIZE + 6;
			int textMaxW = Math.max(20, this.rightW - SLOT_SIZE - 8);
			graphics.text(this.font, DreamUiStyle.trimToWidth(this.font, this.selectedItem.localizedName, textMaxW),
				textX, cardY + 1, DreamUiStyle.TEXT_GREEN, true);
			graphics.text(this.font, DreamUiStyle.trimToWidth(this.font, this.selectedItem.id.toString(), textMaxW),
				textX, cardY + 11, DreamUiStyle.TEXT_GRAY, true);
		}

		// Right: Weight / Min / Max labels + boxes
		int labelY = cardY + 24;
		graphics.text(this.font, "池内权重", this.weightBox.getX(), labelY, DreamUiStyle.TEXT_GRAY, true);
		graphics.text(this.font, "最小数量", this.minBox.getX(), labelY, DreamUiStyle.TEXT_GRAY, true);
		graphics.text(this.font, "最大数量", this.maxBox.getX(), labelY, DreamUiStyle.TEXT_GRAY, true);
		this.weightBox.extractRenderState(graphics);
		this.minBox.extractRenderState(graphics);
		this.maxBox.extractRenderState(graphics);

		// Right: Selected enchantments summary bar + [清空]
		this.clearEnchBtn.active = !this.selectedEnchants.isEmpty();
		this.clearEnchBtn.extractRenderState(graphics);
		int badgeTextMaxW = Math.max(20, this.rightW - this.clearEnchBtn.getWidth() - 6);
		if (this.selectedEnchants.isEmpty()) {
			graphics.text(this.font, "已选附魔: 无", this.rightX, this.badgeAreaY + 4, DreamUiStyle.TEXT_GRAY, true);
		} else {
			String summary = this.formatSelectedEnchantsSummary();
			graphics.text(this.font, DreamUiStyle.trimToWidth(this.font, "已选: " + summary, badgeTextMaxW),
				this.rightX, this.badgeAreaY + 4, DreamUiStyle.TEXT_GREEN, true);
		}

		// Right: Enchantment search & virtual scrollable list
		this.enchSearchBox.extractRenderState(graphics);
		this.extractEnchantList(graphics, mx, my);

		// Footer bar & buttons
		int footerY = this.modalY + this.modalH - 26;
		graphics.fill(this.modalX + 2, footerY, this.modalX + this.modalW - 2, footerY + 1, DreamUiStyle.DIVIDER_GREEN);
		graphics.text(this.font, "点击附魔等级可多条叠加，再点取消", this.modalX + 8, footerY + 9, DreamUiStyle.TEXT_GRAY, true);

		this.closeBtn.extractRenderState(graphics);
		this.cancelBtn.extractRenderState(graphics);
		this.confirmBtn.active = this.selectedItem != null;
		this.confirmBtn.extractRenderState(graphics);
	}

	private void extractItemGrid(GuiGraphicsExtractor graphics, int mx, int my) {
		DreamUiStyle.drawGreenBorderBox(graphics, this.gridX, this.gridY, this.gridW, this.gridH, DreamUiStyle.PANEL_BG_DARK, DreamUiStyle.BORDER_GREEN_DIM);

		int innerX = this.gridX + 2;
		int innerY = this.gridY + 2;
		int innerW = this.gridW - 4;
		int innerH = this.gridH - 4;
		graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);

		if (this.filteredItems.isEmpty()) {
			graphics.centeredText(this.font, "无匹配物品", innerX + innerW / 2, innerY + innerH / 2 - 4, DreamUiStyle.TEXT_GRAY);
		} else {
			int totalRows = (this.filteredItems.size() + GRID_COLS - 1) / GRID_COLS;
			int firstRow = Math.max(0, (int) (this.itemScroll / SLOT_SIZE));
			int lastRow = Math.min(totalRows - 1, (int) ((this.itemScroll + innerH) / SLOT_SIZE) + 1);
			int scrollInt = (int) Math.round(this.itemScroll);

			ItemRecord hoveredItem = null;
			for (int row = firstRow; row <= lastRow; row++) {
				int sy = innerY + 1 + row * SLOT_SIZE - scrollInt;
				for (int col = 0; col < GRID_COLS; col++) {
					int idx = row * GRID_COLS + col;
					if (idx >= this.filteredItems.size()) {
						break;
					}
					int sx = innerX + 1 + col * SLOT_SIZE;
					ItemRecord rec = this.filteredItems.get(idx);
					boolean isSelected = this.selectedItem != null && this.selectedItem.id.equals(rec.id);
					Identifier slotSprite = isSelected ? DreamUiStyle.SPRITE_SLOT_SELECTED_GREEN : DreamUiStyle.VANILLA_SLOT;
					graphics.blitSprite(GuiPipeline.TEXTURED, slotSprite, sx, sy, SLOT_SIZE, SLOT_SIZE);
					graphics.item(rec.stack, sx + 1, sy + 1);

					if (graphics.containsPointInScissor(mx, my)
						&& mx >= sx && mx < sx + SLOT_SIZE && my >= sy && my < sy + SLOT_SIZE) {
						graphics.fill(sx + 1, sy + 1, sx + SLOT_SIZE - 1, sy + SLOT_SIZE - 1, 0x66FFFFFF);
						graphics.requestCursor(CursorTypes.POINTING_HAND);
						hoveredItem = rec;
					}
				}
			}

			if (hoveredItem != null) {
				graphics.setComponentTooltipForNextFrame(
					this.font,
					List.of(
						hoveredItem.stack.getHoverName(),
						Component.literal(hoveredItem.id.toString()).withStyle(ChatFormatting.DARK_GRAY)
					),
					mx,
					my
				);
			}
		}

		graphics.disableScissor();
		this.drawScrollbar(graphics, this.gridX + this.gridW - 8, innerY, innerH, this.itemScroll, this.maxItemScroll(), this.draggingItemScroll, mx, my);
	}

	private void extractEnchantList(GuiGraphicsExtractor graphics, int mx, int my) {
		DreamUiStyle.drawGreenBorderBox(graphics, this.enchListX, this.enchListY, this.enchListW, this.enchListH, DreamUiStyle.PANEL_BG_DARK, DreamUiStyle.BORDER_GREEN_DIM);

		int innerX = this.enchListX + 2;
		int innerY = this.enchListY + 2;
		int innerW = this.enchListW - 10;
		int innerH = this.enchListH - 4;
		graphics.enableScissor(innerX, innerY, innerX + innerW, innerY + innerH);

		if (this.filteredEnchants.isEmpty()) {
			String msg = this.allEnchants.isEmpty() ? "未检测到世界附魔注册表" : "无匹配附魔";
			graphics.centeredText(this.font, msg, innerX + innerW / 2, innerY + innerH / 2 - 4, DreamUiStyle.TEXT_GRAY);
		} else {
			int firstIdx = Math.max(0, (int) (this.enchScroll / ENCH_ROW_HEIGHT));
			int lastIdx = Math.min(this.filteredEnchants.size() - 1, (int) ((this.enchScroll + innerH) / ENCH_ROW_HEIGHT) + 1);
			int scrollInt = (int) Math.round(this.enchScroll);

			for (int i = firstIdx; i <= lastIdx; i++) {
				EnchantRecord rec = this.filteredEnchants.get(i);
				int ry = innerY + 1 + i * ENCH_ROW_HEIGHT - scrollInt;
				Integer activeLvl = this.selectedEnchants.get(rec.id);

				if (graphics.containsPointInScissor(mx, my) && mx >= innerX && mx < innerX + innerW && my >= ry && my < ry + ENCH_ROW_HEIGHT) {
					graphics.fill(innerX, ry, innerX + innerW, ry + ENCH_ROW_HEIGHT - 1, DreamUiStyle.ROW_HOVER_BG);
				}
				graphics.fill(innerX, ry + ENCH_ROW_HEIGHT - 1, innerX + innerW, ry + ENCH_ROW_HEIGHT, 0x22FFFFFF);

				int lvlBtnW = 16;
				int lvlGap = 2;
				int lvlsTotalW = rec.maxLevel * lvlBtnW + Math.max(0, rec.maxLevel - 1) * lvlGap;
				int lvlsStartX = innerX + innerW - lvlsTotalW - 2;

				int nameMaxW = Math.max(24, lvlsStartX - innerX - 6);
				String nameTrim = DreamUiStyle.trimToWidth(this.font, rec.displayName, nameMaxW);
				graphics.text(this.font, nameTrim, innerX + 3, ry + 6,
					activeLvl != null ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE, true);

				for (int lv = 1; lv <= rec.maxLevel; lv++) {
					int bx = lvlsStartX + (lv - 1) * (lvlBtnW + lvlGap);
					int by = ry + 2;
					int bh = 15;
					boolean isSel = activeLvl != null && activeLvl == lv;
					boolean btnHover = graphics.containsPointInScissor(mx, my)
						&& mx >= bx && mx < bx + lvlBtnW && my >= by && my < by + bh;
					Identifier sprite = isSel
						? DreamUiStyle.SPRITE_BUTTON_DREAM_HIGHLIGHTED
						: (btnHover ? DreamUiStyle.SPRITE_BUTTON_HIGHLIGHTED_GREEN : DreamUiStyle.VANILLA_BUTTON);
					graphics.blitSprite(GuiPipeline.TEXTURED, sprite, bx, by, lvlBtnW, bh);
					graphics.centeredText(this.font, DreamUiStyle.toRoman(lv), bx + lvlBtnW / 2, by + 4,
						isSel ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE);
					if (btnHover) {
						graphics.requestCursor(CursorTypes.POINTING_HAND);
					}
				}
			}
		}

		graphics.disableScissor();
		this.drawScrollbar(graphics, this.enchListX + this.enchListW - 8, innerY, innerH, this.enchScroll, this.maxEnchScroll(), this.draggingEnchScroll, mx, my);
	}

	private void drawScrollbar(GuiGraphicsExtractor graphics, int barX, int barY, int barH, double scroll, int maxScroll, boolean dragging, int mx, int my) {
		if (maxScroll <= 0) {
			return;
		}
		int barW = 6;
		graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.VANILLA_SCROLLER_BG, barX, barY, barW, barH);
		int contentH = barH + maxScroll;
		int thumbH = Math.clamp((int) ((float) (barH * barH) / contentH), 20, Math.max(20, barH - 4));
		int thumbY = barY + (int) Math.round((scroll / maxScroll) * (barH - thumbH));
		graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.VANILLA_SCROLLER, barX, thumbY, barW, thumbH);
		if (mx >= barX && mx < barX + barW && my >= barY && my < barY + barH) {
			graphics.requestCursor(dragging ? CursorTypes.RESIZE_NS : CursorTypes.POINTING_HAND);
		}
	}

	private String formatSelectedEnchantsSummary() {
		StringBuilder sb = new StringBuilder();
		for (Map.Entry<Identifier, Integer> entry : this.selectedEnchants.entrySet()) {
			if (!sb.isEmpty()) {
				sb.append(", ");
			}
			String name = entry.getKey().getPath();
			for (EnchantRecord rec : this.allEnchants) {
				if (rec.id.equals(entry.getKey())) {
					name = rec.displayName;
					break;
				}
			}
			sb.append(name).append(' ').append(DreamUiStyle.toRoman(entry.getValue()));
		}
		return sb.toString();
	}

	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mx = event.x();
		double my = event.y();

		// Click outside modal closes it cleanly
		if (mx < this.modalX || mx >= this.modalX + this.modalW || my < this.modalY || my >= this.modalY + this.modalH) {
			this.closeCancelled();
			return true;
		}

		// Standard child widgets first
		for (GuiEventListener widget : this.interactiveWidgets()) {
			if (widget.mouseClicked(event, doubleClick)) {
				this.setFocusedWidget(widget);
				return true;
			}
		}

		// Left grid scrollbar check
		int gridBarX = this.gridX + this.gridW - 8;
		if (this.maxItemScroll() > 0 && mx >= gridBarX && mx < gridBarX + 6 && my >= this.gridY + 2 && my < this.gridY + this.gridH - 2) {
			this.draggingItemScroll = true;
			return true;
		}

		// Left 9-column slot selection
		int gInnerX = this.gridX + 2;
		int gInnerY = this.gridY + 2;
		int gInnerW = GRID_COLS * SLOT_SIZE + 2;
		int gInnerH = this.gridH - 4;
		if (event.isLeftMouse() && mx >= gInnerX && mx < gInnerX + gInnerW && my >= gInnerY && my < gInnerY + gInnerH) {
			int col = (int) ((mx - gInnerX - 1) / SLOT_SIZE);
			int row = (int) ((my - gInnerY - 1 + this.itemScroll) / SLOT_SIZE);
			if (col >= 0 && col < GRID_COLS && row >= 0) {
				int idx = row * GRID_COLS + col;
				if (idx >= 0 && idx < this.filteredItems.size()) {
					this.selectedItem = this.filteredItems.get(idx);
					DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
					this.setFocusedWidget(null);
					return true;
				}
			}
		}

		// Right enchant scrollbar check
		int enchBarX = this.enchListX + this.enchListW - 8;
		if (this.maxEnchScroll() > 0 && mx >= enchBarX && mx < enchBarX + 6 && my >= this.enchListY + 2 && my < this.enchListY + this.enchListH - 2) {
			this.draggingEnchScroll = true;
			return true;
		}

		// Right enchant level button click
		int eInnerX = this.enchListX + 2;
		int eInnerY = this.enchListY + 2;
		int eInnerW = this.enchListW - 10;
		int eInnerH = this.enchListH - 4;
		if (event.isLeftMouse() && mx >= eInnerX && mx < eInnerX + eInnerW && my >= eInnerY && my < eInnerY + eInnerH) {
			int idx = (int) ((my - eInnerY - 1 + this.enchScroll) / ENCH_ROW_HEIGHT);
			if (idx >= 0 && idx < this.filteredEnchants.size()) {
				EnchantRecord rec = this.filteredEnchants.get(idx);
				int lvlBtnW = 16;
				int lvlGap = 2;
				int lvlsTotalW = rec.maxLevel * lvlBtnW + Math.max(0, rec.maxLevel - 1) * lvlGap;
				int lvlsStartX = eInnerX + eInnerW - lvlsTotalW - 2;
				for (int lv = 1; lv <= rec.maxLevel; lv++) {
					int bx = lvlsStartX + (lv - 1) * (lvlBtnW + lvlGap);
					if (mx >= bx && mx < bx + lvlBtnW) {
						Integer cur = this.selectedEnchants.get(rec.id);
						if (cur != null && cur == lv) {
							this.selectedEnchants.remove(rec.id);
						} else {
							this.selectedEnchants.put(rec.id, lv);
						}
						DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
						this.setFocusedWidget(null);
						return true;
					}
				}
			}
		}

		this.setFocusedWidget(null);
		return true;
	}

	public boolean mouseReleased(MouseButtonEvent event) {
		this.draggingItemScroll = false;
		this.draggingEnchScroll = false;
		if (this.focusedWidget != null) {
			this.focusedWidget.mouseReleased(event);
		}
		return true;
	}

	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.draggingItemScroll) {
			int max = this.maxItemScroll();
			if (max > 0) {
				int innerH = this.gridH - 4;
				int thumbH = Math.clamp((int) ((float) (innerH * innerH) / (innerH + max)), 20, Math.max(20, innerH - 4));
				double scale = (double) max / Math.max(1, innerH - thumbH);
				this.itemScroll = Math.clamp(this.itemScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		if (this.draggingEnchScroll) {
			int max = this.maxEnchScroll();
			if (max > 0) {
				int innerH = this.enchListH - 4;
				int thumbH = Math.clamp((int) ((float) (innerH * innerH) / (innerH + max)), 20, Math.max(20, innerH - 4));
				double scale = (double) max / Math.max(1, innerH - thumbH);
				this.enchScroll = Math.clamp(this.enchScroll + dy * scale, 0.0, max);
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
			this.itemScroll = Math.clamp(this.itemScroll - scrollY * SLOT_SIZE * 2.0, 0.0, this.maxItemScroll());
			return true;
		}
		if (mx >= this.enchListX && mx < this.enchListX + this.enchListW && my >= this.enchListY && my < this.enchListY + this.enchListH) {
			this.enchScroll = Math.clamp(this.enchScroll - scrollY * ENCH_ROW_HEIGHT * 1.5, 0.0, this.maxEnchScroll());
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
			this.confirmInjection();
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
