package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.widget.DreamCycleRow;
import com.l1tton.dreamsmod.client.gui.widget.DreamEditBox;
import com.l1tton.dreamsmod.client.gui.widget.DreamGroupHeaderRow;
import com.l1tton.dreamsmod.client.gui.widget.DreamInfDistanceRow;
import com.l1tton.dreamsmod.client.gui.widget.DreamItemReappearEntryRow;
import com.l1tton.dreamsmod.client.gui.widget.DreamOptionRowBase;
import com.l1tton.dreamsmod.client.gui.widget.DreamScrollList;
import com.l1tton.dreamsmod.client.gui.widget.DreamSliderEditRow;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.client.gui.widget.DreamToggleRow;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ModuleSpec;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.config.OptionSpec;
import com.l1tton.dreamsmod.config.Pillar;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Layer 2: Green-bordered virtual scrolling option screen for any non-loot module.
 * Features: [< 主面板] back button, real-time module search EditBox, horizontal same-pillar tab strip,
 * gold read-only lock banner, sub-group [Dream]/[重置], 2px status bar, inline [✎] precision editing,
 * dependency dimming, and module-level [Dream 的设置]/[恢复默认]/[完成].
 */
public class DreamsCategoryScreen extends DreamsBaseScreen {
	private final ModuleSpec module;
	private String searchQuery = "";

	private int panelLeft;
	private int panelWidth;
	private int listTop;
	private int listHeight;
	private boolean lockedLayout;

	private DreamEditBox searchBox;
	private DreamScrollList<DreamOptionRowBase> optionList;
	private final Map<String, DreamStoneButton> tabButtons = new LinkedHashMap<>();
	private DreamStoneButton moduleDreamBtn;
	private DreamStoneButton moduleResetBtn;

	public DreamsCategoryScreen(String moduleId) {
		super(Component.literal(resolveTitle(moduleId)));
		ModuleSpec spec = OptionRegistry.getModule(moduleId);
		this.module = spec != null ? spec : OptionRegistry.modules().getFirst();
	}

	private static String resolveTitle(String moduleId) {
		ModuleSpec spec = OptionRegistry.getModule(moduleId);
		return spec != null ? spec.title() : "DreamsMod";
	}

