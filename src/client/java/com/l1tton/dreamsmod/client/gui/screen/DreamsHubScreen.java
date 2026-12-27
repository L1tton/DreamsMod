package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ModuleSpec;
import com.l1tton.dreamsmod.config.OptionRegistry;
import com.l1tton.dreamsmod.config.Pillar;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Layer 1: Litematica-style dual-column Hub panel.
 * Header: Left brand/version, right auth status badge + 18x18 pixel gear settings button.
 * Left column: Pillar.PARAMS (5 modules) + pillar [Dream 的设置] / [恢复默认].
 * Right column: Pillar.EVIDENCE (6 modules) + pillar [Dream 推荐] / [恢复默认].
 * Footer: Right-aligned global modified counter + adjacent [Dream 的设置] + right-aligned [恢复默认] / [完成].
 */
public class DreamsHubScreen extends DreamsBaseScreen {
	private int panelLeft;
	private int panelWidth;
	private int gearButtonX;
	private int colWidth;
	private int colGap;
	private int columnsTop;
	private int columnsHeight;
	private boolean lockedLayout;

	private final Map<String, DreamStoneButton> moduleButtons = new LinkedHashMap<>();
	private DreamStoneButton paramsDreamBtn;
	private DreamStoneButton paramsResetBtn;
	private DreamStoneButton evidenceDreamBtn;
	private DreamStoneButton evidenceResetBtn;
	private DreamStoneButton globalDreamBtn;
	private DreamStoneButton globalResetBtn;

	public DreamsHubScreen() {
		super(Component.literal("DreamsMod"));
	}

	@Override
	protected void init() {
		this.moduleButtons.clear();
		this.lockedLayout = DreamUiStyle.isReadOnlyLocked();

		this.panelWidth = Math.min(this.width - 20, 560);
		if (this.panelWidth < 340) {
			this.panelWidth = Math.max(240, this.width - 8);
		}
		this.panelLeft = (this.width - this.panelWidth) / 2;
		this.gearButtonX = this.panelLeft + this.panelWidth - 18;
		this.colGap = 12;
		this.colWidth = (this.panelWidth - this.colGap) / 2;

		// Top-right 18x18 pixel gear button opening Mod Settings
		DreamStoneButton gearBtn = this.addRenderableWidget(
			new DreamStoneButton(
				this.gearButtonX, 5, 18, 18, Component.empty(),
				() -> this.minecraft.gui.setScreen(new DreamsSettingsScreen(DreamsHubScreen::new))
			).withIcon(DreamUiStyle::drawGearIcon)
		);
		gearBtn.setTooltip(Tooltip.create(Component.literal("模组设置 (快捷键 / 常规设置)")));

		int topOffset = this.lockedLayout ? 54 : 34;
		int footerTop = this.height - 28;
		this.columnsTop = topOffset;
		this.columnsHeight = Math.max(150, footerTop - topOffset - 6);

		int leftColX = this.panelLeft;
		int rightColX = this.panelLeft + this.colWidth + this.colGap;

		// Pillar 1 header buttons (PARAMS)
		int hdrBtnY = this.columnsTop + 6;
		int resetBtnW = 50;
		int dreamBtnW = Math.min(68, Math.max(46, this.colWidth - 134));
		this.paramsResetBtn = this.addRenderableWidget(new DreamStoneButton(
			leftColX + this.colWidth - 6 - resetBtnW, hdrBtnY, resetBtnW, 18, "恢复默认",
			() -> applyPillarAction(Pillar.PARAMS, false)
		));
		this.paramsDreamBtn = this.addRenderableWidget(new DreamStoneButton(
			this.paramsResetBtn.getX() - 3 - dreamBtnW, hdrBtnY, dreamBtnW, 18, "Dream 的设置",
			() -> applyPillarAction(Pillar.PARAMS, true)
		).withTheme(DreamStoneButton.Theme.DREAM));

		// Pillar 2 header buttons (EVIDENCE)
		this.evidenceResetBtn = this.addRenderableWidget(new DreamStoneButton(
			rightColX + this.colWidth - 6 - resetBtnW, hdrBtnY, resetBtnW, 18, "恢复默认",
			() -> applyPillarAction(Pillar.EVIDENCE, false)
		));
		this.evidenceDreamBtn = this.addRenderableWidget(new DreamStoneButton(
			this.evidenceResetBtn.getX() - 3 - dreamBtnW, hdrBtnY, dreamBtnW, 18, "Dream 推荐",
			() -> applyPillarAction(Pillar.EVIDENCE, true)
		).withTheme(DreamStoneButton.Theme.DREAM));

		// Module stone buttons inside left & right columns
		int btnStartY = this.columnsTop + 32;
		int availH = Math.max(116, this.columnsHeight - 38);
		int btnStep = Math.min(28, Math.max(20, availH / 6));
		int btnHeight = Math.min(22, Math.max(18, btnStep - 4));

		List<ModuleSpec> paramsMods = OptionRegistry.modulesByPillar(Pillar.PARAMS);
		for (int i = 0; i < paramsMods.size(); i++) {
			ModuleSpec mod = paramsMods.get(i);
			DreamStoneButton btn = this.addRenderableWidget(
				new DreamStoneButton(
					leftColX + 6, btnStartY + i * btnStep, this.colWidth - 12, btnHeight,
					mod.title(), () -> openModule(mod)
				)
					.withLeftAlign(true)
					.withIcon((g, ix, iy) -> DreamUiStyle.drawModuleIcon(g, mod, ix, iy))
			);
			this.moduleButtons.put(mod.id(), btn);
		}

		List<ModuleSpec> evidenceMods = OptionRegistry.modulesByPillar(Pillar.EVIDENCE);
		for (int i = 0; i < evidenceMods.size(); i++) {
			ModuleSpec mod = evidenceMods.get(i);
			DreamStoneButton btn = this.addRenderableWidget(
				new DreamStoneButton(
					rightColX + 6, btnStartY + i * btnStep, this.colWidth - 12, btnHeight,
					mod.title(), () -> openModule(mod)
				)
					.withLeftAlign(true)
					.withIcon((g, ix, iy) -> DreamUiStyle.drawModuleIcon(g, mod, ix, iy))
			);
			this.moduleButtons.put(mod.id(), btn);
		}

		// Footer buttons: left-third global [Dream 的设置]; right-aligned [恢复默认], [完成].
		// Dream button x is shared with every column screen so it stays fixed when navigating.
		int gap = DreamUiStyle.FOOTER_ACTION_GAP;
		int doneW = DreamUiStyle.FOOTER_DONE_WIDTH;
		int globalResetW = DreamUiStyle.FOOTER_RESET_WIDTH;
		int globalDreamW = DreamUiStyle.FOOTER_DREAM_BUTTON_WIDTH;
		int doneX = this.panelLeft + this.panelWidth - doneW;
		int globalResetX = doneX - gap - globalResetW;
		int globalDreamX = DreamUiStyle.footerDreamButtonX(this.width);

		this.globalDreamBtn = this.addRenderableWidget(
			new DreamStoneButton(globalDreamX, footerTop, globalDreamW, 20, "Dream 的设置", () -> applyGlobalAction(true))
				.withTheme(DreamStoneButton.Theme.DREAM)
				.withIcon((g, ix, iy) -> g.item(DreamUiStyle.EMERALD_STACK, ix, iy))
		);
		this.globalResetBtn = this.addRenderableWidget(
			new DreamStoneButton(globalResetX, footerTop, globalResetW, 20, "恢复默认", () -> applyGlobalAction(false))
		);
		this.addRenderableWidget(
			new DreamStoneButton(doneX, footerTop, doneW, 20, "完成", this::onClose)
		);

		this.refreshButtonStates();
	}

