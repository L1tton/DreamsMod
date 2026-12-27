package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.GuiClientBootstrap;
import com.l1tton.dreamsmod.client.gui.widget.DreamStoneButton;
import com.l1tton.dreamsmod.client.hotkey.DreamShortcutActions;
import com.l1tton.dreamsmod.client.hotkey.KeyConflictAnalyzer;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

/**
 * In-panel settings for DreamsMod bindings and the independent master functionality switch.
 *
 * <p>The "快捷键" tab is deliberately placed to the left of "常规设置". Bindings shown here are the
 * same {@link KeyMapping} instances exposed in vanilla Options -> Controls -> Key Binds, so edits
 * made in either location stay in sync and persist through {@code options.txt}.
 */
public class DreamsSettingsScreen extends DreamsBaseScreen {
	private enum Tab {
		SHORTCUTS("快捷键"),
		GENERAL("常规设置");

		private final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	private final Supplier<Screen> returnTarget;
	private Tab activeTab = Tab.SHORTCUTS;

	private int panelLeft;
	private int panelWidth;
	private int contentTop;
	private int contentHeight;
	private int shortcutRowStart;
	private int shortcutRowHeight;
	private int bindingButtonX;
	private int bindingButtonWidth;
	private int generalRowHeight;
	private int generalRow1Y;
	private int generalRow2Y;
	private int generalButtonX;

	private final Map<KeyMapping, DreamStoneButton> shortcutButtons = new LinkedHashMap<>();
	private final Map<KeyMapping, KeyConflictAnalyzer.AnalysisResult> conflictCache = new LinkedHashMap<>();
	private @Nullable DreamStoneButton resetAllKeysBtn;
	private @Nullable DreamStoneButton masterToggleBtn;
	private @Nullable DreamStoneButton shortcutNotifyBtn;
	private @Nullable KeyMapping selectedKey;

	private static final int SUBTEXT_RED = 0xFFFFAAAA;
	private static final int SUBTEXT_YELLOW = 0xFFFFDD88;

	public DreamsSettingsScreen(Supplier<Screen> returnTarget) {
		super(Component.literal("面板设置"));
		this.returnTarget = returnTarget;
	}

	public DreamsSettingsScreen() {
		this(DreamsHubScreen::new);
	}

	@Override
	public boolean isCapturingKey() {
		return this.selectedKey != null;
	}

	@Override
	protected void init() {
		this.restoreCaptureIfNeeded();
		this.shortcutButtons.clear();
		this.resetAllKeysBtn = null;
		this.masterToggleBtn = null;
		this.shortcutNotifyBtn = null;

		this.panelWidth = Math.min(this.width - 14, 620);
		if (this.panelWidth < 340) {
			this.panelWidth = Math.max(260, this.width - 8);
		}
		this.panelLeft = (this.width - this.panelWidth) / 2;

		this.addRenderableWidget(new DreamStoneButton(
			this.panelLeft, 5, 58, 18, "< 主面板", this::returnToOrigin
		));

		// Two equal tabs: "快捷键" is always the left tab, "常规设置" is to its right.
		int tabGap = 4;
		int tabY = 29;
		int tabW = Math.max(80, (this.panelWidth - tabGap) / 2);
		this.addRenderableWidget(new DreamStoneButton(
			this.panelLeft, tabY, tabW, 18, Tab.SHORTCUTS.label, () -> this.switchTab(Tab.SHORTCUTS)
		).withTheme(this.activeTab == Tab.SHORTCUTS ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL));
		this.addRenderableWidget(new DreamStoneButton(
			this.panelLeft + tabW + tabGap, tabY, tabW, 18, Tab.GENERAL.label, () -> this.switchTab(Tab.GENERAL)
		).withTheme(this.activeTab == Tab.GENERAL ? DreamStoneButton.Theme.ACTIVE_TAB : DreamStoneButton.Theme.NORMAL));

		this.contentTop = 52;
		int footerTop = this.height - 26;
		this.contentHeight = Math.max(80, footerTop - 6 - this.contentTop);

		int gap = DreamUiStyle.FOOTER_ACTION_GAP;
		int doneW = DreamUiStyle.FOOTER_DONE_WIDTH;
		int doneX = this.panelLeft + this.panelWidth - doneW;
		this.addRenderableWidget(new DreamStoneButton(doneX, footerTop, doneW, 20, "完成", this::returnToOrigin));

		if (this.activeTab == Tab.SHORTCUTS) {
			this.initShortcutTab(footerTop, doneX, gap);
		} else {
			this.initGeneralTab();
		}
	}

