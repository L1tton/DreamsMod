package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.LootTableNameHelper;
import com.l1tton.dreamsmod.client.gui.widget.DreamEditBox;
import com.l1tton.dreamsmod.client.gui.widget.DreamScrollList;
import com.l1tton.dreamsmod.client.gui.widget.DreamSliderWidget;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ModuleSpec;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.config.Pillar;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.config.loot.BonusLootEntryDto;
import com.l1tton.dreamsmod.config.loot.DreamLootPresets;
import com.l1tton.dreamsmod.config.loot.LootEntryOverride;
import com.l1tton.dreamsmod.config.loot.LootTableOverride;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import com.l1tton.dreamsmod.config.loot.VanillaLootEntrySummary;
import com.mojang.blaze3d.platform.cursor.CursorTypes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.PreeditEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Layer 2: Full Searchable Loot Table Workbench (MC 26.4).
 * Dynamically renders all 1,473+ server-synced loot tables with category filtering, real-time
 * localized + ID search, per-pool live drop-percentage calculation, [min ~ max] count editing,
 * single-table [Dream]/[重置本表], and creative-inventory {@link ItemEnchantPickerOverlay} bonus injection.
 */
public class DreamsLootScreen extends DreamsBaseScreen {
	private static final List<String> CATEGORIES = List.of("all", "dream", "chests", "entities", "gameplay", "blocks", "other");

	private String activeCategory = "all";
	private String tableSearch = "";
	private String entrySearch = "";
	private @Nullable Identifier selectedTableId = DreamLootPresets.PIGLIN_BARTERING;

	private int panelLeft;
	private int panelWidth;
	private int categoryRightEdge;
	private int workTop;
	private int workHeight;
	private int leftPaneW;
	private int rightPaneX;
	private int rightPaneW;
	private int detailListTop;
	private int detailListHeight;
	private boolean lockedLayout;

	private DreamEditBox tableSearchBox;
	private DreamEditBox entrySearchBox;
	private DreamScrollList<TableListRow> tableList;
	private DreamScrollList<LootDetailRow> detailList;
	private final Map<String, DreamStoneButton> tabButtons = new LinkedHashMap<>();
	private final Map<String, DreamStoneButton> categoryButtons = new LinkedHashMap<>();
	private DreamStoneButton tableDreamBtn;
	private DreamStoneButton tableResetBtn;
	private DreamStoneButton moduleDreamBtn;
	private DreamStoneButton moduleResetBtn;

	private final List<LootTableSummaryDto> filteredTables = new ArrayList<>();
	private final Map<Identifier, String> displayNameCache = new LinkedHashMap<>();
	private @Nullable LootTableSummaryDto selectedTable;
	private @Nullable ItemEnchantPickerOverlay pickerOverlay;

	public DreamsLootScreen() {
		super(Component.literal("战利品表修改"));
	}

