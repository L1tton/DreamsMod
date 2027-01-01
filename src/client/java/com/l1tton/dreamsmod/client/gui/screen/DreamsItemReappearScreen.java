package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.widget.DreamEditBox;
import com.l1tton.dreamsmod.client.gui.widget.DreamSliderWidget;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ItemReappearConfig;
import com.l1tton.dreamsmod.config.ModuleSpec;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.config.Pillar;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Dedicated dual-card configuration sub-screen for Evidence 2.6.6 ("熔炉与容器取出物品重现").
 * Accessible from the top entry row inside "二、证据隐藏 -> 其他 (misc)".
 * Supports adaptive 2-column (wide) and scrollable 1-column (narrow) layout,
 * inline [✎] probability editing, and {@link MultiItemPickerOverlay} multi-item selection.
 */
public class DreamsItemReappearScreen extends DreamsBaseScreen {
	private static final ItemStack FURNACE_STACK = new ItemStack(Items.FURNACE);
	private static final ItemStack BLAST_FURNACE_STACK = new ItemStack(Items.BLAST_FURNACE);
	private static final ItemStack SMOKER_STACK = new ItemStack(Items.SMOKER);
	private static final ItemStack BARREL_STACK = new ItemStack(Items.BARREL);
	private static final ItemStack SHULKER_STACK = new ItemStack(Items.SHULKER_BOX);
	private static final ItemStack ENDER_CHEST_STACK = new ItemStack(Items.ENDER_CHEST);

	private static final int PROB_STRIP_H = 26;
	private static final int NARROW_CARD_H = 122;
	private static final int CARD_GAP = 6;
	private static final int PILL_H = 18;
	private static final int PILL_GAP_X = 4;
	private static final int PILL_GAP_Y = 4;

	private String searchQuery = "";
	private boolean probEditing;

	// Layout geometry
	private int panelLeft;
	private int panelWidth;
	private int bodyTop;
	private int bodyHeight;
	private int cardsX;
	private int cardsY;
	private int cardsW;
	private int cardsH;
	private boolean lockedLayout;
	private boolean narrowStacked;

	// Scroll states
	private double stackScroll;
	private boolean draggingStackScroll;
	private double furnaceCapsScroll;
	private boolean draggingFurnaceCapsScroll;
	private int furnaceCapsContentH;
	private double containerCapsScroll;
	private boolean draggingContainerCapsScroll;
	private int containerCapsContentH;

	// Card viewport & pill hitboxes refreshed every frame
	private int fCapsX, fCapsY, fCapsW, fCapsH;
	private int cCapsX, cCapsY, cCapsW, cCapsH;
	private final List<CapsuleHitbox> furnacePills = new ArrayList<>();
	private final List<CapsuleHitbox> containerPills = new ArrayList<>();

	// Standard top / tab / probability / footer widgets
	private DreamEditBox searchBox;
	private final Map<String, DreamStoneButton> tabButtons = new LinkedHashMap<>();
	private DreamSliderWidget probSlider;
	private DreamStoneButton probEditBtn;
	private DreamEditBox probEditBox;
	private DreamStoneButton probConfirmBtn;
	private DreamStoneButton probResetBtn;
	private DreamStoneButton footerDreamBtn;
	private DreamStoneButton footerResetBtn;

	// Card widgets (manually positioned & scissor-clipped when narrow-stacked)
	private DreamStoneButton furnaceToggleBtn;
	private DreamStoneButton furnaceResetBtn;
	private DreamStoneButton furnaceSpecBtn;
	private DreamStoneButton furnaceAllBtn;
	private DreamStoneButton furnacePickBtn;
	private DreamStoneButton furnaceClearBtn;

	private DreamStoneButton containerToggleBtn;
	private DreamStoneButton containerResetBtn;
	private DreamStoneButton containerSpecBtn;
	private DreamStoneButton containerAllBtn;
	private DreamStoneButton containerPickBtn;
	private DreamStoneButton containerClearBtn;

	private @Nullable MultiItemPickerOverlay pickerOverlay;

	private record CapsuleHitbox(Identifier itemId, ItemStack stack, int x, int y, int w, int h, int rmX, int rmW) {
	}

	public DreamsItemReappearScreen() {
		super(Component.literal("熔炉与容器取出物品重现"));
	}