	private void initShortcutTab(int footerTop, int doneX, int gap) {
		List<KeyMapping> mappings = GuiClientBootstrap.keyMappings();
		this.shortcutRowStart = this.contentTop + 6;
		int availForRows = Math.max(100, this.contentHeight - 26);
		int rawRowH = availForRows / Math.max(1, mappings.size());
		this.shortcutRowHeight = Math.min(34, Math.max(26, rawRowH));
		if (this.shortcutRowHeight * mappings.size() > availForRows) {
			this.shortcutRowHeight = Math.max(20, rawRowH);
		}
		this.bindingButtonWidth = Math.min(136, Math.max(88, this.panelWidth / 4));
		this.bindingButtonX = this.panelLeft + this.panelWidth - this.bindingButtonWidth - 10;

		for (int i = 0; i < mappings.size(); i++) {
			KeyMapping mapping = mappings.get(i);
			int rowY = this.shortcutRowStart + i * this.shortcutRowHeight;
			DreamStoneButton button = this.addRenderableWidget(new DreamStoneButton(
				this.bindingButtonX,
				rowY + (this.shortcutRowHeight - 20) / 2,
				this.bindingButtonWidth,
				20,
				mapping.getTranslatedKeyMessage(),
				() -> this.beginCapture(mapping)
			));
			this.shortcutButtons.put(mapping, button);
		}

		int resetW = 76;
		this.resetAllKeysBtn = this.addRenderableWidget(new DreamStoneButton(
			doneX - gap - resetW, footerTop, resetW, 20, "重置默认按键", this::resetAllMappingsToDefault
		));
		this.refreshShortcutWidgets();
	}

	private void initGeneralTab() {
		int buttonW = Math.min(136, Math.max(96, this.panelWidth / 4));
		this.generalRowHeight = this.contentHeight >= 180 ? 34 : 28;
		this.generalRow1Y = this.contentTop + 8;
		this.generalRow2Y = this.generalRow1Y + this.generalRowHeight + 4;
		this.generalButtonX = this.panelLeft + this.panelWidth - buttonW - 14;
		int btnOffsetY = (this.generalRowHeight - 20) / 2;

		this.masterToggleBtn = this.addRenderableWidget(new DreamStoneButton(
			this.generalButtonX,
			this.generalRow1Y + btnOffsetY,
			buttonW,
			20,
			Component.empty(),
			() -> {
				if (DreamUiStyle.isReadOnlyLocked()) {
					this.refreshGeneralWidgets();
					return;
				}
				DreamShortcutActions.toggleModEnabled(this.minecraft, false);
				this.refreshGeneralWidgets();
			}
		));

		this.shortcutNotifyBtn = this.addRenderableWidget(new DreamStoneButton(
			this.generalButtonX,
			this.generalRow2Y + btnOffsetY,
			buttonW,
			20,
			Component.empty(),
			() -> {
				ClientConfigBridge.setShortcutNotifyEnabled(!ClientConfigBridge.isShortcutNotifyEnabled());
				this.refreshGeneralWidgets();
			}
		));

		this.refreshGeneralWidgets();
	}

	private void switchTab(Tab tab) {
		if (this.activeTab == tab) {
			return;
		}
		this.cancelCapture();
		this.activeTab = tab;
		this.rebuildWidgets();
	}

	private void beginCapture(KeyMapping mapping) {
		if (this.selectedKey != null) {
			this.restoreCaptureIfNeeded();
		}
		this.selectedKey = mapping;
		this.refreshShortcutWidgets();
	}

	private void completeCapture(InputConstants.Key key) {
		KeyMapping mapping = this.selectedKey;
		if (mapping == null) {
			return;
		}
		mapping.setKey(key);
		this.selectedKey = null;
		KeyMapping.resetMapping();
		if (this.minecraft.options != null) {
			this.minecraft.options.save();
		}
		this.refreshShortcutWidgets();
	}