	@Override
	protected void init() {
		this.tabButtons.clear();
		this.lockedLayout = DreamUiStyle.isReadOnlyLocked();

		this.panelWidth = Math.min(this.width - 16, 620);
		if (this.panelWidth < 340) {
			this.panelWidth = Math.max(260, this.width - 8);
		}
		this.panelLeft = (this.width - this.panelWidth) / 2;

		// Top bar: [< 主面板] + module icon/title + right [search box] + 3px + [18x18 pixel gear]
		this.addRenderableWidget(new DreamStoneButton(
			this.panelLeft, 5, 58, 18, "< 主面板", this::returnToHub
		));

		int gearX = this.panelLeft + this.panelWidth - 18;
		DreamStoneButton gearBtn = this.addRenderableWidget(
			new DreamStoneButton(gearX, 5, 18, 18, Component.empty(), this::openSettings)
				.withIcon(DreamUiStyle::drawGearIcon)
		);
		gearBtn.setTooltip(Tooltip.create(Component.literal("模组设置 (快捷键 / 常规设置)")));

		int titleMinRight = this.panelLeft + 84 + this.font.width(this.module.title()) + 8;
		int maxSearchW = Math.max(64, gearX - 3 - titleMinRight);
		int searchW = Math.min(Math.min(180, maxSearchW), Math.max(64, this.panelWidth / 3));
		this.searchBox = this.addRenderableWidget(new DreamEditBox(
			this.font,
			gearX - 3 - searchW,
			5,
			searchW,
			18,
			Component.literal("搜索参数")
		).withHint("搜索当前模块参数..."));
		this.searchBox.setMaxLength(64);
		this.searchBox.setValue(this.searchQuery);
		this.searchBox.setResponder(text -> {
			if (!text.equals(this.searchQuery)) {
				this.searchQuery = text;
				this.populateOptionEntries(true);
			}
		});

		// Same-pillar horizontal tab strip (switch directly without returning to Hub)
		List<ModuleSpec> siblings = OptionRegistry.modulesByPillar(this.module.pillar());
		int tabY = 29;
		int tabGap = 3;
		int totalGap = tabGap * Math.max(0, siblings.size() - 1);
		int tabW = Math.max(40, (this.panelWidth - totalGap) / Math.max(1, siblings.size()));
		int curX = this.panelLeft;
		for (int i = 0; i < siblings.size(); i++) {
			ModuleSpec sibling = siblings.get(i);
			int w = (i == siblings.size() - 1) ? (this.panelLeft + this.panelWidth - curX) : tabW;
			boolean isCurrent = sibling.id().equals(this.module.id());
			DreamStoneButton tabBtn = new DreamStoneButton(curX, tabY, w, 18, sibling.title(), () -> switchToModule(sibling))
				.withTheme(isCurrent ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL);
			if (w >= 86) {
				tabBtn.withIcon((g, ix, iy) -> DreamUiStyle.drawModuleIcon(g, sibling, ix, iy));
			}
			this.addRenderableWidget(tabBtn);
			this.tabButtons.put(sibling.id(), tabBtn);
			curX += w + tabGap;
		}

		// Middle green-bordered virtual scroll list
		this.listTop = this.lockedLayout ? 72 : 52;
		int footerTop = this.height - 26;
		this.listHeight = Math.max(64, footerTop - 6 - this.listTop);
		this.optionList = this.addRenderableWidget(new DreamScrollList<>(
			this.minecraft, this.panelLeft, this.listTop, this.panelWidth, this.listHeight, 24
		));
		this.populateOptionEntries(false);

		// Bottom bar: module [Dream 的设置/推荐] beside the right-aligned footer legend + right-aligned [恢复默认] / [完成].
		// The Dream button and legend edge use shared window-only anchors so they never move between columns.
		int gap = DreamUiStyle.FOOTER_ACTION_GAP;
		int doneW = DreamUiStyle.FOOTER_DONE_WIDTH;
		int resetW = DreamUiStyle.FOOTER_RESET_WIDTH;
		int dreamW = DreamUiStyle.FOOTER_DREAM_BUTTON_WIDTH;
		int doneX = this.panelLeft + this.panelWidth - doneW;
		int resetX = doneX - gap - resetW;
		int dreamX = DreamUiStyle.footerDreamButtonX(this.width);

		String dreamLabel = this.module.pillar() == Pillar.EVIDENCE ? "Dream 推荐" : "Dream 的设置";
		this.moduleDreamBtn = this.addRenderableWidget(
			new DreamStoneButton(dreamX, footerTop, dreamW, 20, dreamLabel, () -> applyModulePreset(true))
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withIcon((g, ix, iy) -> g.item(DreamUiStyle.EMERALD_STACK, ix, iy))
		);
		this.moduleResetBtn = this.addRenderableWidget(
			new DreamStoneButton(resetX, footerTop, resetW, 20, "恢复默认", () -> applyModulePreset(false))
		);
		this.addRenderableWidget(
			new DreamStoneButton(doneX, footerTop, doneW, 20, "完成", this::returnToHub)
		);

		this.refreshAllStates();
	}