	@Override
	protected void init() {
		String prevProbEditText = (this.probEditing && this.probEditBox != null) ? this.probEditBox.getValue() : null;
		this.tabButtons.clear();
		this.lockedLayout = DreamUiStyle.isReadOnlyLocked();

		this.panelWidth = Math.min(this.width - 16, 620);
		if (this.panelWidth < 340) {
			this.panelWidth = Math.max(260, this.width - 8);
		}
		this.panelLeft = (this.width - this.panelWidth) / 2;

		// Top bar: [< 返回「其他」] + furnace icon/title + right [search box] + 3px + [18x18 pixel gear]
		this.addRenderableWidget(new DreamStoneButton(
			this.panelLeft, 5, 72, 18, "< 返回「其他」", this::returnToMisc
		));

		int gearX = this.panelLeft + this.panelWidth - 18;
		DreamStoneButton gearBtn = this.addRenderableWidget(
			new DreamStoneButton(gearX, 5, 18, 18, Component.empty(), this::openSettings)
				.withIcon(DreamUiStyle::drawGearIcon)
		);
		gearBtn.setTooltip(Tooltip.create(Component.literal("模组设置 (快捷键 / 常规设置)")));

		int titleMinRight = this.panelLeft + 98 + this.font.width("熔炉与容器取出物品重现") + 8;
		int maxSearchW = Math.max(54, gearX - 3 - titleMinRight);
		int searchW = Math.min(Math.min(160, maxSearchW), Math.max(54, this.panelWidth / 4));
		this.searchBox = this.addRenderableWidget(new DreamEditBox(
			this.font,
			gearX - 3 - searchW,
			5,
			searchW,
			18,
			Component.literal("搜索物品")
		).withHint("搜索物品..."));
		this.searchBox.setMaxLength(64);
		this.searchBox.setValue(this.searchQuery);
		this.searchBox.setResponder(text -> {
			if (!text.equals(this.searchQuery)) {
				this.searchQuery = text;
				this.furnaceCapsScroll = 0.0;
				this.containerCapsScroll = 0.0;
			}
		});

		// Same-pillar 6 Evidence Hiding tabs ("其他" highlighted)
		List<ModuleSpec> siblings = OptionRegistry.modulesByPillar(Pillar.EVIDENCE);
		int tabY = 29;
		int tabGap = 3;
		int totalGap = tabGap * Math.max(0, siblings.size() - 1);
		int tabW = Math.max(40, (this.panelWidth - totalGap) / Math.max(1, siblings.size()));
		int curX = this.panelLeft;
		for (int i = 0; i < siblings.size(); i++) {
			ModuleSpec sibling = siblings.get(i);
			int w = (i == siblings.size() - 1) ? (this.panelLeft + this.panelWidth - curX) : tabW;
			boolean isMisc = "misc".equals(sibling.id());
			DreamStoneButton tabBtn = new DreamStoneButton(curX, tabY, w, 18, sibling.title(), () -> switchToModule(sibling))
				.withTheme(isMisc ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
			if (w >= 86) {
				tabBtn.withIcon((g, ix, iy) -> DreamUiStyle.drawModuleIcon(g, sibling, ix, iy));
			}
			this.addRenderableWidget(tabBtn);
			this.tabButtons.put(sibling.id(), tabBtn);
			curX += w + tabGap;
		}

		// Main panel bounds
		this.bodyTop = this.lockedLayout ? 72 : 52;
		int footerTop = this.height - 26;
		this.bodyHeight = Math.max(108, footerTop - 6 - this.bodyTop);

		// Top probability strip inside main panel
		int stripY = this.bodyTop + 5;
		int stripBtnY = stripY + (PROB_STRIP_H - 18) / 2;
		int stripRight = this.panelLeft + this.panelWidth - 8;
		int rstW = 36;
		int editW = 20;
		int sliderW = Math.min(132, Math.max(76, this.panelWidth / 3));

		this.probResetBtn = this.addRenderableWidget(new DreamStoneButton(
			stripRight - rstW, stripBtnY, rstW, 18, "重置", this::resetProbability
		));
		int editX = this.probResetBtn.getX() - 3 - editW;
		int sliderX = editX - 2 - sliderW;

		this.probSlider = this.addRenderableWidget(new DreamSliderWidget(
			sliderX, stripBtnY, sliderW, 18,
			ClientConfigBridge.getConfig().getItemReappear().prob(),
			ratio -> String.format(Locale.ROOT, "%.2f", ClientConfigBridge.getConfig().getItemReappear().prob()),
			this::onProbPreview,
			this::onProbCommit
		));
		this.probEditBtn = this.addRenderableWidget(
			new DreamStoneButton(editX, stripBtnY, editW, 18, "✎", this::enterProbEdit).withTakeFocus(false)
		);

		this.probEditBox = this.addRenderableWidget(new DreamEditBox(
			this.font, sliderX, stripBtnY, sliderW, 18, Component.literal("触发概率")
		)
			.withOnEnter(this::commitProbEdit)
			.withOnEscape(this::cancelProbEdit)
			.withOnBlur(this::commitProbEdit));
		this.probEditBox.setMaxLength(12);
		if (prevProbEditText != null && !this.lockedLayout) {
			this.probEditBox.setValue(prevProbEditText);
		} else {
			this.probEditing = false;
		}

		this.probConfirmBtn = this.addRenderableWidget(
			new DreamStoneButton(editX, stripBtnY, editW, 18, "✓", this::commitProbEdit)
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withTakeFocus(false)
		);

		// Dual-card container area
		this.cardsX = this.panelLeft + 6;
		this.cardsY = stripY + PROB_STRIP_H + 5;
		this.cardsW = this.panelWidth - 12;
		this.cardsH = Math.max(60, this.bodyTop + this.bodyHeight - 6 - this.cardsY);
		this.narrowStacked = this.cardsW < 368 || this.cardsH < 108;

		// Build card buttons (rendered & dispatched inside card area with scissor support)
		this.furnaceToggleBtn = new DreamStoneButton(0, 0, 38, 18, Component.empty(), this::toggleFurnace);
		this.furnaceResetBtn = new DreamStoneButton(0, 0, 34, 18, "重置", this::resetFurnace);
		this.furnaceSpecBtn = new DreamStoneButton(0, 0, 60, 16, "指定物品", () -> setFurnaceAllItems(false));
		this.furnaceAllBtn = new DreamStoneButton(0, 0, 60, 16, "全部物品", () -> setFurnaceAllItems(true));
		this.furnacePickBtn = new DreamStoneButton(0, 0, 76, 18, "+ 选择物品...", () -> openPicker(MultiItemPickerOverlay.Mode.FURNACE))
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.furnaceClearBtn = new DreamStoneButton(0, 0, 36, 18, "清空", this::clearFurnaceItems);

		this.containerToggleBtn = new DreamStoneButton(0, 0, 38, 18, Component.empty(), this::toggleContainer);
		this.containerResetBtn = new DreamStoneButton(0, 0, 34, 18, "重置", this::resetContainer);
		this.containerSpecBtn = new DreamStoneButton(0, 0, 60, 16, "指定物品", () -> setContainerAllItems(false));
		this.containerAllBtn = new DreamStoneButton(0, 0, 60, 16, "全部物品", () -> setContainerAllItems(true));
		this.containerPickBtn = new DreamStoneButton(0, 0, 76, 18, "+ 选择物品...", () -> openPicker(MultiItemPickerOverlay.Mode.CONTAINER))
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.containerClearBtn = new DreamStoneButton(0, 0, 36, 18, "清空", this::clearContainerItems);

		// Footer bar (shared DreamUiStyle anchors; NO text [设置] button)
		int gap = DreamUiStyle.FOOTER_ACTION_GAP;
		int doneW = DreamUiStyle.FOOTER_DONE_WIDTH;
		int resetW = DreamUiStyle.FOOTER_RESET_WIDTH;
		int dreamW = DreamUiStyle.FOOTER_DREAM_BUTTON_WIDTH;
		int doneX = this.panelLeft + this.panelWidth - doneW;
		int resetX = doneX - gap - resetW;
		int dreamX = DreamUiStyle.footerDreamButtonX(this.width);

		this.footerDreamBtn = this.addRenderableWidget(
			new DreamStoneButton(dreamX, footerTop, dreamW, 20, "Dream 推荐", this::applyDreamPreset)
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withIcon((g, ix, iy) -> g.item(DreamUiStyle.EMERALD_STACK, ix, iy))
		);
		this.footerResetBtn = this.addRenderableWidget(
			new DreamStoneButton(resetX, footerTop, resetW, 20, "恢复默认", this::resetAllReappear)
		);
		this.addRenderableWidget(
			new DreamStoneButton(doneX, footerTop, doneW, 20, "返回", this::returnToMisc)
		);

		if (this.pickerOverlay != null) {
			this.pickerOverlay.resize(this.width, this.height);
		}
		this.refreshAllStates();
	}

	// =========================================================================
	// Config Mutation Helpers
	// =========================================================================
	private ItemReappearConfig currentConfig() {
		return ClientConfigBridge.getConfig().getItemReappear();
	}

	private void commitUpdated(ItemReappearConfig updated) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.refreshAllStates();
			return;
		}
		ClientConfigBridge.getConfig().setItemReappear(updated);
		DreamUiStyle.commitConfigChange(false);
		this.refreshAllStates();
	}

	private void onProbPreview(double ratio) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		double snapped = Math.round(Math.clamp(ratio, 0.0, 1.0) * 20.0) / 20.0;
		ClientConfigBridge.getConfig().setItemReappear(currentConfig().withProb(snapped));
		this.refreshLiveWidgets();
	}

	private void onProbCommit() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.refreshAllStates();
			return;
		}
		DreamUiStyle.commitConfigChange(false);
		this.refreshAllStates();
	}

	private void enterProbEdit() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.probEditing = true;
		this.probEditBox.setValue(String.format(Locale.ROOT, "%.2f", currentConfig().prob()));
		this.probEditBox.moveCursorToEnd(false);
		this.probEditBox.setHighlightPos(0);
		this.refreshProbVisibility();
		this.setFocused(this.probEditBox);
	}

	private void commitProbEdit() {
		if (!this.probEditing) {
			return;
		}
		this.probEditing = false;
		if (this.getFocused() == this.probEditBox) {
			this.setFocused(null);
		}
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.refreshAllStates();
			return;
		}
		String raw = this.probEditBox.getValue().trim();
		try {
			double parsed = Double.parseDouble(raw);
			if (Double.isFinite(parsed)) {
				ClientConfigBridge.getConfig().setItemReappear(currentConfig().withProb(parsed));
			}
		} catch (NumberFormatException ignored) {
			// Keep previous valid value
		}
		DreamUiStyle.commitConfigChange(false);
		this.refreshAllStates();
	}

	private void cancelProbEdit() {
		if (!this.probEditing) {
			return;
		}
		this.probEditing = false;
		if (this.getFocused() == this.probEditBox) {
			this.setFocused(null);
		}
		this.refreshProbVisibility();
	}

	private void resetProbability() {
		this.probEditing = false;
		commitUpdated(currentConfig().resetProb());
	}

	private void toggleFurnace() {
		ItemReappearConfig r = currentConfig();
		boolean next = !r.furnaceEnabled();
		ItemReappearConfig updated = r.withFurnaceEnabled(next);
		if (next && !updated.furnaceAllItems() && updated.furnaceItems().isEmpty()) {
			updated = updated.withFurnaceItems(Set.of(ItemReappearConfig.IRON_INGOT));
		}
		commitUpdated(updated);
	}

	private void resetFurnace() {
		commitUpdated(currentConfig().resetFurnace());
	}

	private void setFurnaceAllItems(boolean all) {
		commitUpdated(currentConfig().withFurnaceAllItems(all));
	}

	private void clearFurnaceItems() {
		commitUpdated(currentConfig().withFurnaceItems(Set.of()));
	}

	private void removeFurnaceItem(Identifier id) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		LinkedHashSet<Identifier> next = new LinkedHashSet<>(currentConfig().furnaceItems());
		if (next.remove(id)) {
			commitUpdated(currentConfig().withFurnaceItems(next));
		}
	}

	private void toggleContainer() {
		ItemReappearConfig r = currentConfig();
		commitUpdated(r.withContainerEnabled(!r.containerEnabled()));
	}

	private void resetContainer() {
		commitUpdated(currentConfig().resetContainer());
	}

	private void setContainerAllItems(boolean all) {
		commitUpdated(currentConfig().withContainerAllItems(all));
	}

	private void clearContainerItems() {
		commitUpdated(currentConfig().withContainerItems(Set.of()));
	}

	private void removeContainerItem(Identifier id) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		LinkedHashSet<Identifier> next = new LinkedHashSet<>(currentConfig().containerItems());
		if (next.remove(id)) {
			commitUpdated(currentConfig().withContainerItems(next));
		}
	}

	private void applyDreamPreset() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		ClientConfigBridge.getConfig().applyDreamItemReappear();
		DreamUiStyle.commitConfigChange(false);
		this.refreshAllStates();
	}

	private void resetAllReappear() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		ClientConfigBridge.getConfig().resetItemReappear();
		DreamUiStyle.commitConfigChange(false);
		this.refreshAllStates();
	}

	private void openPicker(MultiItemPickerOverlay.Mode mode) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		ItemReappearConfig r = currentConfig();
		Set<Identifier> initial = (mode == MultiItemPickerOverlay.Mode.FURNACE) ? r.furnaceItems() : r.containerItems();
		this.pickerOverlay = new MultiItemPickerOverlay(
			this.minecraft,
			this.width,
			this.height,
			mode,
			initial,
			selected -> {
				this.pickerOverlay = null;
				if (!DreamUiStyle.isReadOnlyLocked()) {
					ItemReappearConfig cur = currentConfig();
					ItemReappearConfig updated = (mode == MultiItemPickerOverlay.Mode.FURNACE)
						? cur.withFurnaceAllItems(false).withFurnaceItems(selected)
						: cur.withContainerAllItems(false).withContainerItems(selected);
					commitUpdated(updated);
				}
			},
			() -> {
				this.pickerOverlay = null;
				if (!DreamUiStyle.isReadOnlyLocked()) {
					ItemReappearConfig cur = currentConfig();
					ItemReappearConfig updated = (mode == MultiItemPickerOverlay.Mode.FURNACE)
						? cur.withFurnaceAllItems(true)
						: cur.withContainerAllItems(true);
					commitUpdated(updated);
				}
			},
			() -> this.pickerOverlay = null
		);
	}

	// =========================================================================
	// State Synchronization
	// =========================================================================
	private void refreshProbVisibility() {
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		if (locked && this.probEditing) {
			this.probEditing = false;
		}
		this.probSlider.setVisible(!this.probEditing);
		this.probEditBtn.setVisible(!this.probEditing);
		this.probEditBox.setVisible(this.probEditing);
		this.probConfirmBtn.setVisible(this.probEditing);
	}

	private void refreshLiveWidgets() {
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		ItemReappearConfig r = cfg.getItemReappear();

		this.probSlider.setDreamHighlighted(r.isProbDreamMatch());
		this.probResetBtn.active = !locked && r.isProbModified();

		for (Map.Entry<String, DreamStoneButton> entry : this.tabButtons.entrySet()) {
			ModuleSpec mod = OptionRegistry.getModule(entry.getKey());
			if (mod == null) {
				continue;
			}
			int count = locked ? 0 : cfg.countModifiedModule(mod.id());
			entry.getValue().setMessage(Component.literal(count > 0 ? mod.title() + " (" + count + ")" : mod.title()));
		}
		if (this.footerResetBtn != null) {
			this.footerResetBtn.active = !locked && r.isModified();
		}
	}

	private void refreshAllStates() {
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		ItemReappearConfig r = currentConfig();

		this.refreshProbVisibility();
		this.probSlider.setRatioSilently(r.prob());
		this.probSlider.active = !locked;
		this.probEditBtn.active = !locked;
		this.probEditBox.setEditable(!locked);
		this.probEditBox.active = !locked;
		this.probConfirmBtn.active = !locked;

		// Furnace card buttons
		this.furnaceToggleBtn.setMessage(r.furnaceEnabled()
			? Component.literal("开启").withStyle(ChatFormatting.GREEN)
			: Component.literal("关闭").withStyle(ChatFormatting.RED));
		this.furnaceToggleBtn.setTheme(r.isFurnaceDreamMatch() ? DreamStoneButton.Theme.DREAM : DreamStoneButton.Theme.NORMAL);
		this.furnaceToggleBtn.active = !locked;
		this.furnaceResetBtn.active = !locked && r.isFurnaceModified();
		this.furnaceSpecBtn.setTheme(!r.furnaceAllItems() ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
		this.furnaceSpecBtn.active = !locked;
		this.furnaceAllBtn.setTheme(r.furnaceAllItems() ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
		this.furnaceAllBtn.active = !locked;
		this.furnacePickBtn.active = !locked;
		this.furnaceClearBtn.active = !locked && !r.furnaceItems().isEmpty();

		// Container card buttons
		this.containerToggleBtn.setMessage(r.containerEnabled()
			? Component.literal("开启").withStyle(ChatFormatting.GREEN)
			: Component.literal("关闭").withStyle(ChatFormatting.RED));
		this.containerToggleBtn.setTheme(DreamStoneButton.Theme.NORMAL);
		this.containerToggleBtn.active = !locked;
		this.containerResetBtn.active = !locked && r.isContainerModified();
		this.containerSpecBtn.setTheme(!r.containerAllItems() ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
		this.containerSpecBtn.active = !locked;
		this.containerAllBtn.setTheme(r.containerAllItems() ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
		this.containerAllBtn.active = !locked;
		this.containerPickBtn.active = !locked;
		this.containerClearBtn.active = !locked && !r.containerItems().isEmpty();

		if (this.footerDreamBtn != null) {
			this.footerDreamBtn.active = !locked;
		}
		this.refreshLiveWidgets();
	}

	private void switchToModule(ModuleSpec target) {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsCategoryScreen(target.id()));
	}

	private void returnToMisc() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsCategoryScreen("misc"));
	}

	private void openSettings() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsSettingsScreen(DreamsItemReappearScreen::new));
	}

	@Override
	protected void onAuthStateChanged() {
		if (DreamUiStyle.isReadOnlyLocked() && this.pickerOverlay != null) {
			this.pickerOverlay.clearFocus();
			this.pickerOverlay = null;
		}
		super.onAuthStateChanged();
	}

	@Override
	protected void onLootCatalogChanged() {
		if (this.pickerOverlay != null) {
			this.pickerOverlay.refreshSmeltableCatalog();
		}
	}

	@Override
	protected void flushPendingEdits() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.discardPendingEdits();
			return;
		}
		if (this.probEditing) {
			this.commitProbEdit();
		} else if (this.probSlider != null) {
			this.probSlider.flushPendingCommit();
		}
	}

	@Override
	protected void discardPendingEdits() {
		if (this.pickerOverlay != null) {
			this.pickerOverlay.clearFocus();
			this.pickerOverlay = null;
		}
		this.probEditing = false;
		if (this.probSlider != null) {
			this.probSlider.discardPendingCommit();
		}
	}

	@Override
	public void removed() {
		if (this.pickerOverlay != null) {
			this.pickerOverlay.clearFocus();
			this.pickerOverlay = null;
		}
		super.removed();
	}

	// =========================================================================
	// Card Geometry & Scroll Helpers
	// =========================================================================
	private int maxStackScroll() {
		if (!this.narrowStacked) {
			return 0;
		}
		int contentH = NARROW_CARD_H * 2 + CARD_GAP;
		return Math.max(0, contentH - this.cardsH);
	}

	private int maxFurnaceCapsScroll() {
		return Math.max(0, this.furnaceCapsContentH - Math.max(16, this.fCapsH - 14));
	}

	private int maxContainerCapsScroll() {
		return Math.max(0, this.containerCapsContentH - Math.max(16, this.cCapsH - 14));
	}

	private void clampScrolls() {
		this.stackScroll = Math.clamp(this.stackScroll, 0.0, this.maxStackScroll());
		this.furnaceCapsScroll = Math.clamp(this.furnaceCapsScroll, 0.0, this.maxFurnaceCapsScroll());
		this.containerCapsScroll = Math.clamp(this.containerCapsScroll, 0.0, this.maxContainerCapsScroll());
	}

	private List<DreamStoneButton> allCardButtons() {
		return List.of(
			this.furnaceToggleBtn, this.furnaceResetBtn, this.furnaceSpecBtn, this.furnaceAllBtn, this.furnacePickBtn, this.furnaceClearBtn,
			this.containerToggleBtn, this.containerResetBtn, this.containerSpecBtn, this.containerAllBtn, this.containerPickBtn, this.containerClearBtn
		);
	}

	// =========================================================================
	// Rendering
	// =========================================================================
	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (this.pickerOverlay != null) {
			graphics.extractWithoutMouse(() -> this.extractScreenBody(graphics));
			graphics.nextStratum();
			this.pickerOverlay.extractRenderState(graphics);
		} else {
			this.extractScreenBody(graphics);
		}
	}

	private void extractScreenBody(GuiGraphicsExtractor graphics) {
		int mx = graphics.mouseX();
		int my = graphics.mouseY();
		ItemReappearConfig r = currentConfig();

		// Top bar backdrop
		graphics.fill(0, 0, this.width, 26, DreamUiStyle.HEADER_BG);
		graphics.fill(0, 25, this.width, 26, DreamUiStyle.DIVIDER_GREEN);

		// Title beside [< 返回「其他」]
		int iconX = this.panelLeft + 76;
		graphics.item(FURNACE_STACK, iconX, 6);
		int maxTitleW = Math.max(24, this.searchBox.getX() - (iconX + 20) - 6);
		String trimmedTitle = DreamUiStyle.trimToWidth(this.font, "熔炉与容器取出物品重现", maxTitleW);
		graphics.text(
			this.font,
			Component.literal(trimmedTitle).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			iconX + 20,
			10,
			DreamUiStyle.TEXT_WHITE,
			true
		);

		// Optional gold read-only lock banner
		if (this.lockedLayout) {
			DreamUiStyle.drawReadOnlyLockBanner(graphics, this.font, this.panelLeft, 50, this.panelWidth, 18);
		}

		// Main green-bordered body panel
		DreamUiStyle.drawGreenBorderBox(graphics, this.panelLeft, this.bodyTop, this.panelWidth, this.bodyHeight);

		// Top probability strip frame + 2px status bar + icon + "触发概率"
		int stripX = this.panelLeft + 6;
		int stripY = this.bodyTop + 5;
		int stripW = this.panelWidth - 12;
		graphics.fill(stripX, stripY, stripX + stripW, stripY + PROB_STRIP_H, DreamUiStyle.PANEL_BG_DARK);
		graphics.outline(stripX, stripY, stripW, PROB_STRIP_H, 0xFF3A523A);

		int pBarX = stripX + 4;
		if (r.isProbDreamMatch()) {
			graphics.fill(pBarX, stripY + 3, pBarX + 2, stripY + PROB_STRIP_H - 3, DreamUiStyle.STATUS_DREAM);
		} else if (r.isProbModified()) {
			graphics.fill(pBarX, stripY + 3, pBarX + 2, stripY + PROB_STRIP_H - 3, DreamUiStyle.STATUS_CUSTOM);
		}
		graphics.item(FURNACE_STACK, pBarX + 6, stripY + 5);
		graphics.text(this.font, "触发概率", pBarX + 26, stripY + 9, DreamUiStyle.TEXT_WHITE, true);

		// Dual cards (wide 2-column vs narrow 1-column with scissor + scrollbar)
		this.clampScrolls();
		this.furnacePills.clear();
		this.containerPills.clear();

		if (this.narrowStacked) {
			int viewW = this.maxStackScroll() > 0 ? this.cardsW - 8 : this.cardsW;
			int scrollInt = (int) Math.round(this.stackScroll);
			graphics.enableScissor(this.cardsX, this.cardsY, this.cardsX + viewW, this.cardsY + this.cardsH);
			this.extractCard(graphics, true, this.cardsX, this.cardsY - scrollInt, viewW, NARROW_CARD_H, mx, my);
			this.extractCard(graphics, false, this.cardsX, this.cardsY + NARROW_CARD_H + CARD_GAP - scrollInt, viewW, NARROW_CARD_H, mx, my);
			graphics.disableScissor();
			this.drawScrollbar(graphics, this.cardsX + this.cardsW - 6, this.cardsY, this.cardsH, this.stackScroll, this.maxStackScroll(), this.draggingStackScroll, mx, my);
		} else {
			int leftW = (this.cardsW - CARD_GAP) / 2;
			int rightW = this.cardsW - CARD_GAP - leftW;
			this.extractCard(graphics, true, this.cardsX, this.cardsY, leftW, this.cardsH, mx, my);
			this.extractCard(graphics, false, this.cardsX + leftW + CARD_GAP, this.cardsY, rightW, this.cardsH, mx, my);
		}

		// Footer bar backdrop + legend + live modification count
		int footerBarY = this.height - 30;
		graphics.fill(0, footerBarY, this.width, this.height, DreamUiStyle.HEADER_BG);
		graphics.fill(0, footerBarY, this.width, footerBarY + 1, DreamUiStyle.DIVIDER_GREEN);

		int legendY = this.height - 20;
		String dreamLegend = "Dream 推荐";
		String customLegend = "自定义";
		int legendW = 19 + this.font.width(dreamLegend) + this.font.width(customLegend);
		int lx = DreamUiStyle.footerLegendRightX(this.width) - legendW;
		graphics.fill(lx, legendY - 1, lx + 2, legendY + 9, DreamUiStyle.STATUS_DREAM);
		graphics.text(this.font, dreamLegend, lx + 5, legendY, DreamUiStyle.TEXT_GREEN, true);
		int lx2 = lx + 14 + this.font.width(dreamLegend);
		graphics.fill(lx2, legendY - 1, lx2 + 2, legendY + 9, DreamUiStyle.STATUS_CUSTOM);
		graphics.text(this.font, customLegend, lx2 + 5, legendY, DreamUiStyle.TEXT_GOLD, true);

		int countMinX = this.footerDreamBtn.getRight() + 8;
		int countMaxX = this.footerResetBtn.getX() - 8;
		int availCountW = countMaxX - countMinX;
		if (availCountW >= 36) {
			int modCount = this.lockedLayout ? 0 : r.countModifiedParts();
			String fullCount = "已修改: " + modCount + " 项";
			String compactCount = "已改: " + modCount;
			String countText = this.font.width(fullCount) <= availCountW ? fullCount
				: (this.font.width(compactCount) <= availCountW ? compactCount : null);
			if (countText != null) {
				int countColor = modCount > 0 ? (r.isDreamMatch() ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GOLD) : DreamUiStyle.TEXT_GRAY;
				graphics.text(this.font, countText, countMinX, legendY, countColor, true);
			}
		}

		// Render standard widgets (top bar, tabs, probability row, footer)
		super.extractRenderState(graphics);

		// Tooltip for hovered selected-item capsule
		if (this.pickerOverlay == null) {
			CapsuleHitbox hoveredPill = findHoveredPill(mx, my);
			if (hoveredPill != null) {
				graphics.setComponentTooltipForNextFrame(
					this.font,
					List.of(
						hoveredPill.stack.isEmpty() ? Component.literal(hoveredPill.itemId.getPath()) : hoveredPill.stack.getHoverName(),
						Component.literal(hoveredPill.itemId.toString()).withStyle(ChatFormatting.DARK_GRAY)
					),
					mx,
					my
				);
			}
		}
	}

	private void extractCard(
		GuiGraphicsExtractor graphics,
		boolean isFurnace,
		int x,
		int y,
		int w,
		int h,
		int mx,
		int my
	) {
		ItemReappearConfig r = currentConfig();
		boolean dreamMatch = isFurnace && r.isFurnaceDreamMatch();
		boolean modified = isFurnace ? r.isFurnaceModified() : r.isContainerModified();
		boolean allItems = isFurnace ? r.furnaceAllItems() : r.containerAllItems();
		Set<Identifier> items = isFurnace ? r.furnaceItems() : r.containerItems();

		int borderCol = dreamMatch
			? DreamUiStyle.STATUS_DREAM
			: (modified ? DreamUiStyle.STATUS_CUSTOM : 0xFF3A4E3A);
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, DreamUiStyle.PANEL_BG_DARK);
		graphics.outline(x, y, w, h, borderCol);

		// Header (28px): 2px bar + icon(s) + title + subtitle + [开启/关闭] + [重置]
		int barX = x + 5;
		if (dreamMatch) {
			graphics.fill(barX, y + 4, barX + 2, y + 26, DreamUiStyle.STATUS_DREAM);
		} else if (modified) {
			graphics.fill(barX, y + 4, barX + 2, y + 26, DreamUiStyle.STATUS_CUSTOM);
		}

		DreamStoneButton toggleBtn = isFurnace ? this.furnaceToggleBtn : this.containerToggleBtn;
		DreamStoneButton resetBtn = isFurnace ? this.furnaceResetBtn : this.containerResetBtn;
		DreamStoneButton specBtn = isFurnace ? this.furnaceSpecBtn : this.containerSpecBtn;
		DreamStoneButton allBtn = isFurnace ? this.furnaceAllBtn : this.containerAllBtn;
		DreamStoneButton pickBtn = isFurnace ? this.furnacePickBtn : this.containerPickBtn;
		DreamStoneButton clearBtn = isFurnace ? this.furnaceClearBtn : this.containerClearBtn;

		resetBtn.setPosition(x + w - 5 - resetBtn.getWidth(), y + 5);
		toggleBtn.setPosition(resetBtn.getX() - 3 - toggleBtn.getWidth(), y + 5);
		toggleBtn.extractRenderState(graphics);
		resetBtn.extractRenderState(graphics);

		int iconX = barX + 6;
		graphics.item(isFurnace ? FURNACE_STACK : DreamUiStyle.CHEST_STACK, iconX, y + 6);
		int textX = iconX + 19;
		int maxTitleW = Math.max(24, toggleBtn.getX() - 4 - textX);
		String title = isFurnace ? "熔炉取出物品重现" : "容器取出物品重现";
		String sub = isFurnace ? "熔炉 / 高炉 / 烟熏炉" : "箱子 / 木桶 / 潜影盒 / 末影箱等";

		graphics.text(
			this.font,
			Component.literal(DreamUiStyle.trimToWidth(this.font, title, maxTitleW))
				.withStyle(dreamMatch ? ChatFormatting.GREEN : ChatFormatting.WHITE, ChatFormatting.BOLD),
			textX,
			y + 5,
			dreamMatch ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE,
			true
		);
		graphics.text(this.font, DreamUiStyle.trimToWidth(this.font, sub, maxTitleW), textX, y + 16, DreamUiStyle.TEXT_GRAY, true);

		// Divider under card header
		graphics.fill(x + 4, y + 28, x + w - 4, y + 29, 0x33FFFFFF);

		// Segmented scope row: [指定物品] | [全部物品]
		int innerX = x + 6;
		int innerW = w - 12;
		int segY = y + 32;
		int halfW = (innerW - 4) / 2;
		specBtn.setWidth(halfW);
		specBtn.setPosition(innerX, segY);
		allBtn.setWidth(innerW - halfW - 4);
		allBtn.setPosition(innerX + halfW + 4, segY);
		specBtn.extractRenderState(graphics);
		allBtn.extractRenderState(graphics);

		// Bottom action buttons: [+ 选择物品...] [清空] (plus decorative mini icons if room)
		int actY = y + h - 22;
		pickBtn.setPosition(innerX, actY);
		clearBtn.setPosition(pickBtn.getRight() + 4, actY);
		pickBtn.extractRenderState(graphics);
		clearBtn.extractRenderState(graphics);

		// Compact secondary block icons on bottom-right if room (pure visual, zero text)
		int extraIconsRight = x + w - 6;
		if (isFurnace && extraIconsRight - clearBtn.getRight() >= 38) {
			graphics.item(SMOKER_STACK, extraIconsRight - 16, actY + 1);
			graphics.item(BLAST_FURNACE_STACK, extraIconsRight - 34, actY + 1);
		} else if (!isFurnace && extraIconsRight - clearBtn.getRight() >= 56) {
			graphics.item(ENDER_CHEST_STACK, extraIconsRight - 16, actY + 1);
			graphics.item(SHULKER_STACK, extraIconsRight - 34, actY + 1);
			graphics.item(BARREL_STACK, extraIconsRight - 52, actY + 1);
		}

		// Selected item capsules box
		int capsX = innerX;
		int capsY = segY + 20;
		int capsW = innerW;
		int capsH = Math.max(26, actY - 4 - capsY);
		if (isFurnace) {
			this.fCapsX = capsX;
			this.fCapsY = capsY;
			this.fCapsW = capsW;
			this.fCapsH = capsH;
		} else {
			this.cCapsX = capsX;
			this.cCapsY = capsY;
			this.cCapsW = capsW;
			this.cCapsH = capsH;
		}

		graphics.fill(capsX, capsY, capsX + capsW, capsY + capsH, 0x99080B08);
		graphics.outline(capsX, capsY, capsW, capsH, 0xFF2D3B2D);
		graphics.text(this.font, "已选物品 (" + items.size() + ")", capsX + 4, capsY + 3, DreamUiStyle.TEXT_GRAY, true);

		// Filter displayed capsules by top search query if non-blank
		String q = this.searchQuery.trim().toLowerCase(Locale.ROOT);
		List<Identifier> visibleIds = new ArrayList<>();
		for (Identifier id : items) {
			if (q.isEmpty()) {
				visibleIds.add(id);
			} else {
				ItemStack st = DreamUiStyle.getCachedItemStack(id);
				String name = st.isEmpty() ? "" : st.getHoverName().getString().toLowerCase(Locale.ROOT);
				if (name.contains(q) || id.toString().toLowerCase(Locale.ROOT).contains(q)) {
					visibleIds.add(id);
				}
			}
		}

		int listX = capsX + 4;
		int listY = capsY + 13;
		int listW = capsW - 14;
		int listH = Math.max(12, capsH - 16);
		double capScroll = isFurnace ? this.furnaceCapsScroll : this.containerCapsScroll;
		List<CapsuleHitbox> hitboxes = isFurnace ? this.furnacePills : this.containerPills;

		graphics.enableScissor(listX, listY, listX + listW, listY + listH);
		int contentH;
		if (visibleIds.isEmpty()) {
			contentH = PILL_H;
			String emptyTxt = items.isEmpty() ? "未选择物品" : "无匹配物品";
			graphics.text(this.font, emptyTxt, listX + 2, listY + 4, DreamUiStyle.TEXT_GRAY, true);
		} else {
			boolean locked = DreamUiStyle.isReadOnlyLocked();
			boolean isDreamIronOnly = isFurnace && items.size() == 1 && items.contains(ItemReappearConfig.IRON_INGOT);
			int pillBorder = isDreamIronOnly ? DreamUiStyle.STATUS_DREAM : DreamUiStyle.STATUS_CUSTOM;
			int pillBg = isDreamIronOnly ? 0xCC132C13 : 0xCC2C200C;

			int curX = listX;
			int rowTopRel = 0;
			int scrollInt = (int) Math.round(capScroll);
			for (Identifier id : visibleIds) {
				ItemStack stack = DreamUiStyle.getCachedItemStack(id);
				String name = stack.isEmpty() ? id.getPath() : stack.getHoverName().getString();
				int maxNameW = Math.max(20, listW - 34);
				String trimmed = DreamUiStyle.trimToWidth(this.font, name, maxNameW);
				int rmW = 10;
				int pillW = 20 + this.font.width(trimmed) + rmW + 4;

				if (curX > listX && curX + pillW > listX + listW) {
					curX = listX;
					rowTopRel += PILL_H + PILL_GAP_Y;
				}
				int px = curX;
				int py = listY + rowTopRel - scrollInt;
				int rmX = px + pillW - rmW - 2;
				hitboxes.add(new CapsuleHitbox(id, stack, px, py, pillW, PILL_H, rmX, rmW));

				if (py + PILL_H >= listY && py <= listY + listH) {
					graphics.fill(px, py, px + pillW, py + PILL_H, pillBg);
					graphics.outline(px, py, pillW, PILL_H, pillBorder);
					if (!stack.isEmpty()) {
						graphics.item(stack, px + 1, py + 1);
					}
					graphics.text(this.font, trimmed, px + 19, py + 5, DreamUiStyle.TEXT_WHITE, true);
					boolean rmHover = !locked && graphics.containsPointInScissor(mx, my)
						&& mx >= rmX && mx < rmX + rmW && my >= py && my < py + PILL_H;
					graphics.text(this.font, "×", rmX + 2, py + 5, rmHover ? DreamUiStyle.TEXT_RED : DreamUiStyle.TEXT_GRAY, true);
					if (rmHover) {
						graphics.requestCursor(CursorTypes.POINTING_HAND);
					}
				}
				curX += pillW + PILL_GAP_X;
			}
			contentH = rowTopRel + PILL_H + 2;
		}
		graphics.disableScissor();

		if (isFurnace) {
			this.furnaceCapsContentH = contentH;
		} else {
			this.containerCapsContentH = contentH;
		}
		int maxCapScroll = isFurnace ? this.maxFurnaceCapsScroll() : this.maxContainerCapsScroll();
		boolean draggingCap = isFurnace ? this.draggingFurnaceCapsScroll : this.draggingContainerCapsScroll;
		this.drawScrollbar(graphics, capsX + capsW - 8, listY, listH, capScroll, maxCapScroll, draggingCap, mx, my);

		// Gently dim the specified-items box when "全部物品" is active (no banner, zero clutter)
		if (allItems) {
			graphics.fill(capsX + 1, capsY + 1, capsX + capsW - 1, capsY + capsH - 1, 0x77080C08);
		}
	}

	private int cardsContentRight() {
		return this.cardsX + ((this.narrowStacked && this.maxStackScroll() > 0) ? (this.cardsW - 8) : this.cardsW);
	}

	private boolean isInsideCardsContent(double mx, double my) {
		return mx >= this.cardsX && mx < this.cardsContentRight()
			&& my >= this.cardsY && my < this.cardsY + this.cardsH;
	}

	private @Nullable CapsuleHitbox findHoveredPill(int mx, int my) {
		if (!this.isInsideCardsContent(mx, my)) {
			return null;
		}
		if (mx >= this.fCapsX + 4 && mx < this.fCapsX + this.fCapsW - 10
			&& my >= this.fCapsY + 13 && my < this.fCapsY + this.fCapsH - 3) {
			for (CapsuleHitbox hit : this.furnacePills) {
				if (mx >= hit.x && mx < hit.x + hit.w && my >= hit.y && my < hit.y + hit.h) {
					return hit;
				}
			}
		}
		if (mx >= this.cCapsX + 4 && mx < this.cCapsX + this.cCapsW - 10
			&& my >= this.cCapsY + 13 && my < this.cCapsY + this.cCapsH - 3) {
			for (CapsuleHitbox hit : this.containerPills) {
				if (mx >= hit.x && mx < hit.x + hit.w && my >= hit.y && my < hit.y + hit.h) {
					return hit;
				}
			}
		}
		return null;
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

	// =========================================================================
	// Input Delegation (Overlay -> Card Scroll/Buttons/Capsules -> Standard Widgets)
	// =========================================================================
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseClicked(event, doubleClick);
		}

		double mx = event.x();
		double my = event.y();

		// Standard top/tab/probability/footer widgets first
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}

		// Clicking blank panel or card area blurs any focused input (e.g. probEditBox / searchBox),
		// committing inline probability edits BEFORE card actions run.
		if (this.getFocused() != null) {
			this.setFocused(null);
		}

		// Narrow outer stack scrollbar
		if (this.narrowStacked && this.maxStackScroll() > 0) {
			int barX = this.cardsX + this.cardsW - 6;
			if (mx >= barX && mx < barX + 6 && my >= this.cardsY && my < this.cardsY + this.cardsH) {
				this.draggingStackScroll = true;
				return true;
			}
		}

		// Ignore card clicks outside visible card content viewport
		if (!this.isInsideCardsContent(mx, my)) {
			return false;
		}

		// Card buttons
		for (DreamStoneButton btn : this.allCardButtons()) {
			if (btn.mouseClicked(event, doubleClick)) {
				return true;
			}
		}

		// Capsule box scrollbars
		if (this.maxFurnaceCapsScroll() > 0
			&& mx >= this.fCapsX + this.fCapsW - 8 && mx < this.fCapsX + this.fCapsW - 2
			&& my >= this.fCapsY + 13 && my < this.fCapsY + this.fCapsH - 3) {
			this.draggingFurnaceCapsScroll = true;
			return true;
		}
		if (this.maxContainerCapsScroll() > 0
			&& mx >= this.cCapsX + this.cCapsW - 8 && mx < this.cCapsX + this.cCapsW - 2
			&& my >= this.cCapsY + 13 && my < this.cCapsY + this.cCapsH - 3) {
			this.draggingContainerCapsScroll = true;
			return true;
		}

		// Selected item capsule removal [×]
		if (!DreamUiStyle.isReadOnlyLocked() && event.isLeftMouse()) {
			if (my >= this.fCapsY + 13 && my < this.fCapsY + this.fCapsH - 3) {
				for (CapsuleHitbox hit : this.furnacePills) {
					if (mx >= hit.rmX && mx < hit.rmX + hit.rmW && my >= hit.y && my < hit.y + hit.h) {
						DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
						this.removeFurnaceItem(hit.itemId);
						return true;
					}
				}
			}
			if (my >= this.cCapsY + 13 && my < this.cCapsY + this.cCapsH - 3) {
				for (CapsuleHitbox hit : this.containerPills) {
					if (mx >= hit.rmX && mx < hit.rmX + hit.rmW && my >= hit.y && my < hit.y + hit.h) {
						DreamStoneButton.playButtonClickSound(this.minecraft.getSoundManager());
						this.removeContainerItem(hit.itemId);
						return true;
					}
				}
			}
		}

		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseReleased(event);
		}
		this.draggingStackScroll = false;
		this.draggingFurnaceCapsScroll = false;
		this.draggingContainerCapsScroll = false;
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseDragged(event, dx, dy);
		}
		if (this.draggingStackScroll) {
			int max = this.maxStackScroll();
			if (max > 0) {
				int thumbH = Math.clamp((int) ((float) (this.cardsH * this.cardsH) / (this.cardsH + max)), 14, Math.max(14, this.cardsH - 2));
				double scale = (double) max / Math.max(1, this.cardsH - thumbH);
				this.stackScroll = Math.clamp(this.stackScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		if (this.draggingFurnaceCapsScroll) {
			int max = this.maxFurnaceCapsScroll();
			if (max > 0) {
				int areaH = Math.max(12, this.fCapsH - 16);
				int thumbH = Math.clamp((int) ((float) (areaH * areaH) / (areaH + max)), 14, Math.max(14, areaH - 2));
				double scale = (double) max / Math.max(1, areaH - thumbH);
				this.furnaceCapsScroll = Math.clamp(this.furnaceCapsScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		if (this.draggingContainerCapsScroll) {
			int max = this.maxContainerCapsScroll();
			if (max > 0) {
				int areaH = Math.max(12, this.cCapsH - 16);
				int thumbH = Math.clamp((int) ((float) (areaH * areaH) / (areaH + max)), 14, Math.max(14, areaH - 2));
				double scale = (double) max / Math.max(1, areaH - thumbH);
				this.containerCapsScroll = Math.clamp(this.containerCapsScroll + dy * scale, 0.0, max);
			}
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseScrolled(mx, my, scrollX, scrollY);
		}
		if (this.isInsideCardsContent(mx, my)) {
			if (mx >= this.fCapsX && mx < this.fCapsX + this.fCapsW && my >= this.fCapsY && my < this.fCapsY + this.fCapsH && this.maxFurnaceCapsScroll() > 0) {
				this.furnaceCapsScroll = Math.clamp(this.furnaceCapsScroll - scrollY * PILL_H, 0.0, this.maxFurnaceCapsScroll());
				return true;
			}
			if (mx >= this.cCapsX && mx < this.cCapsX + this.cCapsW && my >= this.cCapsY && my < this.cCapsY + this.cCapsH && this.maxContainerCapsScroll() > 0) {
				this.containerCapsScroll = Math.clamp(this.containerCapsScroll - scrollY * PILL_H, 0.0, this.maxContainerCapsScroll());
				return true;
			}
		}
		if (this.narrowStacked && mx >= this.cardsX && mx < this.cardsX + this.cardsW && my >= this.cardsY && my < this.cardsY + this.cardsH) {
			this.stackScroll = Math.clamp(this.stackScroll - scrollY * 22.0, 0.0, this.maxStackScroll());
			return true;
		}
		return super.mouseScrolled(mx, my, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.keyPressed(event);
		}
		if (event.isEscape()) {
			if (this.probEditing) {
				this.cancelProbEdit();
				return true;
			}
			this.returnToMisc();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.charTyped(event);
		}
		return super.charTyped(event);
	}

	@Override
	public boolean preeditUpdated(@Nullable PreeditEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.preeditUpdated(event);
		}
		return super.preeditUpdated(event);
	}
}