	private void cancelCapture() {
		if (this.selectedKey == null) {
			return;
		}
		this.restoreCaptureIfNeeded();
		this.refreshShortcutWidgets();
	}

	private void restoreCaptureIfNeeded() {
		this.selectedKey = null;
	}

	private void resetAllMappingsToDefault() {
		this.restoreCaptureIfNeeded();
		for (KeyMapping mapping : GuiClientBootstrap.keyMappings()) {
			mapping.setKey(mapping.getDefaultKey());
		}
		KeyMapping.resetMapping();
		if (this.minecraft.options != null) {
			this.minecraft.options.save();
		}
		this.refreshShortcutWidgets();
	}

	private void refreshShortcutWidgets() {
		boolean anyCustom = false;
		for (Map.Entry<KeyMapping, DreamStoneButton> entry : this.shortcutButtons.entrySet()) {
			KeyMapping mapping = entry.getKey();
			DreamStoneButton button = entry.getValue();
			boolean capturing = mapping == this.selectedKey;
			button.setMessage(capturing ? Component.literal("按下按键...") : mapping.getTranslatedKeyMessage());
			button.setTheme(capturing || !mapping.isDefault()
				? DreamStoneButton.Theme.DREAM
				: DreamStoneButton.Theme.NORMAL);
			if (!mapping.isDefault()) {
				anyCustom = true;
			}
		}
		this.refreshConflictAnalyses();
		if (this.resetAllKeysBtn != null) {
			this.resetAllKeysBtn.active = anyCustom;
		}
	}