	@Override
	protected void init() {
		this.tabButtons.clear();
		this.categoryButtons.clear();
		this.lockedLayout = DreamUiStyle.isReadOnlyLocked();

		this.panelWidth = Math.min(this.width - 14, 650);
		if (this.panelWidth < 380) {
			this.panelWidth = Math.max(300, this.width - 6);
		}
		this.panelLeft = (this.width - this.panelWidth) / 2;

		// Top bar: [< 主面板] + icon/title + right [loot search box] + 3px + [18x18 pixel gear]
		this.addRenderableWidget(new DreamStoneButton(this.panelLeft, 5, 58, 18, "< 主面板", this::returnToHub));

		int gearX = this.panelLeft + this.panelWidth - 18;
		DreamStoneButton gearBtn = this.addRenderableWidget(
			new DreamStoneButton(gearX, 5, 18, 18, Component.empty(), this::openSettings)
				.withIcon(DreamUiStyle::drawGearIcon)
		);
		gearBtn.setTooltip(Tooltip.create(Component.literal("模组设置 (快捷键 / 常规设置)")));

		int titleMinRight = this.panelLeft + 84 + this.font.width("战利品表修改") + 8;
		int maxSearchW = Math.max(72, gearX - 3 - titleMinRight);
		int searchW = Math.min(Math.min(196, maxSearchW), Math.max(72, this.panelWidth / 3));
		this.tableSearchBox = this.addRenderableWidget(new DreamEditBox(
			this.font,
			gearX - 3 - searchW,
			5,
			searchW,
			18,
			Component.literal("搜索战利品表")
		).withHint("搜索战利品表 (猪灵/神殿/chests)..."));
		this.tableSearchBox.setMaxLength(64);
		this.tableSearchBox.setValue(this.tableSearch);
		this.tableSearchBox.setResponder(text -> {
			if (!text.equals(this.tableSearch)) {
				this.tableSearch = text;
				this.rebuildTableList(true);
			}
		});

		// Same-pillar horizontal tab strip (Pillar.PARAMS: 5 tabs)
		List<ModuleSpec> siblings = OptionRegistry.modulesByPillar(Pillar.PARAMS);
		int tabY = 29;
		int tabGap = 3;
		int totalGap = tabGap * Math.max(0, siblings.size() - 1);
		int tabW = Math.max(40, (this.panelWidth - totalGap) / Math.max(1, siblings.size()));
		int curX = this.panelLeft;
		for (int i = 0; i < siblings.size(); i++) {
			ModuleSpec sibling = siblings.get(i);
			int w = (i == siblings.size() - 1) ? (this.panelLeft + this.panelWidth - curX) : tabW;
			boolean isCurrent = sibling.isLootModule();
			DreamStoneButton tabBtn = new DreamStoneButton(curX, tabY, w, 18, sibling.title(), () -> switchToModule(sibling))
				.withTheme(isCurrent ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
			if (w >= 86) {
				tabBtn.withIcon((g, ix, iy) -> DreamUiStyle.drawModuleIcon(g, sibling, ix, iy));
			}
			this.addRenderableWidget(tabBtn);
			this.tabButtons.put(sibling.id(), tabBtn);
			curX += w + tabGap;
		}

		// Category filter bar
		int catY = this.lockedLayout ? 71 : 51;
		int catGap = 3;
		int catX = this.panelLeft;
		for (String cat : CATEGORIES) {
			String label = LootTableNameHelper.categoryLabel(cat);
			int cw = Math.max(36, this.font.width(label) + 12);
			DreamStoneButton catBtn = new DreamStoneButton(catX, catY, cw, 16, label, () -> {
				this.activeCategory = cat;
				this.updateCategoryHighlights();
				this.rebuildTableList(true);
			}).withTheme(cat.equals(this.activeCategory) ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
			this.addRenderableWidget(catBtn);
			this.categoryButtons.put(cat, catBtn);
			catX += cw + catGap;
		}
		this.categoryRightEdge = catX;

		// Split master-detail workbench area
		this.workTop = catY + 20;
		int footerTop = this.height - 26;
		this.workHeight = Math.max(96, footerTop - 6 - this.workTop);

		this.leftPaneW = Math.clamp((int) (this.panelWidth * 0.34), 138, 220);
		int paneGap = 6;
		this.rightPaneX = this.panelLeft + this.leftPaneW + paneGap;
		this.rightPaneW = Math.max(160, this.panelWidth - this.leftPaneW - paneGap);

		// Left virtual scrolling loot table catalog
		this.tableList = this.addRenderableWidget(new DreamScrollList<>(
			this.minecraft, this.panelLeft, this.workTop, this.leftPaneW, this.workHeight, 22
		));

		// Right pane header controls (table [Dream], [重置本表], and vanilla entry search box)
		int hdrBtnY = this.workTop + 5;
		int tResetW = 54;
		int tDreamW = 44;
		this.tableResetBtn = this.addRenderableWidget(new DreamStoneButton(
			this.rightPaneX + this.rightPaneW - 5 - tResetW, hdrBtnY, tResetW, 16, "重置本表", this::resetCurrentTable
		));
		this.tableDreamBtn = this.addRenderableWidget(new DreamStoneButton(
			this.tableResetBtn.getX() - 3 - tDreamW, hdrBtnY, tDreamW, 16, "Dream", this::applyDreamCurrentTable
		).withTheme(DreamStoneButton.Theme.DREAM));

		int entrySearchY = this.workTop + 26;
		this.entrySearchBox = this.addRenderableWidget(new DreamEditBox(
			this.font, this.rightPaneX + 5, entrySearchY, this.rightPaneW - 10, 16, Component.literal("搜原版条目")
		).withHint("搜原版池条目 (物品名 / ID)..."));
		this.entrySearchBox.setMaxLength(64);
		this.entrySearchBox.setValue(this.entrySearch);
		this.entrySearchBox.setResponder(text -> {
			if (!text.equals(this.entrySearch)) {
				this.entrySearch = text;
				this.rebuildDetailList(true);
			}
		});

		this.detailListTop = entrySearchY + 20;
		this.detailListHeight = Math.max(44, this.workTop + this.workHeight - 3 - this.detailListTop);
		this.detailList = this.addRenderableWidget(new DreamScrollList<LootDetailRow>(
			this.minecraft, this.rightPaneX + 2, this.detailListTop, this.rightPaneW - 4, this.detailListHeight, 24
		).withDrawFrame(false));

		// Footer buttons: module [Dream 的设置] beside the right-aligned legend + right-aligned [恢复默认] / [完成].
		// Shared window-only anchors keep the legend edge and button fixed across every column.
		int gap = DreamUiStyle.FOOTER_ACTION_GAP;
		int doneW = DreamUiStyle.FOOTER_DONE_WIDTH;
		int resetW = DreamUiStyle.FOOTER_RESET_WIDTH;
		int dreamW = DreamUiStyle.FOOTER_DREAM_BUTTON_WIDTH;
		int doneX = this.panelLeft + this.panelWidth - doneW;
		int resetX = doneX - gap - resetW;
		int dreamX = DreamUiStyle.footerDreamButtonX(this.width);

		this.moduleDreamBtn = this.addRenderableWidget(
			new DreamStoneButton(dreamX, footerTop, dreamW, 20, "Dream 的设置", () -> {
				if (DreamUiStyle.isReadOnlyLocked()) {
					return;
				}
				this.flushPendingEdits();
				ClientConfigBridge.getConfig().applyDreamLootAll();
				DreamUiStyle.commitConfigChange(false);
				this.rebuildDetailList(false);
				this.refreshHeaderAndFooterStates();
			})
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withIcon((g, ix, iy) -> g.item(DreamUiStyle.EMERALD_STACK, ix, iy))
		);
		this.moduleResetBtn = this.addRenderableWidget(
			new DreamStoneButton(resetX, footerTop, resetW, 20, "恢复默认", () -> {
				if (DreamUiStyle.isReadOnlyLocked()) {
					return;
				}
				this.flushPendingEdits();
				ClientConfigBridge.getConfig().resetLootAll();
				DreamUiStyle.commitConfigChange(false);
				this.rebuildDetailList(false);
				this.refreshHeaderAndFooterStates();
			})
		);
		this.addRenderableWidget(new DreamStoneButton(doneX, footerTop, doneW, 20, "完成", this::returnToHub));

		this.rebuildTableList(false);
		this.refreshHeaderAndFooterStates();

		if (this.pickerOverlay != null) {
			if (this.lockedLayout) {
				this.pickerOverlay.clearFocus();
				this.pickerOverlay = null;
			} else {
				this.pickerOverlay.resize(this.width, this.height);
			}
		}
	}

	@Override
	protected void onLootCatalogChanged() {
		this.displayNameCache.clear();
		this.rebuildTableList(false);
	}

	private String getDisplayName(Identifier tableId) {
		return this.displayNameCache.computeIfAbsent(tableId, LootTableNameHelper::resolveDisplayName);
	}

	private void updateCategoryHighlights() {
		for (Map.Entry<String, DreamStoneButton> entry : this.categoryButtons.entrySet()) {
			entry.getValue().setTheme(
				entry.getKey().equals(this.activeCategory) ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL
			);
		}
	}

	private void rebuildTableList(boolean resetScroll) {
		double prevScroll = resetScroll ? 0.0 : this.tableList.scrollAmount();
		this.filteredTables.clear();
		this.tableList.clearListEntries();

		List<LootTableSummaryDto> catalog = ClientConfigBridge.getLootCatalog();
		String q = this.tableSearch == null ? "" : this.tableSearch.trim().toLowerCase(Locale.ROOT);

		for (LootTableSummaryDto table : catalog) {
			if ("dream".equals(this.activeCategory) && !table.dreamFeatured()) {
				continue;
			}
			if (!"all".equals(this.activeCategory) && !"dream".equals(this.activeCategory) && !this.activeCategory.equals(table.category())) {
				continue;
			}
			String name = this.getDisplayName(table.tableId());
			if (!LootTableNameHelper.matchesQuery(table, name, q)) {
				continue;
			}
			this.filteredTables.add(table);
		}

		// Ensure selectedTable remains valid
		LootTableSummaryDto found = null;
		if (this.selectedTableId != null) {
			for (LootTableSummaryDto t : this.filteredTables) {
				if (t.tableId().equals(this.selectedTableId)) {
					found = t;
					break;
				}
			}
		}
		if (found == null && !this.filteredTables.isEmpty()) {
			found = this.filteredTables.getFirst();
		}
		this.selectedTable = found;
		this.selectedTableId = found != null ? found.tableId() : null;

		for (LootTableSummaryDto table : this.filteredTables) {
			this.tableList.addListEntry(new TableListRow(table, this.getDisplayName(table.tableId())), 22);
		}
		this.tableList.setScrollAmount(prevScroll);
		this.rebuildDetailList(true);
		this.refreshHeaderAndFooterStates();
	}

	private void selectTable(LootTableSummaryDto table) {
		if (this.selectedTable != null && this.selectedTable.tableId().equals(table.tableId())) {
			return;
		}
		this.flushPendingEdits();
		this.selectedTable = table;
		this.selectedTableId = table.tableId();
		this.entrySearch = "";
		if (this.entrySearchBox != null) {
			this.entrySearchBox.setValue("");
		}
		this.rebuildDetailList(true);
		this.refreshHeaderAndFooterStates();
	}

	private void rebuildDetailList(boolean resetScroll) {
		this.flushPendingEdits();
		double prevScroll = resetScroll ? 0.0 : this.detailList.scrollAmount();
		this.detailList.clearListEntries();

		if (this.selectedTable == null) {
			this.refreshHeaderAndFooterStates();
			return;
		}

		LootTableSummaryDto table = this.selectedTable;
		String eq = this.entrySearch == null ? "" : this.entrySearch.trim().toLowerCase(Locale.ROOT);
		boolean multiPool = hasMultiplePools(table);

		List<VanillaLootEntrySummary> matchedEntries = new ArrayList<>();
		for (VanillaLootEntrySummary entry : table.entries()) {
			ItemStack stack = DreamUiStyle.getCachedItemStack(entry.itemId());
			String itemName = stack.isEmpty() ? entry.itemId().getPath() : stack.getHoverName().getString();
			if (eq.isEmpty()
				|| itemName.toLowerCase(Locale.ROOT).contains(eq)
				|| entry.itemId().toString().toLowerCase(Locale.ROOT).contains(eq)
				|| entry.detailTag().toLowerCase(Locale.ROOT).contains(eq)) {
				matchedEntries.add(entry);
			}
		}

		this.detailList.addListEntry(new SectionHeaderRow("原版池条目 (" + matchedEntries.size() + "/" + table.entries().size() + ")"), 18);
		if (matchedEntries.isEmpty()) {
			this.detailList.addListEntry(new EmptyHintRow(table.entries().isEmpty() ? "此战利品表无可调原版物品条目" : "无匹配原版条目"), 20);
		} else {
			for (VanillaLootEntrySummary entry : matchedEntries) {
				this.detailList.addListEntry(new VanillaEntryRow(table, entry, multiPool), 24);
			}
		}

		// Bonus pool header + entries
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		LootTableOverride ov = cfg.getLootOverride(table.tableId());
		int bonusRolls = ov != null ? ov.bonusRolls() : 1;
		List<BonusLootEntryDto> bonuses = ov != null ? ov.bonusEntries() : List.of();

		this.detailList.addListEntry(new BonusSectionHeaderRow(table.tableId(), bonusRolls, !bonuses.isEmpty()), 22);
		if (bonuses.isEmpty()) {
			this.detailList.addListEntry(new EmptyHintRow("暂无附加必出物品 (点击右上「+ 搜索添加物品」注入)"), 20);
		} else {
			int totalBonusWeight = 0;
			for (BonusLootEntryDto b : bonuses) {
				totalBonusWeight += b.weight();
			}
			for (int i = 0; i < bonuses.size(); i++) {
				this.detailList.addListEntry(new BonusEntryRow(table.tableId(), i, bonuses.get(i), totalBonusWeight), 24);
			}
		}

		this.detailList.setScrollAmount(prevScroll);
		this.refreshDetailRowStates();
		this.refreshHeaderAndFooterStates();
	}

	private static boolean hasMultiplePools(LootTableSummaryDto table) {
		int firstPool = -1;
		for (VanillaLootEntrySummary e : table.entries()) {
			if (firstPool < 0) {
				firstPool = e.poolIndex();
			} else if (e.poolIndex() != firstPool) {
				return true;
			}
		}
		return false;
	}

	private int computeLivePoolTotalWeight(LootTableSummaryDto table, int poolIndex, int vanillaPoolTotal) {
		LootTableOverride ov = ClientConfigBridge.getConfig().getLootOverride(table.tableId());
		if (ov == null || ov.entryOverrides().isEmpty()) {
			return vanillaPoolTotal;
		}
		int delta = 0;
		for (VanillaLootEntrySummary e : table.entries()) {
			if (e.poolIndex() == poolIndex && e.isWeightMode()) {
				LootEntryOverride eOv = ov.entryOverrides().get(e.entryKey());
				if (eOv != null) {
					delta += (eOv.weight() - e.vanillaWeight());
				}
			}
		}
		return Math.max(0, vanillaPoolTotal + delta);
	}

	private void updateEntryOverride(LootTableSummaryDto table, VanillaLootEntrySummary entry, int weight, float prob, int minCount, int maxCount, boolean commit) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		LootTableOverride existing = cfg.getLootOverride(table.tableId());
		if (existing == null) {
			existing = LootTableOverride.EMPTY;
		}
		boolean isVanilla = entry.isProbMode()
			? (Math.abs(prob - entry.vanillaProb()) < 0.01F && minCount == entry.vanillaMin() && maxCount == entry.vanillaMax())
			: (weight == entry.vanillaWeight() && minCount == entry.vanillaMin() && maxCount == entry.vanillaMax());

		LootTableOverride next;
		if (isVanilla) {
			next = existing.withoutEntryOverride(entry.entryKey());
		} else {
			LootEntryOverride eOv = entry.isProbMode()
				? LootEntryOverride.ofProb(prob, minCount, maxCount)
				: LootEntryOverride.ofWeight(weight, minCount, maxCount);
			next = existing.withEntryOverride(entry.entryKey(), eOv);
		}
		cfg.setLootOverride(table.tableId(), next);
		if (commit) {
			DreamUiStyle.commitConfigChange(false);
		}
		this.refreshDetailRowStates();
		this.refreshHeaderAndFooterStates();
	}

	private void applyDreamCurrentTable() {
		if (DreamUiStyle.isReadOnlyLocked() || this.selectedTable == null) {
			return;
		}
		this.flushPendingEdits();
		ClientConfigBridge.getConfig().applyDreamLootTable(this.selectedTable.tableId());
		DreamUiStyle.commitConfigChange(false);
		this.rebuildDetailList(false);
	}

	private void resetCurrentTable() {
		if (DreamUiStyle.isReadOnlyLocked() || this.selectedTable == null) {
			return;
		}
		this.flushPendingEdits();
		ClientConfigBridge.getConfig().resetLootTable(this.selectedTable.tableId());
		DreamUiStyle.commitConfigChange(false);
		this.rebuildDetailList(false);
	}

	private void adjustBonusRolls(Identifier tableId, int delta) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		LootTableOverride ov = cfg.getLootOverride(tableId);
		if (ov == null) {
			ov = LootTableOverride.EMPTY;
		}
		int nextRolls = Math.clamp(ov.bonusRolls() + delta, 1, 16);
		if (nextRolls != ov.bonusRolls() && !ov.bonusEntries().isEmpty()) {
			cfg.setLootOverride(tableId, ov.withBonusRolls(nextRolls));
			DreamUiStyle.commitConfigChange(false);
			this.rebuildDetailList(false);
		}
	}