	private void populateOptionEntries(boolean resetScroll) {
		this.flushPendingEdits();
		double prevScroll = resetScroll ? 0.0 : this.optionList.scrollAmount();
		this.optionList.clearListEntries();

		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		List<OptionSpec> matched = OptionRegistry.searchOptionsInModule(this.module.id(), this.searchQuery);
		boolean isMisc = "misc".equals(this.module.id());
		boolean showReappearEntry = isMisc && DreamItemReappearEntryRow.matchesSearch(cfg, this.searchQuery);

		// Group preserving registry display order (Dream group pinned first)
		Map<String, java.util.List<OptionSpec>> byGroup = new LinkedHashMap<>();
		for (OptionSpec spec : matched) {
			byGroup.computeIfAbsent(spec.groupId(), k -> new java.util.ArrayList<>()).add(spec);
		}
		if (showReappearEntry && !byGroup.containsKey("misc_main")) {
			byGroup.put("misc_main", List.of());
		}

		for (Map.Entry<String, java.util.List<OptionSpec>> groupEntry : byGroup.entrySet()) {
			String groupId = groupEntry.getKey();
			List<OptionSpec> items = groupEntry.getValue();
			String groupTitle = !items.isEmpty() ? items.getFirst().groupTitle() : "其他";
			boolean isMiscMain = isMisc && "misc_main".equals(groupId);
			boolean showGroupBtns = items.size() > 1 || isMiscMain;

			this.optionList.addListEntry(new DreamGroupHeaderRow(
				groupTitle,
				showGroupBtns,
				() -> isAnyModifiedInGroup(groupId),
				() -> applyGroupPreset(groupId, true),
				() -> applyGroupPreset(groupId, false)
			), 22);

			if (isMiscMain && showReappearEntry) {
				this.optionList.addListEntry(new DreamItemReappearEntryRow(
					cfg,
					this::openItemReappearScreen,
					() -> {
						if (DreamUiStyle.isReadOnlyLocked()) {
							return;
						}
						this.flushPendingEdits();
						cfg.applyDreamItemReappear();
						DreamUiStyle.commitConfigChange(false);
						this.refreshAllStates();
					},
					() -> {
						if (DreamUiStyle.isReadOnlyLocked()) {
							return;
						}
						this.flushPendingEdits();
						cfg.resetItemReappear();
						DreamUiStyle.commitConfigChange(false);
						this.refreshAllStates();
					}
				), DreamItemReappearEntryRow.ROW_HEIGHT);
			}

			for (OptionSpec spec : items) {
				DreamOptionRowBase row = switch (spec.type()) {
					case BOOL -> new DreamToggleRow(spec, cfg, this::onOptionCommitted);
					case CYCLE -> new DreamCycleRow(spec, cfg, this::onOptionCommitted);
					case SLIDER -> new DreamSliderEditRow(spec, cfg, this::refreshLiveBadges, this::onOptionCommitted);
					case INF_SLIDER -> new DreamInfDistanceRow(spec, cfg, this::refreshLiveBadges, this::onOptionCommitted);
				};
				this.optionList.addListEntry(row, 24);
			}
		}

		this.optionList.setScrollAmount(prevScroll);
		this.refreshAllStates();
	}