	private void refreshConflictAnalyses() {
		this.conflictCache.clear();
		for (KeyMapping mapping : GuiClientBootstrap.keyMappings()) {
			this.conflictCache.put(mapping, KeyConflictAnalyzer.analyze(this.minecraft, mapping));
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (this.activeTab == Tab.SHORTCUTS && this.minecraft != null && this.minecraft.gui.screen() == this) {
			this.refreshConflictAnalyses();
		}
	}

	private void refreshGeneralWidgets() {
		if (this.masterToggleBtn != null) {
			boolean locked = DreamUiStyle.isReadOnlyLocked();
			boolean enabled = ClientConfigBridge.isModEnabled();
			this.masterToggleBtn.active = !locked;
			this.masterToggleBtn.setMessage(Component.literal(locked ? "未授权 (已锁定)" : (enabled ? "已启用" : "已关闭")));
			this.masterToggleBtn.setTheme(!locked && enabled ? DreamStoneButton.Theme.DREAM : DreamStoneButton.Theme.NORMAL);
		}
		if (this.shortcutNotifyBtn != null) {
			boolean notify = ClientConfigBridge.isShortcutNotifyEnabled();
			this.shortcutNotifyBtn.active = true;
			this.shortcutNotifyBtn.setMessage(Component.literal(notify ? "已开启" : "已关闭"));
			this.shortcutNotifyBtn.setTheme(notify ? DreamStoneButton.Theme.DREAM : DreamStoneButton.Theme.NORMAL);
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (this.selectedKey != null) {
			if (event.isEscape()) {
				this.cancelCapture();
			} else {
				InputConstants.Key key = InputConstants.getKey(event);
				if (!key.equals(InputConstants.UNKNOWN)) {
					this.completeCapture(key);
				}
			}
			return true;
		}
		if (event.isEscape()) {
			this.returnToOrigin();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (this.selectedKey != null) {
			this.completeCapture(InputConstants.Type.MOUSE.getOrCreate(event.button()));
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
		this.returnToOrigin();
	}

	@Override
	public void removed() {
		this.restoreCaptureIfNeeded();
		super.removed();
	}

	private void returnToOrigin() {
		this.restoreCaptureIfNeeded();
		this.minecraft.gui.setScreen(this.returnTarget.get());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		// Header bar
		graphics.fill(0, 0, this.width, 26, DreamUiStyle.HEADER_BG);
		graphics.fill(0, 25, this.width, 26, DreamUiStyle.DIVIDER_GREEN);
		graphics.text(
			this.font,
			Component.literal("面板设置").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			this.panelLeft + 68,
			10,
			DreamUiStyle.TEXT_WHITE,
			true
		);
		String headerHint = this.activeTab == Tab.SHORTCUTS ? "快捷键与原版游戏设置互通" : "功能总开关与提醒偏好";
		int hintW = this.font.width(headerHint);
		graphics.text(
			this.font, headerHint, this.panelLeft + this.panelWidth - hintW, 10, DreamUiStyle.TEXT_GRAY, true
		);

		DreamUiStyle.drawGreenBorderBox(graphics, this.panelLeft, this.contentTop, this.panelWidth, this.contentHeight);
		if (this.activeTab == Tab.SHORTCUTS) {
			this.extractShortcutTab(graphics);
		} else {
			this.extractGeneralTab(graphics);
		}

		// Footer bar
		int footerBarY = this.height - 30;
		graphics.fill(0, footerBarY, this.width, this.height, DreamUiStyle.HEADER_BG);
		graphics.fill(0, footerBarY, this.width, footerBarY + 1, DreamUiStyle.DIVIDER_GREEN);
		String footerHint = this.activeTab == Tab.SHORTCUTS
			? "修改即时保存 · 支持键盘与鼠标按键"
			: "关闭总开关不会修改参数 · 提醒偏好即时保存";
		int footerRightLimit = this.activeTab == Tab.SHORTCUTS && this.resetAllKeysBtn != null
			? this.resetAllKeysBtn.getX() - 6
			: this.panelLeft + this.panelWidth - DreamUiStyle.FOOTER_DONE_WIDTH - 6;
		int maxFooterHintW = Math.max(40, footerRightLimit - this.panelLeft);
		graphics.text(
			this.font,
			DreamUiStyle.trimToWidth(this.font, footerHint, maxFooterHintW),
			this.panelLeft,
			this.height - 20,
			DreamUiStyle.TEXT_GRAY,
			true
		);

		super.extractRenderState(graphics);
	}

	private void extractShortcutTab(GuiGraphicsExtractor graphics) {
		List<KeyMapping> mappings = GuiClientBootstrap.keyMappings();
		int mx = graphics.mouseX();
		int my = graphics.mouseY();
		int barX = this.bindingButtonX - 5;
		int textLeft = this.panelLeft + 12;
		int textRight = barX - 6;
		int availW = Math.max(60, textRight - textLeft);
		boolean twoLineCapable = this.shortcutRowHeight >= 26;

		KeyConflictAnalyzer.AnalysisResult hoveredTooltipAnalysis = null;

		for (int i = 0; i < mappings.size(); i++) {
			KeyMapping mapping = mappings.get(i);
			int rowY = this.shortcutRowStart + i * this.shortcutRowHeight;
			int rowBottom = rowY + this.shortcutRowHeight;
			boolean capturing = mapping == this.selectedKey;
			boolean rowHovered = this.selectedKey == null
				&& mx >= this.panelLeft + 4 && mx < this.panelLeft + this.panelWidth - 4
				&& my >= rowY && my < rowBottom;

			if (capturing) {
				graphics.fill(
					this.panelLeft + 4, rowY, this.panelLeft + this.panelWidth - 4, rowBottom, DreamUiStyle.ROW_SELECTED_BG
				);
			} else if (rowHovered) {
				graphics.fill(
					this.panelLeft + 4, rowY, this.panelLeft + this.panelWidth - 4, rowBottom, DreamUiStyle.ROW_HOVER_BG
				);
			}
			if (i > 0) {
				graphics.fill(
					this.panelLeft + 8, rowY, this.panelLeft + this.panelWidth - 8, rowY + 1, 0x2255FF55
				);
			}

			KeyConflictAnalyzer.AnalysisResult analysis = this.conflictCache.getOrDefault(
				mapping, KeyConflictAnalyzer.AnalysisResult.NONE
			);

			// 2px graded conflict status bar immediately left of the binding button
			if (analysis.hasAny()) {
				int barColor = analysis.isRed() ? DreamUiStyle.TEXT_RED : DreamUiStyle.TEXT_GOLD;
				graphics.fill(barX, rowY + 4, barX + 2, rowBottom - 4, barColor);
				if (rowHovered) {
					hoveredTooltipAnalysis = analysis;
				}
			}

			String displayName = Component.translatable(mapping.getName()).getString();
			int titleColor = capturing ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE;

			if (!analysis.hasAny()) {
				int textY = rowY + (this.shortcutRowHeight - 8) / 2;
				graphics.text(
					this.font,
					DreamUiStyle.trimToWidth(this.font, displayName, availW),
					textLeft,
					textY,
					titleColor,
					true
				);
			} else {
				int line1Y = twoLineCapable
					? rowY + Math.max(3, (this.shortcutRowHeight - 20) / 2)
					: rowY + (this.shortcutRowHeight - 8) / 2;
				int badgeColor = analysis.isRed() ? DreamUiStyle.TEXT_RED : DreamUiStyle.TEXT_GOLD;

				String badge = analysis.badgeText();
				int badgeW = this.font.width(badge);
				int titleW = this.font.width(displayName);
				int gapW = 8;

				// Switch to compact badge on narrow windows so title & badge never overlap
				if (titleW + gapW + badgeW > availW) {
					badge = analysis.compactBadgeText();
					badgeW = this.font.width(badge);
					gapW = 6;
				}
				int maxBadgeW = Math.max(24, availW - 24 - gapW);
				String drawnBadge = DreamUiStyle.trimToWidth(this.font, badge, maxBadgeW);
				int drawnBadgeW = this.font.width(drawnBadge);
				int maxTitleW = Math.max(24, availW - gapW - drawnBadgeW);
				graphics.text(
					this.font,
					DreamUiStyle.trimToWidth(this.font, displayName, maxTitleW),
					textLeft,
					line1Y,
					titleColor,
					true
				);
				graphics.text(
					this.font,
					drawnBadge,
					textRight - drawnBadgeW,
					line1Y,
					badgeColor,
					true
				);

				if (twoLineCapable && !analysis.subtext().isEmpty()) {
					int line2Y = line1Y + 11;
					int subColor = analysis.isRed() ? SUBTEXT_RED : SUBTEXT_YELLOW;
					graphics.text(
						this.font,
						DreamUiStyle.trimToWidth(this.font, analysis.subtext(), availW),
						textLeft,
						line2Y,
						subColor,
						true
					);
				}
			}
		}

		if (hoveredTooltipAnalysis != null && !hoveredTooltipAnalysis.tooltipLines().isEmpty()) {
			int maxTooltipW = Math.min(310, Math.max(180, this.width - 28));
			List<FormattedCharSequence> wrapped = new ArrayList<>();
			for (Component line : hoveredTooltipAnalysis.tooltipLines()) {
				wrapped.addAll(this.font.split(line, maxTooltipW));
			}
			graphics.setTooltipForNextFrame(this.font, wrapped, mx, my);
		}

		String instruction = this.selectedKey != null
			? "请按下新的按键或鼠标按键；按 ESC 取消"
			: "点击右侧修改 · 悬停行查看冲突优先级明细 · 红=真单键冲突 / 黄=组合键或异域共用";
		graphics.centeredText(
			this.font,
			DreamUiStyle.trimToWidth(this.font, instruction, this.panelWidth - 16),
			this.panelLeft + this.panelWidth / 2,
			this.contentTop + this.contentHeight - 13,
			this.selectedKey != null ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GRAY
		);
	}

	private void extractGeneralTab(GuiGraphicsExtractor graphics) {
		int textX = this.panelLeft + 14;
		int maxLabelW = Math.max(60, this.generalButtonX - textX - 10);
		boolean spacious = this.generalRowHeight >= 32;
		int titleOffY = spacious ? 4 : 3;
		int descOffY = spacious ? 16 : 14;

		// Row 1: DreamsMod Master Switch
		graphics.text(
			this.font,
			Component.literal("DreamsMod 功能总开关").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			textX,
			this.generalRow1Y + titleOffY,
			DreamUiStyle.TEXT_WHITE,
			true
		);
		graphics.text(
			this.font,
			DreamUiStyle.trimToWidth(this.font, "暂停/恢复全部参数与证据隐藏效果，不改动已保存参数", maxLabelW),
			textX,
			this.generalRow1Y + descOffY,
			DreamUiStyle.TEXT_GRAY,
			true
		);

		// Subtle divider between Row 1 and Row 2
		graphics.fill(
			this.panelLeft + 10,
			this.generalRow2Y - 2,
			this.panelLeft + this.panelWidth - 10,
			this.generalRow2Y - 1,
			0x3355FF55
		);

		// Row 2: Shortcut Toggle Reminder Switch
		graphics.text(
			this.font,
			Component.literal("快捷键切换提醒").withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD),
			textX,
			this.generalRow2Y + titleOffY,
			DreamUiStyle.TEXT_WHITE,
			true
		);
		graphics.text(
			this.font,
			DreamUiStyle.trimToWidth(this.font, "按快捷键切换功能时在动作栏显示状态提醒；关闭后静默无痕切换", maxLabelW),
			textX,
			this.generalRow2Y + descOffY,
			DreamUiStyle.TEXT_GRAY,
			true
		);

		boolean locked = DreamUiStyle.isReadOnlyLocked();
		boolean enabled = ClientConfigBridge.isModEnabled();
		boolean active = ClientConfigBridge.isFunctionalityEnabled();
		boolean notify = ClientConfigBridge.isShortcutNotifyEnabled();
		PlayerDreamsConfig cfg = ClientConfigBridge.getConfig();
		String state = active
			? "生效中"
			: (locked ? "未授权（全部保持原版）" : "功能总开关已关闭（未生效）");
		String[] infoLines = {
			"总开关状态：" + (locked ? "已锁定（仅 target 玩家可切换）" : (enabled ? "已启用" : "已关闭")),
			"当前生效状态：" + state,
			"快捷键切换提醒：" + (notify ? "已开启（动作栏显示提示）" : "已关闭（静默无痕切换）"),
			"已配置修改：" + (locked
				? "0 项生效（未授权）"
				: (cfg.countModifiedGlobal() + " 项参数 · " + cfg.countModifiedLootTables() + " 张战利品表")),
			"关闭总开关不会修改、清空或重置任何已保存参数。"
		};

		int infoX = this.panelLeft + 12;
		int infoY = this.generalRow2Y + this.generalRowHeight + 6;
		int infoW = this.panelWidth - 24;
		int maxInfoH = (this.contentTop + this.contentHeight - 18) - infoY;
		if (maxInfoH >= 24) {
			int lineStep = maxInfoH >= 80 ? 13 : 11;
			int infoH = Math.min(maxInfoH, 12 + infoLines.length * lineStep);
			graphics.fill(infoX, infoY, infoX + infoW, infoY + infoH, 0x66101410);
			graphics.outline(infoX, infoY, infoW, infoH, DreamUiStyle.DIVIDER_GREEN);
			int lineY = infoY + 6;
			for (int i = 0; i < infoLines.length; i++) {
				int ly = lineY + i * lineStep;
				if (ly + 8 > infoY + infoH - 3) {
					break;
				}
				int color;
				if (i == 0) {
					color = locked ? DreamUiStyle.TEXT_GOLD : (enabled ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GOLD);
				} else if (i == 1) {
					color = active ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GOLD;
				} else if (i == 2) {
					color = notify ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_GOLD;
				} else if (i == infoLines.length - 1) {
					color = DreamUiStyle.TEXT_GOLD;
				} else {
					color = DreamUiStyle.TEXT_WHITE;
				}
				graphics.text(
					this.font,
					DreamUiStyle.trimToWidth(this.font, infoLines[i], infoW - 16),
					infoX + 8,
					ly,
					color,
					true
				);
			}
		}

		String hotkeyHint = "可在左侧「快捷键」页绑定功能快捷键；安全拒绝提示始终保留不受静默开关屏蔽。";
		graphics.centeredText(
			this.font,
			DreamUiStyle.trimToWidth(this.font, hotkeyHint, this.panelWidth - 16),
			this.panelLeft + this.panelWidth / 2,
			this.contentTop + this.contentHeight - 13,
			DreamUiStyle.TEXT_GRAY
		);
	}
}