	private void openItemPicker(Identifier tableId) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		this.pickerOverlay = new ItemEnchantPickerOverlay(
			this.minecraft,
			this.width,
			this.height,
			bonusDto -> {
				if (DreamUiStyle.isReadOnlyLocked()) {
					this.pickerOverlay = null;
					return;
				}
				PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
				LootTableOverride existing = cfg.getLootOverride(tableId);
				if (existing == null) {
					existing = LootTableOverride.EMPTY;
				}
				List<BonusLootEntryDto> nextBonuses = new ArrayList<>(existing.bonusEntries());
				nextBonuses.add(bonusDto);
				cfg.setLootOverride(tableId, existing.withBonusEntries(nextBonuses));
				DreamUiStyle.commitConfigChange(false);
				this.pickerOverlay = null;
				this.rebuildDetailList(false);
			},
			() -> this.pickerOverlay = null
		);
	}

	private void removeBonusEntry(Identifier tableId, int bonusIndex) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		LootTableOverride existing = cfg.getLootOverride(tableId);
		if (existing == null || bonusIndex < 0 || bonusIndex >= existing.bonusEntries().size()) {
			return;
		}
		List<BonusLootEntryDto> next = new ArrayList<>(existing.bonusEntries());
		next.remove(bonusIndex);
		cfg.setLootOverride(tableId, existing.withBonusEntries(next));
		DreamUiStyle.commitConfigChange(false);
		this.rebuildDetailList(false);
	}

	private void refreshDetailRowStates() {
		if (this.detailList == null) {
			return;
		}
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		for (LootDetailRow row : this.detailList.getListEntries()) {
			row.refreshState(locked);
		}
	}

	private void refreshHeaderAndFooterStates() {
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean locked = DreamUiStyle.isReadOnlyLocked();

		for (Map.Entry<String, DreamStoneButton> entry : this.tabButtons.entrySet()) {
			ModuleSpec mod = OptionRegistry.getModule(entry.getKey());
			if (mod == null) {
				continue;
			}
			int count = locked ? 0 : cfg.countModifiedModule(mod.id());
			entry.getValue().setMessage(Component.literal(count > 0 ? mod.title() + " (" + count + ")" : mod.title()));
		}

		boolean hasTable = this.selectedTable != null;
		if (this.tableDreamBtn != null) {
			this.tableDreamBtn.active = !locked && hasTable;
		}
		if (this.tableResetBtn != null) {
			this.tableResetBtn.active = !locked && hasTable && cfg.isLootTableModified(this.selectedTable.tableId());
		}
		if (this.moduleDreamBtn != null) {
			this.moduleDreamBtn.active = !locked;
		}
		if (this.moduleResetBtn != null) {
			this.moduleResetBtn.active = !locked && cfg.countModifiedLootTables() > 0;
		}
	}

	private void switchToModule(ModuleSpec target) {
		if (target.isLootModule()) {
			return;
		}
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsCategoryScreen(target.id()));
	}

	private void returnToHub() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsHubScreen());
	}

	private void openSettings() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsSettingsScreen(DreamsLootScreen::new));
	}

	@Override
	protected void flushPendingEdits() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.discardPendingEdits();
			return;
		}
		if (this.detailList != null) {
			for (LootDetailRow row : this.detailList.getListEntries()) {
				row.flushPending();
			}
		}
	}

	@Override
	protected void discardPendingEdits() {
		if (this.pickerOverlay != null) {
			this.pickerOverlay.clearFocus();
			this.pickerOverlay = null;
		}
		if (this.detailList != null) {
			for (LootDetailRow row : this.detailList.getListEntries()) {
				row.discardPending();
			}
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

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseClicked(event, doubleClick);
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseReleased(event);
		}
		return super.mouseReleased(event);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseDragged(event, dx, dy);
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.mouseScrolled(x, y, scrollX, scrollY);
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.pickerOverlay != null) {
			return this.pickerOverlay.keyPressed(event);
		}
		if (event.isEscape()) {
			if (this.detailList != null) {
				for (LootDetailRow row : this.detailList.getListEntries()) {
					if (row.cancelInlineEdit()) {
						return true;
					}
				}
			}
			this.returnToHub();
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

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		if (this.pickerOverlay != null) {
			graphics.extractWithoutMouse(() -> this.extractWorkbenchBody(graphics));
			graphics.nextStratum();
			this.pickerOverlay.extractRenderState(graphics);
		} else {
			this.extractWorkbenchBody(graphics);
		}
	}

	private void extractWorkbenchBody(GuiGraphicsExtractor graphics) {
		// Top bar backdrop
		graphics.fill(0, 0, this.width, 26, DreamUiStyle.HEADER_BG);
		graphics.fill(0, 25, this.width, 26, DreamUiStyle.DIVIDER_GREEN);

		// Module icon & title beside [< 主面板]
		ModuleSpec lootMod = OptionRegistry.getModule("loot");
		int iconX = this.panelLeft + 64;
		if (lootMod != null) {
			DreamUiStyle.drawModuleIcon(graphics, lootMod, iconX, 6);
		}
		int maxLootTitleW = Math.max(24, this.tableSearchBox.getX() - (iconX + 20) - 6);
		String trimmedLootTitle = DreamUiStyle.trimToWidth(this.font, "战利品表修改", maxLootTitleW);
		graphics.text(
			this.font,
			Component.literal(trimmedLootTitle).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			iconX + 20,
			10,
			DreamUiStyle.TEXT_WHITE,
			true
		);

		// Optional gold read-only lock banner
		if (this.lockedLayout) {
			DreamUiStyle.drawReadOnlyLockBanner(graphics, this.font, this.panelLeft, 50, this.panelWidth, 18);
		}

		// Filtered table count beside category strip (only if room on right)
		int totalCatalog = ClientConfigBridge.getLootCatalog().size();
		String countTag = totalCatalog == 0
			? (this.lockedLayout ? "未授权 (已屏蔽)" : "等待同步...")
			: (this.filteredTables.size() + "/" + totalCatalog + " 张表");
		int catY = this.lockedLayout ? 71 : 51;
		int countTagX = this.panelLeft + this.panelWidth - this.font.width(countTag);
		if (countTagX >= this.categoryRightEdge + 4) {
			graphics.text(this.font, countTag, countTagX, catY + 4,
				this.lockedLayout && totalCatalog == 0 ? DreamUiStyle.TEXT_GOLD : DreamUiStyle.TEXT_GRAY, true);
		}

		// Right detail pane outer green-bordered container
		DreamUiStyle.drawGreenBorderBox(graphics, this.rightPaneX, this.workTop, this.rightPaneW, this.workHeight);
		graphics.fill(this.rightPaneX + 2, this.workTop + 23, this.rightPaneX + this.rightPaneW - 2, this.workTop + 24, DreamUiStyle.DIVIDER_GREEN);

		// Selected table header inside right pane
		if (this.selectedTable != null) {
			Identifier iconId = LootTableNameHelper.resolveTableIcon(this.selectedTable);
			DreamUiStyle.drawItemIcon(graphics, iconId, this.rightPaneX + 6, this.workTop + 5);
			String title = this.getDisplayName(this.selectedTable.tableId());
			int maxTitleW = Math.max(24, this.tableDreamBtn.getX() - (this.rightPaneX + 26) - 6);
			String fullLine = title + "  " + this.selectedTable.tableId().getPath();
			if (this.font.width(fullLine) <= maxTitleW) {
				graphics.text(this.font, Component.literal(title).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
					this.rightPaneX + 26, this.workTop + 9, DreamUiStyle.TEXT_WHITE, true);
				graphics.text(this.font, this.selectedTable.tableId().getPath(),
					this.rightPaneX + 30 + this.font.width(title), this.workTop + 9, DreamUiStyle.TEXT_GRAY, true);
			} else {
				graphics.text(this.font, DreamUiStyle.trimToWidth(this.font, title, maxTitleW),
					this.rightPaneX + 26, this.workTop + 9, DreamUiStyle.TEXT_WHITE, true);
			}
		} else {
			String emptyHdr = totalCatalog == 0
				? (this.lockedLayout ? "未获 /dreamsmod target 授权，已屏蔽服务端战利品表目录" : "等待服务端同步战利品表目录...")
				: "无匹配战利品表";
			graphics.text(this.font, emptyHdr, this.rightPaneX + 8, this.workTop + 9,
				this.lockedLayout && totalCatalog == 0 ? DreamUiStyle.TEXT_GOLD : DreamUiStyle.TEXT_GRAY, true);
		}

		// Footer bar backdrop
		int footerBarY = this.height - 30;
		graphics.fill(0, footerBarY, this.width, this.height, DreamUiStyle.HEADER_BG);
		graphics.fill(0, footerBarY, this.width, footerBarY + 1, DreamUiStyle.DIVIDER_GREEN);

		// Footer left: legend + modified table count
		int legendY = this.height - 20;
		int modCount = ClientConfigBridge.getConfig().countModifiedLootTables();
		String modCountLabel;
		int modCountColor;
		if (DreamUiStyle.isReadOnlyLocked()) {
			modCountLabel = "未授权(0生效)";
			modCountColor = DreamUiStyle.TEXT_GOLD;
		} else if (!ClientConfigBridge.isModEnabled()) {
			modCountLabel = "停用(" + modCount + "表)";
			modCountColor = DreamUiStyle.TEXT_GOLD;
		} else {
			modCountLabel = "已改 " + modCount + " 表";
			modCountColor = modCount > 0 ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GRAY;
		}
		int legendW = 88 + this.font.width(modCountLabel);
		int lx = DreamUiStyle.footerLegendRightX(this.width) - legendW;
		graphics.fill(lx, legendY - 1, lx + 2, legendY + 9, DreamUiStyle.STATUS_DREAM);
		graphics.text(this.font, "Dream", lx + 5, legendY, DreamUiStyle.TEXT_GREEN, true);
		int lx2 = lx + 42;
		graphics.fill(lx2, legendY - 1, lx2 + 2, legendY + 9, DreamUiStyle.STATUS_CUSTOM);
		graphics.text(this.font, "自定义", lx2 + 5, legendY, DreamUiStyle.TEXT_GOLD, true);
		graphics.text(this.font, modCountLabel, lx2 + 46, legendY, modCountColor, true);

		super.extractRenderState(graphics);

		// Empty table list hint drawn on top of left list frame
		if (this.filteredTables.isEmpty()) {
			String msg = totalCatalog == 0
				? (this.lockedLayout ? "未授权，已屏蔽目录" : "等待同步...")
				: "无匹配战利品表";
			graphics.centeredText(this.font, msg, this.panelLeft + this.leftPaneW / 2, this.workTop + this.workHeight / 2 - 4,
				this.lockedLayout && totalCatalog == 0 ? DreamUiStyle.TEXT_GOLD : DreamUiStyle.TEXT_GRAY);
		}
	}

	// =========================================================================
	// Left Pane Row: LootTableSummaryDto entry
	// =========================================================================
	private final class TableListRow extends ContainerObjectSelectionList.Entry<TableListRow> {
		private final LootTableSummaryDto table;
		private final String displayName;
		private final @Nullable Identifier iconId;

		private TableListRow(LootTableSummaryDto table, String displayName) {
			this.table = table;
			this.displayName = displayName;
			this.iconId = LootTableNameHelper.resolveTableIcon(table);
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX();
			int y = this.getContentY();
			int w = this.getContentWidth();
			int h = this.getContentHeight();

			boolean isSelected = DreamsLootScreen.this.selectedTable != null
				&& DreamsLootScreen.this.selectedTable.tableId().equals(this.table.tableId());
			boolean isModified = ClientConfigBridge.getConfig().isLootTableModified(this.table.tableId());

			if (isSelected) {
				graphics.fill(x, y, x + w, y + h, DreamUiStyle.ROW_SELECTED_BG);
				graphics.fill(x, y, x + 2, y + h, DreamUiStyle.BORDER_GREEN);
			} else if (hovered) {
				graphics.fill(x, y, x + w, y + h, DreamUiStyle.ROW_HOVER_BG);
			}
			graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, 0x20FFFFFF);

			DreamUiStyle.drawItemIcon(graphics, this.iconId, x + 4, y + (h - 16) / 2);

			String marker = isModified ? "●" : (this.table.dreamFeatured() ? "★" : "");
			int markerW = marker.isEmpty() ? 0 : DreamsLootScreen.this.font.width(marker) + 4;
			if (!marker.isEmpty()) {
				graphics.text(
					DreamsLootScreen.this.font,
					marker,
					x + w - markerW,
					y + (h - 8) / 2,
					isModified ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GOLD,
					true
				);
			}

			int textX = x + 23;
			int textMaxW = Math.max(16, w - 25 - markerW);
			String trimmed = DreamUiStyle.trimToWidth(DreamsLootScreen.this.font, this.displayName, textMaxW);
			graphics.text(
				DreamsLootScreen.this.font,
				trimmed,
				textX,
				y + (h - 8) / 2,
				isSelected ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE,
				true
			);

			if (hovered && graphics.containsPointInScissor(graphics.mouseX(), graphics.mouseY())) {
				graphics.requestCursor(CursorTypes.POINTING_HAND);
				graphics.setComponentTooltipForNextFrame(
					DreamsLootScreen.this.font,
					List.of(
						Component.literal(this.displayName).withStyle(this.table.dreamFeatured() ? ChatFormatting.GREEN : ChatFormatting.WHITE),
						Component.literal(this.table.tableId().toString()).withStyle(ChatFormatting.DARK_GRAY)
					),
					graphics.mouseX(),
					graphics.mouseY()
				);
			}
		}

		@Override
		public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
			if (event.isLeftMouse()) {
				DreamStoneButton.playButtonClickSound(DreamsLootScreen.this.minecraft.getSoundManager());
				DreamsLootScreen.this.selectTable(this.table);
				return true;
			}
			return false;
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	// =========================================================================
	// Right Pane Rows (Section headers, Vanilla pool entries, Bonus pool entries)
	// =========================================================================
	private abstract static class LootDetailRow extends ContainerObjectSelectionList.Entry<LootDetailRow> {
		public void refreshState(boolean locked) {
		}

		public void flushPending() {
		}

		public void discardPending() {
		}

		public boolean cancelInlineEdit() {
			return false;
		}
	}

	private final class SectionHeaderRow extends LootDetailRow {
		private final String title;

		private SectionHeaderRow(String title) {
			this.title = title;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX();
			int y = this.getContentY();
			int w = this.getContentWidth();
			int h = this.getContentHeight();
			graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, DreamUiStyle.DIVIDER_GREEN);
			graphics.text(DreamsLootScreen.this.font, Component.literal(this.title).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
				x + 4, y + (h - 8) / 2, DreamUiStyle.TEXT_WHITE, true);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	private final class EmptyHintRow extends LootDetailRow {
		private final String message;

		private EmptyHintRow(String message) {
			this.message = message;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			graphics.centeredText(
				DreamsLootScreen.this.font,
				this.message,
				this.getContentX() + this.getContentWidth() / 2,
				this.getContentY() + (this.getContentHeight() - 8) / 2,
				DreamUiStyle.TEXT_GRAY
			);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of();
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of();
		}
	}

	private final class VanillaEntryRow extends LootDetailRow {
		private static final int SLIDER_W = 92;
		private static final int EDIT_W = 18;
		private static final int NUM_W = 24;
		private static final int RESET_W = 32;
		private static final int ROW_CTRL_H = 18;

		private final LootTableSummaryDto table;
		private final VanillaLootEntrySummary entry;
		private final boolean showPoolTag;
		private final String itemLabel;
		private final int maxSliderWeight;

		private final DreamSliderWidget slider;
		private final DreamStoneButton editBtn;
		private final DreamEditBox exactBox;
		private final DreamStoneButton confirmBtn;
		private final @Nullable DreamEditBox minBox;
		private final @Nullable DreamEditBox maxBox;
		private final DreamStoneButton resetBtn;
		private boolean editingExact;
		private boolean locked;

		private VanillaEntryRow(LootTableSummaryDto table, VanillaLootEntrySummary entry, boolean showPoolTag) {
			this.table = table;
			this.entry = entry;
			this.showPoolTag = showPoolTag;
			ItemStack stack = DreamUiStyle.getCachedItemStack(entry.itemId());
			String baseName = stack.isEmpty() ? entry.itemId().getPath() : stack.getHoverName().getString();
			StringBuilder lbl = new StringBuilder();
			if (showPoolTag) {
				lbl.append("[P").append(entry.poolIndex()).append("] ");
			}
			lbl.append(baseName);
			if (!entry.detailTag().isEmpty()) {
				lbl.append(" (").append(entry.detailTag()).append(')');
			}
			this.itemLabel = lbl.toString();
			this.maxSliderWeight = Math.max(180, entry.vanillaWeight() * 4);

			this.slider = new DreamSliderWidget(
				0, 0, SLIDER_W, ROW_CTRL_H,
				this.currentSliderRatio(),
				ratio -> this.formatSliderLabel(),
				ratio -> this.applySliderPreview(ratio),
				() -> {
					if (!DreamUiStyle.isReadOnlyLocked() && !this.locked) {
						DreamUiStyle.commitConfigChange(false);
					}
				}
			);

			this.editBtn = new DreamStoneButton(0, 0, EDIT_W, ROW_CTRL_H, "✎", this::enterExactEdit).withTakeFocus(false);
			this.exactBox = new DreamEditBox(DreamsLootScreen.this.font, 0, 0, SLIDER_W, ROW_CTRL_H, Component.literal("精确权重/概率"))
				.withOnEnter(this::commitExactEdit)
				.withOnEscape(this::cancelInlineEdit)
				.withOnBlur(this::commitExactEdit);
			this.exactBox.setMaxLength(10);
			this.confirmBtn = new DreamStoneButton(0, 0, EDIT_W, ROW_CTRL_H, "✓", this::commitExactEdit)
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withTakeFocus(false);

			if (entry.countEditable()) {
				this.minBox = new DreamEditBox(DreamsLootScreen.this.font, 0, 0, NUM_W, ROW_CTRL_H, Component.literal("最小数量"))
					.withOnEnter(this::commitCounts)
					.withOnBlur(this::commitCounts);
				this.minBox.setMaxLength(2);
				this.maxBox = new DreamEditBox(DreamsLootScreen.this.font, 0, 0, NUM_W, ROW_CTRL_H, Component.literal("最大数量"))
					.withOnEnter(this::commitCounts)
					.withOnBlur(this::commitCounts);
				this.maxBox.setMaxLength(2);
			} else {
				this.minBox = null;
				this.maxBox = null;
			}

			this.resetBtn = new DreamStoneButton(0, 0, RESET_W, ROW_CTRL_H, "重置", () -> {
				if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
					return;
				}
				this.editingExact = false;
				this.setFocused(null);
				ClientConfigBridge.getConfig().resetLootEntry(table.tableId(), entry.entryKey());
				DreamUiStyle.commitConfigChange(false);
				DreamsLootScreen.this.refreshDetailRowStates();
				DreamsLootScreen.this.refreshHeaderAndFooterStates();
			});
		}

		private @Nullable LootEntryOverride currentOverride() {
			LootTableOverride ov = ClientConfigBridge.getConfig().getLootOverride(this.table.tableId());
			return ov == null ? null : ov.entryOverrides().get(this.entry.entryKey());
		}

		private int currentWeight() {
			LootEntryOverride ov = this.currentOverride();
			return ov != null ? ov.weight() : this.entry.vanillaWeight();
		}

		private float currentProb() {
			LootEntryOverride ov = this.currentOverride();
			return ov != null ? ov.prob() : this.entry.vanillaProb();
		}

		private int currentMin() {
			LootEntryOverride ov = this.currentOverride();
			return ov != null ? ov.minCount() : this.entry.vanillaMin();
		}

		private int currentMax() {
			LootEntryOverride ov = this.currentOverride();
			return ov != null ? ov.maxCount() : this.entry.vanillaMax();
		}

		private double currentSliderRatio() {
			if (this.entry.isProbMode()) {
				return Math.clamp(this.currentProb() / 100.0, 0.0, 1.0);
			}
			return Math.clamp((double) this.currentWeight() / this.maxSliderWeight, 0.0, 1.0);
		}

		private String formatSliderLabel() {
			if (this.entry.isProbMode()) {
				return String.format(Locale.ROOT, "%.1f%%", this.currentProb());
			}
			int w = this.currentWeight();
			int totalW = DreamsLootScreen.this.computeLivePoolTotalWeight(this.table, this.entry.poolIndex(), this.entry.poolVanillaTotalWeight());
			double pct = totalW > 0 ? (w * 100.0 / totalW) : 0.0;
			return String.format(Locale.ROOT, "%d/%d (%.1f%%)", w, totalW, pct);
		}

		private void applySliderPreview(double ratio) {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
				return;
			}
			if (this.entry.isProbMode()) {
				float p = Math.round((float) (ratio * 1000.0)) / 10.0F;
				DreamsLootScreen.this.updateEntryOverride(this.table, this.entry, this.entry.vanillaWeight(), p, this.currentMin(), this.currentMax(), false);
			} else {
				int w = (int) Math.round(ratio * this.maxSliderWeight);
				DreamsLootScreen.this.updateEntryOverride(this.table, this.entry, w, 0.0F, this.currentMin(), this.currentMax(), false);
			}
		}

		private void enterExactEdit() {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
				return;
			}
			this.editingExact = true;
			String valStr = this.entry.isProbMode()
				? String.format(Locale.ROOT, "%.1f", this.currentProb())
				: String.valueOf(this.currentWeight());
			this.exactBox.setValue(valStr);
			this.exactBox.moveCursorToEnd(false);
			this.exactBox.setHighlightPos(0);
			this.setFocused(this.exactBox);
		}

		private void commitExactEdit() {
			if (!this.editingExact) {
				return;
			}
			if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
				this.editingExact = false;
				this.setFocused(null);
				return;
			}
			String raw = this.exactBox.getValue().trim();
			try {
				if (this.entry.isProbMode()) {
					float p = Math.clamp(Float.parseFloat(raw), 0.0F, 100.0F);
					DreamsLootScreen.this.updateEntryOverride(this.table, this.entry, this.entry.vanillaWeight(), p, this.currentMin(), this.currentMax(), true);
				} else {
					int w = Math.clamp(Integer.parseInt(raw), 0, 10000);
					DreamsLootScreen.this.updateEntryOverride(this.table, this.entry, w, 0.0F, this.currentMin(), this.currentMax(), true);
				}
			} catch (NumberFormatException ignored) {
				// Keep existing valid value
			}
			this.editingExact = false;
			this.setFocused(null);
		}

		private void commitCounts() {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked || this.minBox == null || this.maxBox == null) {
				return;
			}
			int minC = this.currentMin();
			int maxC = this.currentMax();
			try {
				minC = Math.clamp(Integer.parseInt(this.minBox.getValue().trim()), 0, 64);
			} catch (NumberFormatException ignored) {
			}
			try {
				maxC = Math.clamp(Integer.parseInt(this.maxBox.getValue().trim()), minC, 64);
			} catch (NumberFormatException ignored) {
				maxC = Math.max(minC, maxC);
			}
			if (minC != this.currentMin() || maxC != this.currentMax()) {
				DreamsLootScreen.this.updateEntryOverride(this.table, this.entry, this.currentWeight(), this.currentProb(), minC, maxC, true);
			} else {
				this.minBox.setValue(String.valueOf(minC));
				this.maxBox.setValue(String.valueOf(maxC));
			}
		}

		@Override
		public boolean cancelInlineEdit() {
			if (!this.editingExact) {
				return false;
			}
			this.editingExact = false;
			this.setFocused(null);
			return true;
		}

		@Override
		public void flushPending() {
			if (DreamUiStyle.isReadOnlyLocked() || this.locked) {
				this.discardPending();
				return;
			}
			if (this.editingExact) {
				this.commitExactEdit();
			} else {
				this.slider.flushPendingCommit();
			}
			if (this.minBox != null && (this.minBox.isFocused() || this.maxBox.isFocused())) {
				this.commitCounts();
			}
		}

		@Override
		public void discardPending() {
			this.editingExact = false;
			this.setFocused(null);
			this.slider.discardPendingCommit();
		}

		@Override
		public void refreshState(boolean locked) {
			this.locked = locked;
			if (locked && this.editingExact) {
				this.editingExact = false;
			}
			LootEntryOverride ov = this.currentOverride();
			boolean isDream = DreamLootPresets.matchesDreamEntry(this.table.tableId(), this.entry.entryKey(), ov);

			this.slider.setRatioSilently(this.currentSliderRatio());
			this.slider.setDreamHighlighted(isDream);
			this.slider.active = !locked;
			this.editBtn.active = !locked;
			this.exactBox.setEditable(!locked);
			this.confirmBtn.active = !locked;

			if (this.minBox != null && this.maxBox != null) {
				if (!this.minBox.isFocused()) {
					this.minBox.setValue(String.valueOf(this.currentMin()));
				}
				if (!this.maxBox.isFocused()) {
					this.maxBox.setValue(String.valueOf(this.currentMax()));
				}
				this.minBox.setEditable(!locked);
				this.maxBox.setEditable(!locked);
				this.minBox.active = !locked;
				this.maxBox.active = !locked;
			}

			this.resetBtn.active = !locked && ov != null;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX();
			int y = this.getContentY();
			int w = this.getContentWidth();
			int h = this.getContentHeight();
			if (hovered) {
				graphics.fill(x, y, x + w, y + h, DreamUiStyle.ROW_HOVER_BG);
			}
			graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, 0x20FFFFFF);

			int right = x + w - 2;
			int ctrlY = y + (h - ROW_CTRL_H) / 2;

			// Lay out right-to-left: [重置] <- ([min]~[max]) <- [✎/✓] <- [slider/exactBox] <- [2px bar]
			int resetX = right - RESET_W;
			this.resetBtn.setPosition(resetX, ctrlY);
			this.resetBtn.extractRenderState(graphics);

			int cursorX = resetX - 3;
			if (this.minBox != null && this.maxBox != null) {
				int maxX = cursorX - NUM_W;
				int tildeW = 8;
				int minX = maxX - tildeW - NUM_W;
				this.maxBox.setPosition(maxX, ctrlY);
				this.minBox.setPosition(minX, ctrlY);
				this.minBox.extractRenderState(graphics);
				graphics.centeredText(DreamsLootScreen.this.font, "~", minX + NUM_W + tildeW / 2, ctrlY + 5, DreamUiStyle.TEXT_GRAY);
				this.maxBox.extractRenderState(graphics);
				cursorX = minX - 3;
			}

			int sliderW = w < 320 ? 68 : SLIDER_W;
			int editBtnX = cursorX - EDIT_W;
			int sliderX = editBtnX - 2 - sliderW;
			if (this.editingExact) {
				this.exactBox.setWidth(sliderW);
				this.exactBox.setPosition(sliderX, ctrlY);
				this.confirmBtn.setPosition(editBtnX, ctrlY);
				this.exactBox.extractRenderState(graphics);
				this.confirmBtn.extractRenderState(graphics);
			} else {
				this.slider.setWidth(sliderW);
				this.slider.setPosition(sliderX, ctrlY);
				this.editBtn.setPosition(editBtnX, ctrlY);
				this.slider.extractRenderState(graphics);
				this.editBtn.extractRenderState(graphics);
			}

			// 2px Status vertical bar
			int barX = sliderX - 5;
			LootEntryOverride ov = this.currentOverride();
			boolean isDream = DreamLootPresets.matchesDreamEntry(this.table.tableId(), this.entry.entryKey(), ov);
			if (isDream) {
				graphics.fill(barX, y + 2, barX + 2, y + h - 3, DreamUiStyle.STATUS_DREAM);
			} else if (ov != null) {
				graphics.fill(barX, y + 2, barX + 2, y + h - 3, DreamUiStyle.STATUS_CUSTOM);
			}

			// Left: 16x16 item icon + localized item name
			DreamUiStyle.drawItemIcon(graphics, this.entry.itemId(), x + 3, y + (h - 16) / 2);
			int labelX = x + 22;
			int maxLabelW = Math.max(16, barX - 4 - labelX);
			String trimmed = DreamUiStyle.trimToWidth(DreamsLootScreen.this.font, this.itemLabel, maxLabelW);
			graphics.text(DreamsLootScreen.this.font, trimmed, labelX, y + (h - 8) / 2, DreamUiStyle.TEXT_WHITE, true);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			List<GuiEventListener> list = new ArrayList<>(5);
			if (this.editingExact) {
				list.add(this.exactBox);
				list.add(this.confirmBtn);
			} else {
				list.add(this.slider);
				list.add(this.editBtn);
			}
			if (this.minBox != null && this.maxBox != null) {
				list.add(this.minBox);
				list.add(this.maxBox);
			}
			list.add(this.resetBtn);
			return list;
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			List<NarratableEntry> list = new ArrayList<>(5);
			if (this.editingExact) {
				list.add(this.exactBox);
				list.add(this.confirmBtn);
			} else {
				list.add(this.slider);
				list.add(this.editBtn);
			}
			if (this.minBox != null && this.maxBox != null) {
				list.add(this.minBox);
				list.add(this.maxBox);
			}
			list.add(this.resetBtn);
			return list;
		}
	}

	private final class BonusSectionHeaderRow extends LootDetailRow {
		private final int rolls;
		private final boolean hasBonuses;
		private final DreamStoneButton minusRollBtn;
		private final DreamStoneButton plusRollBtn;
		private final DreamStoneButton addBtn;

		private BonusSectionHeaderRow(Identifier tableId, int rolls, boolean hasBonuses) {
			this.rolls = rolls;
			this.hasBonuses = hasBonuses;
			this.minusRollBtn = new DreamStoneButton(0, 0, 16, 16, "-", () -> DreamsLootScreen.this.adjustBonusRolls(tableId, -1));
			this.plusRollBtn = new DreamStoneButton(0, 0, 16, 16, "+", () -> DreamsLootScreen.this.adjustBonusRolls(tableId, +1));
			this.addBtn = new DreamStoneButton(0, 0, 96, 16, "+ 搜索添加物品", () -> DreamsLootScreen.this.openItemPicker(tableId))
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withIcon((g, ix, iy) -> g.item(DreamUiStyle.COMPASS_STACK, ix, iy));
		}

		@Override
		public void refreshState(boolean locked) {
			this.minusRollBtn.active = !locked && this.hasBonuses && this.rolls > 1;
			this.plusRollBtn.active = !locked && this.hasBonuses && this.rolls < 16;
			this.addBtn.active = !locked;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX();
			int y = this.getContentY();
			int w = this.getContentWidth();
			int h = this.getContentHeight();

			graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, DreamUiStyle.DIVIDER_GREEN);
			graphics.text(
				DreamsLootScreen.this.font,
				Component.literal("附加必出池 (rolls = " + this.rolls + ")").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD),
				x + 4,
				y + (h - 8) / 2,
				DreamUiStyle.TEXT_GREEN,
				true
			);

			int btnY = y + (h - 16) / 2;
			int addX = x + w - 2 - this.addBtn.getWidth();
			int plusX = addX - 4 - this.plusRollBtn.getWidth();
			int minusX = plusX - 2 - this.minusRollBtn.getWidth();

			this.minusRollBtn.setPosition(minusX, btnY);
			this.plusRollBtn.setPosition(plusX, btnY);
			this.addBtn.setPosition(addX, btnY);
			this.minusRollBtn.extractRenderState(graphics);
			this.plusRollBtn.extractRenderState(graphics);
			this.addBtn.extractRenderState(graphics);
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.minusRollBtn, this.plusRollBtn, this.addBtn);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.minusRollBtn, this.plusRollBtn, this.addBtn);
		}
	}

	private final class BonusEntryRow extends LootDetailRow {
		private final BonusLootEntryDto bonus;
		private final ItemStack previewStack;
		private final String itemCountLabel;
		private final String enchantSummary;
		private final String weightPctLabel;
		private final DreamStoneButton removeBtn;

		private BonusEntryRow(Identifier tableId, int bonusIndex, BonusLootEntryDto bonus, int totalBonusWeight) {
			this.bonus = bonus;
			ItemStack base = DreamUiStyle.getCachedItemStack(bonus.itemId());
			this.previewStack = base.isEmpty() ? ItemStack.EMPTY : base.copy();
			if (!this.previewStack.isEmpty() && !bonus.enchantments().isEmpty()) {
				this.previewStack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, Boolean.TRUE);
			}
			String itemName = this.previewStack.isEmpty() ? bonus.itemId().getPath() : this.previewStack.getHoverName().getString();
			String countStr = bonus.minCount() == bonus.maxCount()
				? (" ×" + bonus.minCount())
				: (" ×" + bonus.minCount() + "~" + bonus.maxCount());
			this.itemCountLabel = itemName + countStr;
			this.enchantSummary = resolveEnchantSummary(bonus.enchantments());
			double pct = totalBonusWeight > 0 ? (bonus.weight() * 100.0 / totalBonusWeight) : 0.0;
			this.weightPctLabel = String.format(Locale.ROOT, "权%d (%.0f%%)", bonus.weight(), pct);

			this.removeBtn = new DreamStoneButton(0, 0, 34, 18, "移除", () -> DreamsLootScreen.this.removeBonusEntry(tableId, bonusIndex));
		}

		private String resolveEnchantSummary(Map<Identifier, Integer> enchants) {
			if (enchants.isEmpty()) {
				return "";
			}
			StringBuilder sb = new StringBuilder("[");
			boolean first = true;
			var level = DreamsLootScreen.this.minecraft.level;
			var lookupOpt = level != null ? level.registryAccess().lookup(Registries.ENCHANTMENT) : java.util.Optional.<net.minecraft.core.HolderLookup.RegistryLookup<net.minecraft.world.item.enchantment.Enchantment>>empty();
			for (Map.Entry<Identifier, Integer> entry : enchants.entrySet()) {
				if (!first) {
					sb.append(", ");
				}
				first = false;
				String name = entry.getKey().getPath();
				if (lookupOpt.isPresent()) {
					var key = net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT, entry.getKey());
					var holder = lookupOpt.get().get(key);
					if (holder.isPresent()) {
						name = holder.get().value().description().getString();
					}
				}
				sb.append(name).append(' ').append(DreamUiStyle.toRoman(entry.getValue()));
			}
			sb.append(']');
			return sb.toString();
		}

		@Override
		public void refreshState(boolean locked) {
			this.removeBtn.active = !locked;
		}

		@Override
		public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
			int x = this.getContentX();
			int y = this.getContentY();
			int w = this.getContentWidth();
			int h = this.getContentHeight();

			if (hovered) {
				graphics.fill(x, y, x + w, y + h, DreamUiStyle.ROW_HOVER_BG);
			}
			graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, 0x20FFFFFF);

			// 18x18 vanilla slot frame + real 16x16 item
			int slotY = y + (h - 18) / 2;
			graphics.blitSprite(GuiPipeline.TEXTURED, DreamUiStyle.VANILLA_SLOT, x + 3, slotY, 18, 18);
			if (!this.previewStack.isEmpty()) {
				graphics.item(this.previewStack, x + 4, slotY + 1);
			}

			int removeX = x + w - 2 - this.removeBtn.getWidth();
			this.removeBtn.setPosition(removeX, y + (h - 18) / 2);
			this.removeBtn.extractRenderState(graphics);

			Font font = DreamsLootScreen.this.font;
			int pctW = font.width(this.weightPctLabel);
			int pctX = removeX - 5 - pctW;
			graphics.text(font, this.weightPctLabel, pctX, y + (h - 8) / 2, DreamUiStyle.TEXT_GRAY, true);

			int textX = x + 25;
			int availW = Math.max(20, pctX - 6 - textX);
			int itemW = font.width(this.itemCountLabel);
			if (this.enchantSummary.isEmpty()) {
				graphics.text(font, DreamUiStyle.trimToWidth(font, this.itemCountLabel, availW),
					textX, y + (h - 8) / 2, DreamUiStyle.TEXT_GREEN, true);
			} else {
				String itemTrim = DreamUiStyle.trimToWidth(font, this.itemCountLabel, Math.min(itemW, availW / 2 + 12));
				graphics.text(font, itemTrim, textX, y + (h - 8) / 2, DreamUiStyle.TEXT_GREEN, true);
				int enchX = textX + font.width(itemTrim) + 4;
				int enchAvail = Math.max(0, pctX - 6 - enchX);
				if (enchAvail > 12) {
					graphics.text(font, DreamUiStyle.trimToWidth(font, this.enchantSummary, enchAvail),
						enchX, y + (h - 8) / 2, DreamUiStyle.TEXT_AQUA, true);
				}
			}
		}

		@Override
		public List<? extends GuiEventListener> children() {
			return List.of(this.removeBtn);
		}

		@Override
		public List<? extends NarratableEntry> narratables() {
			return List.of(this.removeBtn);
		}
	}
}