	private void openItemReappearScreen() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsItemReappearScreen());
	}

	private boolean isAnyModifiedInGroup(String groupId) {
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		if ("misc".equals(this.module.id()) && "misc_main".equals(groupId) && cfg.getItemReappear().isModified()) {
			return true;
		}
		for (OptionSpec opt : OptionRegistry.optionsForGroup(this.module.id(), groupId)) {
			if (cfg.isModified(opt)) {
				return true;
			}
		}
		return false;
	}

	private void onOptionCommitted(boolean triggerVisualRefresh) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.refreshAllStates();
			return;
		}
		DreamUiStyle.commitConfigChange(triggerVisualRefresh);
		this.refreshAllStates();
	}

	private void applyGroupPreset(String groupId, boolean dream) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String prevShield = cfg.getCycle("coord_shield");
		if (dream) {
			cfg.applyDreamGroup(this.module.id(), groupId);
		} else {
			cfg.resetGroup(this.module.id(), groupId);
		}
		boolean visualChanged = !prevShield.equals(cfg.getCycle("coord_shield"));
		DreamUiStyle.commitConfigChange(visualChanged);
		this.refreshAllStates();
	}

	private void applyModulePreset(boolean dream) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		this.flushPendingEdits();
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String prevShield = cfg.getCycle("coord_shield");
		if (dream) {
			cfg.applyDreamModule(this.module.id());
		} else {
			cfg.resetModule(this.module.id());
		}
		boolean visualChanged = !prevShield.equals(cfg.getCycle("coord_shield"));
		DreamUiStyle.commitConfigChange(visualChanged);
		this.refreshAllStates();
	}

	private void refreshLiveBadges() {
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
		if (this.moduleResetBtn != null) {
			this.moduleResetBtn.active = !locked && cfg.countModifiedModule(this.module.id()) > 0;
		}
	}

	private void refreshAllStates() {
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		for (DreamOptionRowBase row : this.optionList.getListEntries()) {
			row.refreshState(locked);
		}
		if (this.moduleDreamBtn != null) {
			this.moduleDreamBtn.active = !locked;
		}
		this.refreshLiveBadges();
	}

	private void switchToModule(ModuleSpec target) {
		if (target.id().equals(this.module.id())) {
			return;
		}
		this.flushPendingEdits();
		if (target.isLootModule()) {
			this.minecraft.gui.setScreen(new DreamsLootScreen());
		} else {
			this.minecraft.gui.setScreen(new DreamsCategoryScreen(target.id()));
		}
	}

	private void returnToHub() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsHubScreen());
	}

	private void openSettings() {
		this.flushPendingEdits();
		this.minecraft.gui.setScreen(new DreamsSettingsScreen(() -> new DreamsCategoryScreen(this.module.id())));
	}

	@Override
	protected void flushPendingEdits() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.discardPendingEdits();
			return;
		}
		if (this.optionList != null) {
			for (DreamOptionRowBase row : this.optionList.getListEntries()) {
				row.flushPending();
			}
		}
	}

	@Override
	protected void discardPendingEdits() {
		if (this.optionList != null) {
			for (DreamOptionRowBase row : this.optionList.getListEntries()) {
				row.discardPending();
			}
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (event.isEscape()) {
			// Priority 1: cancel active inline [✎] edit without leaving screen
			if (this.optionList != null) {
				for (DreamOptionRowBase row : this.optionList.getListEntries()) {
					if (row.cancelInlineEdit()) {
						return true;
					}
				}
			}
			// Priority 2: return to Hub screen
			this.returnToHub();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Top bar backdrop
		graphics.fill(0, 0, this.width, 26, DreamUiStyle.HEADER_BG);
		graphics.fill(0, 25, this.width, 26, DreamUiStyle.DIVIDER_GREEN);

		// Module icon & title beside [< 主面板]
		int iconX = this.panelLeft + 64;
		DreamUiStyle.drawModuleIcon(graphics, this.module, iconX, 6);
		int maxTitleW = Math.max(24, this.searchBox.getX() - (iconX + 20) - 6);
		String trimmedTitle = DreamUiStyle.trimToWidth(this.font, this.module.title(), maxTitleW);
		graphics.text(
			this.font,
			Component.literal(trimmedTitle).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			iconX + 20,
			10,
			DreamUiStyle.TEXT_WHITE,
			true
		);

		// Read-only gold lock banner for unauthorized hunters
		if (this.lockedLayout) {
			DreamUiStyle.drawReadOnlyLockBanner(graphics, this.font, this.panelLeft, 50, this.panelWidth, 18);
		}

		// Footer bar backdrop
		int footerBarY = this.height - 30;
		graphics.fill(0, footerBarY, this.width, this.height, DreamUiStyle.HEADER_BG);
		graphics.fill(0, footerBarY, this.width, footerBarY + 1, DreamUiStyle.DIVIDER_GREEN);

		// Footer left: 2px status bar legend
		int legendY = this.height - 20;
		String dreamLegend = "Dream 预设/推荐";
		String customLegend = "自定义";
		int legendW = 19 + this.font.width(dreamLegend) + this.font.width(customLegend);
		int lx = DreamUiStyle.footerLegendRightX(this.width) - legendW;
		graphics.fill(lx, legendY - 1, lx + 2, legendY + 9, DreamUiStyle.STATUS_DREAM);
		graphics.text(this.font, dreamLegend, lx + 5, legendY, DreamUiStyle.TEXT_GREEN, true);
		int lx2 = lx + 14 + this.font.width(dreamLegend);
		graphics.fill(lx2, legendY - 1, lx2 + 2, legendY + 9, DreamUiStyle.STATUS_CUSTOM);
		graphics.text(this.font, customLegend, lx2 + 5, legendY, DreamUiStyle.TEXT_GOLD, true);

		super.extractRenderState(graphics);

		// Empty search message drawn above list frame if no options matched
		if (this.optionList != null && this.optionList.getListEntries().isEmpty()) {
			graphics.centeredText(
				this.font,
				"无匹配选项",
				this.panelLeft + this.panelWidth / 2,
				this.listTop + this.listHeight / 2 - 4,
				DreamUiStyle.TEXT_GRAY
			);
		}
	}
}