	private void openModule(ModuleSpec mod) {
		if (mod.isLootModule()) {
			this.minecraft.gui.setScreen(new DreamsLootScreen());
		} else {
			this.minecraft.gui.setScreen(new DreamsCategoryScreen(mod.id()));
		}
	}

	private void applyPillarAction(Pillar pillar, boolean dream) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String prevShield = cfg.getCycle("coord_shield");
		if (dream) {
			cfg.applyDreamPillar(pillar);
		} else {
			cfg.resetPillar(pillar);
		}
		boolean visualChanged = !prevShield.equals(cfg.getCycle("coord_shield"));
		DreamUiStyle.commitConfigChange(visualChanged);
		this.refreshButtonStates();
	}

	private void applyGlobalAction(boolean dream) {
		if (DreamUiStyle.isReadOnlyLocked()) {
			return;
		}
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String prevShield = cfg.getCycle("coord_shield");
		if (dream) {
			cfg.applyDreamAll();
		} else {
			cfg.resetAll();
		}
		boolean visualChanged = !prevShield.equals(cfg.getCycle("coord_shield"));
		DreamUiStyle.commitConfigChange(visualChanged);
		this.refreshButtonStates();
	}

	private void refreshButtonStates() {
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		boolean locked = DreamUiStyle.isReadOnlyLocked();
		boolean modEnabled = ClientConfigBridge.isModEnabled();
		int badgeColor = modEnabled ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GRAY;

		for (Map.Entry<String, DreamStoneButton> entry : this.moduleButtons.entrySet()) {
			if (locked) {
				entry.getValue().setRightBadge(null);
			} else {
				int count = cfg.countModifiedModule(entry.getKey());
				entry.getValue().setRightBadge(count > 0 ? "[" + count + "]" : null, badgeColor);
			}
		}

		this.paramsDreamBtn.active = !locked;
		this.paramsResetBtn.active = !locked && cfg.countModifiedPillar(Pillar.PARAMS) > 0;
		this.evidenceDreamBtn.active = !locked;
		this.evidenceResetBtn.active = !locked && cfg.countModifiedPillar(Pillar.EVIDENCE) > 0;
		this.globalDreamBtn.active = !locked;
		this.globalResetBtn.active = !locked && cfg.countModifiedGlobal() > 0;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Top header bar
		graphics.fill(0, 0, this.width, 28, DreamUiStyle.HEADER_BG);
		graphics.fill(0, 27, this.width, 28, DreamUiStyle.DIVIDER_GREEN);

		// Left: Emerald icon + green DreamsMod + gray version
		graphics.item(DreamUiStyle.EMERALD_STACK, this.panelLeft + 2, 6);
		Component titleText = Component.literal("DreamsMod").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD);
		graphics.text(this.font, titleText, this.panelLeft + 22, 10, DreamUiStyle.TEXT_GREEN, true);
		String verStr = "v" + DreamUiStyle.getModVersion() + " (MC 26.4)";
		int verX = this.panelLeft + 26 + this.font.width(titleText);
		graphics.text(this.font, verStr, verX, 10, DreamUiStyle.TEXT_GRAY, true);

		// Right: authorization badge positioned cleanly left of the 18x18 gear button (with narrow-window trim)
		int badgeRightX = this.gearButtonX - 6;
		int maxBadgeW = Math.max(0, badgeRightX - (verX + this.font.width(verStr) + 8));
		if (maxBadgeW >= 24) {
			String authBadge = DreamUiStyle.trimToWidth(this.font, DreamUiStyle.getAuthBadgeText(), maxBadgeW);
			int badgeW = this.font.width(authBadge);
			graphics.text(this.font, authBadge, badgeRightX - badgeW, 10, DreamUiStyle.getAuthBadgeColor(), true);
		}

		// Optional gold read-only lock banner
		if (this.lockedLayout) {
			DreamUiStyle.drawReadOnlyLockBanner(graphics, this.font, this.panelLeft, 32, this.panelWidth, 18);
		}

		// Two Litematica green-bordered column frames
		int leftColX = this.panelLeft;
		int rightColX = this.panelLeft + this.colWidth + this.colGap;
		DreamUiStyle.drawGreenBorderBox(graphics, leftColX, this.columnsTop, this.colWidth, this.columnsHeight);
		DreamUiStyle.drawGreenBorderBox(graphics, rightColX, this.columnsTop, this.colWidth, this.columnsHeight);

		// Column titles & dividers
		graphics.text(this.font, Component.literal(Pillar.PARAMS.title()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			leftColX + 8, this.columnsTop + 11, DreamUiStyle.TEXT_WHITE, true);
		graphics.fill(leftColX + 4, this.columnsTop + 27, leftColX + this.colWidth - 4, this.columnsTop + 28, DreamUiStyle.DIVIDER_GREEN);

		graphics.text(this.font, Component.literal(Pillar.EVIDENCE.title()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			rightColX + 8, this.columnsTop + 11, DreamUiStyle.TEXT_WHITE, true);
		graphics.fill(rightColX + 4, this.columnsTop + 27, rightColX + this.colWidth - 4, this.columnsTop + 28, DreamUiStyle.DIVIDER_GREEN);

		// Footer bar backdrop
		int footerBarY = this.height - 32;
		graphics.fill(0, footerBarY, this.width, this.height, DreamUiStyle.HEADER_BG);
		graphics.fill(0, footerBarY, this.width, footerBarY + 1, DreamUiStyle.DIVIDER_GREEN);

		// Footer left: global active modification / authorization status counter
		int totalModified = ClientConfigBridge.getConfig().countModifiedGlobal();
		int legendRightX = DreamUiStyle.footerLegendRightX(this.width);
		int availLegendW = Math.max(40, legendRightX - 4);
		String countLabel;
		int countColor;
		if (DreamUiStyle.isReadOnlyLocked()) {
			String full = "当前未授权: 0 项生效 (保持原版)";
			countLabel = this.font.width(full) <= availLegendW ? full : "未授权: 0 项生效";
			countColor = DreamUiStyle.TEXT_GOLD;
		} else if (!ClientConfigBridge.isModEnabled()) {
			String full = "功能总开关已关闭 (已存 " + totalModified + " 项，未生效)";
			String compact = "总开关已关闭 (" + totalModified + " 项未生效)";
			countLabel = this.font.width(full) <= availLegendW ? full : compact;
			countColor = DreamUiStyle.TEXT_GOLD;
		} else {
			countLabel = "当前激活修改: " + totalModified + " 项";
			countColor = totalModified > 0 ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GRAY;
		}
		countLabel = DreamUiStyle.trimToWidth(this.font, countLabel, availLegendW);
		int countX = legendRightX - this.font.width(countLabel);
		graphics.text(this.font, countLabel, countX, this.height - 22, countColor, true);

		super.extractRenderState(graphics);
	}
}
