package com.l1tton.dreamsmod.client.hotkey;

import com.l1tton.dreamsmod.client.gui.GuiClientBootstrap;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.Dialogs;
import net.minecraft.tags.DialogTags;
import org.jspecify.annotations.Nullable;

/**
 * Precise MC 26.4 keybind conflict & trigger-priority analyzer for {@code DreamsSettingsScreen}.
 *
 * <p>Models the real MC 26.4 input pipeline order:
 * <ol>
 *   <li>Stage 1: {@code KeyboardHandler.keyPress} / {@code MouseHandler.onButton} -> {@code Minecraft.handleGlobalKeyPress}
 *       ({@code keyFullscreen}, {@code keyScreenshot}, {@code keyFriends}) & debug combo handler ({@code keyDebugModifier + debugKey}).</li>
 *   <li>Stage 2: {@code Minecraft.handleKeybinds} & {@code Gui.handleKeybinds}
 *       (screen-opening keys {@code E/L/T//}, conditional screen keys {@code G/P}, and non-screen gameplay keys).</li>
 *   <li>Stage 3: {@code ClientTickEvents.END_CLIENT_TICK} ({@code GuiClientBootstrap}:
 *       {@code openPanelKey} first, then {@code toggleElytra -> toggleAimAssist -> toggleAutoJump -> toggleModEnabled}).</li>
 * </ol>
 */
public final class KeyConflictAnalyzer {
	private static final Pattern MOD_COMBO_PATTERN = Pattern.compile(
		"(?i)(?:ctrl|control|shift|alt|meta|super|cmd|command|win|option|f\\d+)\\s*\\+\\s*\\S"
	);

	private KeyConflictAnalyzer() {
	}

	public enum Severity {
		NONE,
		YELLOW,
		RED
	}

	public enum ConflictKind {
		VANILLA_HARD_BLOCK(0, Severity.RED, "单键冲突 · 原版优先阻断", "原版阻断"),
		INTERNAL_PANEL_BLOCKS(1, Severity.RED, "单键冲突 · 主面板优先阻断", "主面板阻断"),
		VANILLA_CONDITIONAL_BLOCK(2, Severity.RED, "单键冲突 · 条件优先抢占", "条件抢占"),
		INTERNAL_DUAL_TRIGGER(3, Severity.RED, "单键冲突 · 同刻先后双触发", "同刻双触发"),
		VANILLA_DUAL_TRIGGER(4, Severity.RED, "单键冲突 · 同刻先后双触发", "同刻双触发"),
		MOD_DUAL_TRIGGER(5, Severity.RED, "单键冲突 · 同刻先后双触发", "同刻双触发"),
		COMBO_DEBUG_KEY(6, Severity.YELLOW, "组合键共用 · 互不影响", "组合键共用"),
		COMBO_CREATIVE_ACTIVATOR(7, Severity.YELLOW, "组合键共用 · 互不影响", "组合键共用"),
		DOMAIN_SCREEN_ONLY(8, Severity.YELLOW, "异域共用 · 互不影响", "异域共用"),
		COMBO_MOD_KEY(9, Severity.YELLOW, "组合键共用 · 互不影响", "组合键共用");

		private final int sortOrder;
		private final Severity severity;
		private final String badgeText;
		private final String compactBadgeText;

		ConflictKind(int sortOrder, Severity severity, String badgeText, String compactBadgeText) {
			this.sortOrder = sortOrder;
			this.severity = severity;
			this.badgeText = badgeText;
			this.compactBadgeText = compactBadgeText;
		}

		public int sortOrder() {
			return this.sortOrder;
		}

		public Severity severity() {
			return this.severity;
		}

		public String badgeText() {
			return this.badgeText;
		}

		public String compactBadgeText() {
			return this.compactBadgeText;
		}
	}

	public record ConflictEntry(
		KeyMapping other,
		String otherDisplayName,
		Severity severity,
		ConflictKind kind,
		String comboTag,
		String shortImpact,
		List<Component> tooltipLines
	) {
	}

	public record AnalysisResult(
		Severity severity,
		String badgeText,
		String compactBadgeText,
		String subtext,
		List<ConflictEntry> entries,
		List<Component> tooltipLines
	) {
		public static final AnalysisResult NONE = new AnalysisResult(
			Severity.NONE, "", "", "", List.of(), List.of()
		);

		public boolean hasAny() {
			return this.severity != Severity.NONE;
		}

		public boolean isRed() {
			return this.severity == Severity.RED;
		}

		public boolean isYellow() {
			return this.severity == Severity.YELLOW;
		}
	}

	public static AnalysisResult analyze(@Nullable Minecraft minecraft, @Nullable KeyMapping self) {
		if (minecraft == null || minecraft.options == null || self == null || self.isUnbound()) {
			return AnalysisResult.NONE;
		}
		Options options = minecraft.options;
		List<ConflictEntry> found = new ArrayList<>();
		for (KeyMapping other : options.keyMappings) {
			if (other == null || other == self || other.isUnbound() || !other.same(self)) {
				continue;
			}
			found.add(classify(minecraft, options, self, other));
		}
		if (found.isEmpty()) {
			return AnalysisResult.NONE;
		}

		found.sort(Comparator.comparingInt(e -> e.kind().sortOrder()));
		ConflictEntry primary = found.getFirst();
		Severity overall = primary.severity();

		String badge = primary.kind().badgeText();
		String compactBadge = primary.kind().compactBadgeText();
		if (overall == Severity.YELLOW) {
			boolean allScreenOnly = found.stream().allMatch(e -> e.kind() == ConflictKind.DOMAIN_SCREEN_ONLY);
			badge = allScreenOnly ? "异域共用 · 互不影响" : "组合键共用 · 互不影响";
			compactBadge = allScreenOnly ? "异域共用" : "组合键共用";
		}

		String subtext = buildSubtext(found);
		List<Component> tooltip = buildTooltip(self, found);
		return new AnalysisResult(overall, badge, compactBadge, subtext, List.copyOf(found), tooltip);
	}

	private static ConflictEntry classify(Minecraft minecraft, Options options, KeyMapping self, KeyMapping other) {
		String selfKeyText = self.getTranslatedKeyMessage().getString();
		String otherName = displayName(other);
		boolean selfIsPanel = self == GuiClientBootstrap.openPanelKey;

		// 1. YELLOW: Vanilla debug combo keys (F3 + <key>, all 22 keys in Options.debugKeys)
		if (other.getCategory() == KeyMapping.Category.DEBUG
			&& other != options.keyDebugOverlay
			&& other != options.keyDebugModifier) {
			return classifyDebugCombo(options, other, otherName, selfKeyText);
		}

		// 2. YELLOW: Creative hotbar save/load activator modifiers (C / X + 1~9)
		if (other == options.keySaveHotbarActivator || other == options.keyLoadHotbarActivator) {
			String comboTag = selfKeyText + "+1~9";
			String shortImpact = "共用组合键「" + otherName + "」(创造 " + comboTag + "): 单按不触发原版动作";
			List<Component> lines = List.of(
				bulletGold("组合键共用", "原版「" + otherName + "」(" + comboTag + ")"),
				detailGray("机制: 原版从不消费该键点击，仅在创造模式按住并按 1~9 存取快捷栏时读取按下状态"),
				detailGray("影响: 单按 " + selfKeyText + " 不触发原版动作；仅创造模式按住组合瞬间会触发一次本快捷键")
			);
			return new ConflictEntry(other, otherName, Severity.YELLOW, ConflictKind.COMBO_CREATIVE_ACTIVATOR, comboTag, shortImpact, lines);
		}

		// 3. YELLOW: Container-screen-only repeat recipe / trade key (default R)
		if (other == options.keyRepeatRecipeOrTrade) {
			String shortImpact = "异域共用「" + otherName + "」: 仅在配方书/交易界面内生效，游戏内互不影响";
			List<Component> lines = List.of(
				bulletGold("异域共用", "原版「" + otherName + "」(仅界面内)"),
				detailGray("机制: 原版仅在已打开配方书或村民交易界面时消费，游戏内(无界面)从不触发"),
				detailGray("影响: 打开容器界面时本快捷键不运行，游戏内操作时原版不响应，完全互不影响")
			);
			return new ConflictEntry(other, otherName, Severity.YELLOW, ConflictKind.DOMAIN_SCREEN_ONLY, otherName, shortImpact, lines);
		}

		// 4. RED: DreamsMod internal single-key conflicts (ordered by GuiClientBootstrap END_CLIENT_TICK)
		List<KeyMapping> dreamsKeys = GuiClientBootstrap.keyMappings();
		int selfIdx = dreamsKeys.indexOf(self);
		int otherIdx = dreamsKeys.indexOf(other);
		if (otherIdx >= 0) {
			return classifyInternalConflict(self, other, otherName, selfIdx, otherIdx);
		}

		// 5. RED: Stage 1 Global Hard Intercept (Minecraft.handleGlobalKeyPress before KeyMapping.click)
		if (other == options.keyFullscreen || other == options.keyScreenshot) {
			String shortImpact = "冲突「" + otherName + "」: 原版在全局按键最先拦截并跳过分发，本键完全无法触发";
			List<Component> lines = List.of(
				bulletRed("单键冲突 · 原版优先阻断", "原版「" + otherName + "」"),
				detailGray("时序: Stage 1 全局拦截(handleGlobalKeyPress)先于点击分发直接截断"),
				detailRed("影响: 原版绝对优先触发，点击不会入队，本快捷键完全失效无法触发")
			);
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_HARD_BLOCK, "", shortImpact, lines);
		}

		// 6. RED: Stage 2 Same-Tick Open-Screen Block (handleKeybinds opens Screen before END_CLIENT_TICK)
		if (other == options.keyInventory
			|| other == options.keyAdvancements
			|| other == options.keyChat
			|| other == options.keyCommand) {
			String shortImpact = "冲突「" + otherName + "」: 原版同刻先开窗，本键被彻底阻断无法触发";
			List<Component> lines = List.of(
				bulletRed("单键冲突 · 原版优先阻断", "原版「" + otherName + "」"),
				detailGray("时序: 原版 handleKeybinds 早于 END_CLIENT_TICK 执行并立即打开界面"),
				detailRed("影响: 原版同刻优先弹窗(gui.screen != null)，本快捷键因非空界面检测被彻底阻断")
			);
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_HARD_BLOCK, "", shortImpact, lines);
		}

		// 7. RED: Conditional Preemption — G (keyQuickActions), P (keyOtherPlayers), O (keyFriends)
		if (other == options.keyQuickActions) {
			return classifyQuickActions(minecraft, other, otherName);
		}
		if (other == options.keyOtherPlayers) {
			return classifyOtherPlayers(minecraft, other, otherName);
		}
		if (other == options.keyFriends) {
			return classifyFriends(minecraft, other, otherName);
		}

		// 8. RED: Debug Overlay / Debug Modifier themselves (default F3)
		if (other == options.keyDebugOverlay || other == options.keyDebugModifier) {
			return classifyDebugBaseKey(options, other, otherName, selfIsPanel);
		}

		// 9. RED: Spectator-only keys (dual-trigger ONLY in spectator mode, harmless in survival/creative)
		if (other == options.keySpectatorOutlines
			|| other == options.keySpectatorHotbar
			|| other == options.keyToggleSpectatorShaderEffects) {
			String shortImpact = "冲突「" + otherName + "」: 仅旁观模式与原版同刻双触发，生存/创造无影响";
			List<Component> lines = List.of(
				bulletRed("单键冲突 · 同刻先后双触发", "原版「" + otherName + "」(旁观专用)"),
				detailGray("时序: 原版先执行旁观动作，随后 END_CLIENT_TICK 本键紧接着触发"),
				detailYellow("影响: 仅旁观模式两边同时触发；生存/创造模式下原版无效果，本键正常触发")
			);
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_DUAL_TRIGGER, "", shortImpact, lines);
		}

		// 10. RED: All remaining vanilla gameplay / movement / hotbar / camera / HUD keys
		if (isKnownVanillaKey(options, other)) {
			String shortImpact = selfIsPanel
				? "冲突「" + otherName + "」: 原版同刻先执行，随后打开主面板并松开移动输入"
				: "冲突「" + otherName + "」: 原版同刻先执行，随后本键紧接着触发(按一次双生效)";
			List<Component> lines = new ArrayList<>();
			lines.add(bulletRed("单键冲突 · 同刻先后双触发", "原版「" + otherName + "」"));
			lines.add(detailGray("时序: 原版在同刻先执行对应动作(不弹界面)，随后 END_CLIENT_TICK 触发本键"));
			if (selfIsPanel) {
				lines.add(detailYellow("影响: 按一次两边同时生效，且打开主面板瞬间会释放持续按住的移动/操作键"));
			} else {
				lines.add(detailYellow("影响: 双方独立消费点击计数，按一次键原版动作与本快捷键会同时生效"));
			}
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_DUAL_TRIGGER, "", shortImpact, lines);
		}

		// 11. YELLOW vs RED: Third-party mod KeyMappings
		if (looksLikeModComboKey(self, other)) {
			String otherKeyLabel = other.getTranslatedKeyMessage().getString();
			String shortImpact = "共用模组组合键「" + otherName + "」(" + otherKeyLabel + "): 需搭配修饰键，单按互不影响";
			List<Component> lines = List.of(
				bulletGold("组合键共用", "其他模组「" + otherName + "」(" + otherKeyLabel + ")"),
				detailGray("影响: 对方为带修饰键的组合按键，单按 " + selfKeyText + " 通常不会与该组合键互相干扰")
			);
			return new ConflictEntry(other, otherName, Severity.YELLOW, ConflictKind.COMBO_MOD_KEY, otherKeyLabel, shortImpact, lines);
		}

		String shortImpact = "冲突他模组「" + otherName + "」: 同刻先后双触发(若对方先开 GUI 则阻断本键)";
		List<Component> lines = List.of(
			bulletRed("单键冲突 · 同刻先后双触发", "其他模组「" + otherName + "」"),
			detailGray("时序: 双方共享同一单键，按一次键通常会在同刻先后同时触发"),
			detailYellow("影响: 若该模组在更早阶段打开了 GUI 界面，也会导致本快捷键被阻断")
		);
		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.MOD_DUAL_TRIGGER, "", shortImpact, lines);
	}

	private static ConflictEntry classifyDebugCombo(Options options, KeyMapping other, String otherName, String selfKeyText) {
		boolean modifierUnbound = options.keyDebugModifier.isUnbound();
		String modKey = modifierUnbound ? "调试修饰键(未绑定)" : options.keyDebugModifier.getTranslatedKeyMessage().getString();
		String comboTag = modifierUnbound ? otherName : (modKey + "+" + selfKeyText);
		boolean isCrash = other == options.keyDebugCrash;

		String shortImpact = modifierUnbound
			? "共用调试键「" + otherName + "」: 调试修饰键未绑定，单按互不影响"
			: "共用组合键 " + comboTag + "「" + otherName + "」: 需按住 " + modKey + "，单按互不影响";

		List<Component> lines = new ArrayList<>();
		lines.add(bulletGold("组合键共用", "原版「" + otherName + "」(" + (modifierUnbound ? "需调试修饰键" : modKey + " + " + selfKeyText) + ")"));
		if (modifierUnbound) {
			lines.add(detailGray("影响: 当前原版调试修饰键未绑定，该调试组合键无法触发，与本单键完全互不影响"));
		} else if (isCrash) {
			lines.add(detailGray("影响: 需按住 " + modKey + "+" + selfKeyText + " 持续 10 秒才触发强制崩溃，单按 " + selfKeyText + " 完全互不影响"));
		} else {
			lines.add(detailGray("影响: 需按住 " + modKey + " 才触发；单按 " + selfKeyText + " 不触发原版调试，按 " + comboTag + " 时原版跳过点击分发也不误触本键，双向互不影响"));
		}
		return new ConflictEntry(other, otherName, Severity.YELLOW, ConflictKind.COMBO_DEBUG_KEY, comboTag, shortImpact, lines);
	}

	private static ConflictEntry classifyQuickActions(Minecraft minecraft, KeyMapping other, String otherName) {
		OptionalInt dialogCountOpt = queryQuickActionsDialogCount(minecraft);
		boolean isMp = minecraft.isMultiplayerServer();
		String envWord = isMp ? "服务器" : "世界";

		String shortImpact;
		List<Component> lines = new ArrayList<>();
		lines.add(bulletRed("单键冲突 · 条件优先抢占", "原版「" + otherName + "」"));
		lines.add(detailGray("时序: 原版 handleKeybinds 先查 #minecraft:quick_actions 对话框标签，后到本键"));
		lines.add(detailYellow("规则: 未配置对话框时原版空跑、本键正常触发；已配置时原版同刻优先弹窗阻断本键"));

		if (dialogCountOpt.isPresent()) {
			int count = dialogCountOpt.getAsInt();
			if (count == 0) {
				shortImpact = "冲突「" + otherName + "」: 当前" + envWord + "无对话框(可正常触发), 有则原版优先弹窗阻断";
				lines.add(Component.literal("  当前状态: 本" + envWord + "未配置快捷操作对话框 → 当前可正常触发")
					.withStyle(ChatFormatting.GREEN));
			} else {
				shortImpact = "冲突「" + otherName + "」: 当前" + envWord + "已配对话框(原版优先弹窗阻断本键)";
				lines.add(Component.literal("  当前状态: 本" + envWord + "已配置 " + count + " 项快捷操作对话框 → 当前会被原版优先弹窗阻断")
					.withStyle(ChatFormatting.RED));
			}
		} else {
			shortImpact = "冲突「" + otherName + "」: 无对话框服正常, 有则原版优先弹窗阻断";
		}

		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_CONDITIONAL_BLOCK, "", shortImpact, lines);
	}

	private static ConflictEntry classifyOtherPlayers(Minecraft minecraft, KeyMapping other, String otherName) {
		boolean opensScreen = minecraft.isMultiplayerServer() || SharedConstants.DEBUG_SOCIAL_INTERACTIONS;
		String shortImpact = opensScreen
			? "冲突「" + otherName + "」: 当前联机/局域网原版优先开窗阻断本键"
			: "冲突「" + otherName + "」: 当前纯单人不弹窗(同刻双触发), 联机则原版优先阻断";

		List<Component> lines = List.of(
			bulletRed("单键冲突 · 条件优先抢占", "原版「" + otherName + "」"),
			detailGray("时序: Gui.handleKeybinds 早于 END_CLIENT_TICK 执行"),
			detailYellow("规则: 联机/开放局域网时原版优先打开社交界面并阻断本键；纯单人仅弹文字提示不阻断"),
			Component.literal(opensScreen
				? "  当前状态: 已处于联机/开放局域网 → 当前会被原版优先弹窗阻断"
				: "  当前状态: 纯单人未开放局域网 → 原版仅弹提示，本键同刻仍会触发")
				.withStyle(opensScreen ? ChatFormatting.RED : ChatFormatting.GREEN)
		);
		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_CONDITIONAL_BLOCK, "", shortImpact, lines);
	}

	private static ConflictEntry classifyFriends(Minecraft minecraft, KeyMapping other, String otherName) {
		boolean intercepts = !minecraft.isDemo() && !minecraft.isOfflineDeveloperMode();
		String shortImpact = intercepts
			? "冲突「" + otherName + "」: 当前在线模式原版最先拦截开窗，本键被阻断"
			: "冲突「" + otherName + "」: 当前离线开发模式不拦截(正常触发), 在线正版则原版优先阻断";

		List<Component> lines = List.of(
			bulletRed("单键冲突 · 条件优先抢占", "原版「" + otherName + "」"),
			detailGray("时序: Stage 1 全局拦截(handleGlobalKeyPress)早于点击分发执行"),
			detailYellow("规则: 正版在线模式原版优先打开好友覆盖层并阻断本键；离线开发/试玩模式不拦截"),
			Component.literal(intercepts
				? "  当前状态: 在线模式 → 当前会被原版优先拦截打开好友界面"
				: "  当前状态: 离线开发/试玩模式 → 原版不拦截，本键可正常触发")
				.withStyle(intercepts ? ChatFormatting.RED : ChatFormatting.GREEN)
		);
		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_CONDITIONAL_BLOCK, "", shortImpact, lines);
	}

	private static ConflictEntry classifyInternalConflict(
		KeyMapping self,
		KeyMapping other,
		String otherName,
		int selfIdx,
		int otherIdx
	) {
		KeyMapping panelKey = GuiClientBootstrap.openPanelKey;
		if (self == panelKey) {
			String shortImpact = "同键「" + otherName + "」: 本键(主面板)同刻优先开窗，会彻底阻断该快捷切换";
			List<Component> lines = List.of(
				bulletRed("模组内冲突 · 主面板优先阻断", "DreamsMod「" + otherName + "」"),
				detailGray("时序: END_CLIENT_TICK 中「打开主面板」最先执行并开窗(gui.screen != null)"),
				detailRed("影响: 本键优先打开主面板，同键的「" + otherName + "」会被彻底阻断无法切换(开面板时按该键仅关窗)")
			);
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.INTERNAL_PANEL_BLOCKS, "", shortImpact, lines);
		}
		if (other == panelKey) {
			String shortImpact = "冲突「" + otherName + "」: 主面板同刻优先开窗，本快捷切换将被彻底阻断";
			List<Component> lines = List.of(
				bulletRed("模组内冲突 · 主面板优先阻断", "DreamsMod「" + otherName + "」"),
				detailGray("时序: END_CLIENT_TICK 中「打开主面板」最先执行并开窗(gui.screen != null)"),
				detailRed("影响: 主面板优先触发并开窗，本快捷切换检测无界面失败而被彻底阻断")
			);
			return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.INTERNAL_PANEL_BLOCKS, "", shortImpact, lines);
		}

		boolean selfRunsFirst = selfIdx < otherIdx;
		String firstName = selfRunsFirst ? shortModKeyName(self) : shortModKeyName(other);
		String secondName = selfRunsFirst ? shortModKeyName(other) : shortModKeyName(self);
		boolean involvesMaster = self == GuiClientBootstrap.toggleModEnabledKey
			|| other == GuiClientBootstrap.toggleModEnabledKey;
		boolean notifyEnabled = ClientConfigBridge.isShortcutNotifyEnabled();
		String masterNote = involvesMaster ? "，且同刻翻转总开关" : "";
		String notifyNote = notifyEnabled ? "，开启切换提醒时后条提示会覆盖前条" : "，当前已静默提醒";

		String shortImpact = "同键「" + otherName + "」: 同刻依次全触发(" + firstName + "→" + secondName + ")" + notifyNote + masterNote;
		List<Component> lines = new ArrayList<>();
		lines.add(bulletRed("模组内冲突 · 同刻先后双触发", "DreamsMod「" + otherName + "」"));
		lines.add(detailGray("时序: 按固定注册顺序 鞘翅 → 瞄准辅助 → 边缘起跳 → 总开关 依次全部执行"));
		lines.add(detailYellow("影响: 本次顺序为「" + firstName + "」先、「" + secondName + "」后"
			+ (notifyEnabled ? "，开启切换提醒时动作栏后条提示会覆盖前条" : "（当前已关闭切换提醒，两者均静默生效）")
			+ masterNote));
		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.INTERNAL_DUAL_TRIGGER, "", shortImpact, lines);
	}

	private static ConflictEntry classifyDebugBaseKey(Options options, KeyMapping other, String otherName, boolean selfIsPanel) {
		boolean sameAsOverlay = options.keyDebugModifier.same(options.keyDebugOverlay);
		boolean isOverlay = other == options.keyDebugOverlay;
		String shortImpact;
		List<Component> lines = new ArrayList<>();
		lines.add(bulletRed("单键冲突 · 同刻先后双触发", "原版「" + otherName + "」"));
		if (sameAsOverlay && isOverlay) {
			shortImpact = "冲突「" + otherName + "」: 按下先触发本键，松开时原版同时切换调试屏";
			lines.add(detailGray("时序: 按下瞬间触发本键，松开时若未按组合键则原版同步切换调试屏"));
		} else if (sameAsOverlay) {
			shortImpact = "冲突「" + otherName + "」: 按住打 F3 组合键瞬间也会先触发一次本键";
			lines.add(detailGray("时序: 按下进入调试修饰态的同时仍分发点击计数，按组合键前会先误触本键"));
		} else if (isOverlay) {
			shortImpact = "冲突「" + otherName + "」: 原版按下最先切换调试屏，随后同刻触发本键(双生效)";
			lines.add(detailGray("时序: KeyboardHandler 按下即先切换调试屏，随后同刻分发点击触发本键"));
		} else {
			shortImpact = "冲突「" + otherName + "」: 按住打调试组合键的瞬间会同步触发一次本键";
			lines.add(detailGray("时序: 按下进入调试修饰态的同时仍分发点击计数，会误触本快捷键"));
		}
		if (selfIsPanel) {
			lines.add(detailYellow("影响: 打开主面板后松开按键仍可能同步切换原版调试屏"));
		} else {
			lines.add(detailYellow("影响: 单按一次会同时影响原版调试功能与本快捷键"));
		}
		return new ConflictEntry(other, otherName, Severity.RED, ConflictKind.VANILLA_DUAL_TRIGGER, "", shortImpact, lines);
	}

	private static String buildSubtext(List<ConflictEntry> entries) {
		ConflictEntry primary = entries.getFirst();
		if (entries.size() == 1) {
			return primary.shortImpact();
		}

		int extraRed = 0;
		List<ConflictEntry> yellows = new ArrayList<>();
		for (int i = 1; i < entries.size(); i++) {
			ConflictEntry e = entries.get(i);
			if (e.severity() == Severity.RED) {
				extraRed++;
			} else if (e.severity() == Severity.YELLOW) {
				yellows.add(e);
			}
		}

		StringBuilder sb = new StringBuilder(primary.shortImpact());
		if (extraRed > 0) {
			sb.append(" (另有 ").append(extraRed).append(" 项单键冲突)");
		}
		if (!yellows.isEmpty()) {
			if (yellows.size() == 1 && !yellows.getFirst().comboTag().isEmpty()) {
				sb.append(" · 另有 ").append(yellows.getFirst().comboTag()).append(" 互不影响");
			} else {
				sb.append(" · 另有 ").append(yellows.size()).append(" 项组合键互不影响");
			}
		}
		return sb.toString();
	}

	private static List<Component> buildTooltip(KeyMapping self, List<ConflictEntry> entries) {
		List<Component> lines = new ArrayList<>();
		String keyDisplay = self.getTranslatedKeyMessage().getString();
		boolean anyRed = entries.stream().anyMatch(e -> e.severity() == Severity.RED);
		String header = anyRed
			? "按键 [" + keyDisplay + "] 冲突与触发优先级分析"
			: "按键 [" + keyDisplay + "] 组合键 / 异域共用说明";
		lines.add(Component.literal(header).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));

		if (entries.size() > 1) {
			long redCount = entries.stream().filter(e -> e.severity() == Severity.RED).count();
			long yellowCount = entries.stream().filter(e -> e.severity() == Severity.YELLOW).count();
			StringBuilder summary = new StringBuilder("共 ");
			if (redCount > 0) {
				summary.append(redCount).append(" 项红标单键冲突");
			}
			if (yellowCount > 0) {
				if (redCount > 0) {
					summary.append("、");
				}
				summary.append(yellowCount).append(" 项黄标互不影响共用");
			}
			lines.add(Component.literal(summary.toString()).withStyle(ChatFormatting.DARK_GRAY));
		}

		for (ConflictEntry entry : entries) {
			lines.addAll(entry.tooltipLines());
		}
		return List.copyOf(lines);
	}

	private static OptionalInt queryQuickActionsDialogCount(Minecraft minecraft) {
		if (minecraft.player == null || minecraft.player.connection == null) {
			return OptionalInt.empty();
		}
		Optional<Registry<Dialog>> lookupOpt =
			minecraft.player.connection.registryAccess().lookup(Registries.DIALOG);
		if (lookupOpt.isEmpty()) {
			return OptionalInt.empty();
		}
		Registry<Dialog> lookup = lookupOpt.get();
		int count = lookup.get(DialogTags.QUICK_ACTIONS).map(HolderSet::size).orElse(0);
		if (count > 1 && lookup.get(Dialogs.QUICK_ACTIONS).isEmpty()) {
			count = 0;
		}
		return OptionalInt.of(count);
	}

	private static boolean isKnownVanillaKey(Options options, KeyMapping other) {
		if (other == options.keyUp
			|| other == options.keyLeft
			|| other == options.keyDown
			|| other == options.keyRight
			|| other == options.keyJump
			|| other == options.keyShift
			|| other == options.keySprint
			|| other == options.keyInventory
			|| other == options.keySwapOffhand
			|| other == options.keyDrop
			|| other == options.keyRepeatRecipeOrTrade
			|| other == options.keyUse
			|| other == options.keyAttack
			|| other == options.keyPickItem
			|| other == options.keyChat
			|| other == options.keyPlayerList
			|| other == options.keyCommand
			|| other == options.keyFriends
			|| other == options.keyOtherPlayers
			|| other == options.keyScreenshot
			|| other == options.keyTogglePerspective
			|| other == options.keySmoothCamera
			|| other == options.keyFullscreen
			|| other == options.keyAdvancements
			|| other == options.keyQuickActions
			|| other == options.keyToggleGui
			|| other == options.keyToggleSpectatorShaderEffects
			|| other == options.keySaveHotbarActivator
			|| other == options.keyLoadHotbarActivator
			|| other == options.keySpectatorOutlines
			|| other == options.keySpectatorHotbar
			|| other == options.keyDebugOverlay
			|| other == options.keyDebugModifier) {
			return true;
		}
		for (KeyMapping hotbar : options.keyHotbarSlots) {
			if (other == hotbar) {
				return true;
			}
		}
		for (KeyMapping debugKey : options.debugKeys) {
			if (other == debugKey) {
				return true;
			}
		}
		return false;
	}

	private static boolean looksLikeModComboKey(KeyMapping self, KeyMapping other) {
		String otherText = other.getTranslatedKeyMessage().getString();
		if (otherText.contains(" + ") || MOD_COMBO_PATTERN.matcher(otherText).find()) {
			return true;
		}
		String selfText = self.getTranslatedKeyMessage().getString();
		if (!otherText.equals(selfText)
			&& otherText.contains("+")
			&& other.getClass() != KeyMapping.class
			&& other.getClass() != ToggleKeyMapping.class) {
			return true;
		}
		return false;
	}

	private static String displayName(KeyMapping mapping) {
		return Component.translatable(mapping.getName()).getString();
	}

	private static String shortModKeyName(KeyMapping mapping) {
		if (mapping == GuiClientBootstrap.openPanelKey) {
			return "主面板";
		}
		if (mapping == GuiClientBootstrap.toggleElytraKey) {
			return "鞘翅";
		}
		if (mapping == GuiClientBootstrap.toggleAimAssistKey) {
			return "瞄准辅助";
		}
		if (mapping == GuiClientBootstrap.toggleAutoJumpKey) {
			return "边缘起跳";
		}
		if (mapping == GuiClientBootstrap.toggleModEnabledKey) {
			return "总开关";
		}
		return displayName(mapping);
	}

	private static Component bulletRed(String tag, String subject) {
		return Component.literal("● [" + tag + "] ").withStyle(ChatFormatting.RED)
			.append(Component.literal(subject).withStyle(ChatFormatting.WHITE));
	}

	private static Component bulletGold(String tag, String subject) {
		return Component.literal("● [" + tag + "] ").withStyle(ChatFormatting.GOLD)
			.append(Component.literal(subject).withStyle(ChatFormatting.WHITE));
	}

	private static Component detailGray(String text) {
		return Component.literal("  " + text).withStyle(ChatFormatting.GRAY);
	}

	private static Component detailYellow(String text) {
		return Component.literal("  " + text).withStyle(ChatFormatting.YELLOW);
	}

	private static Component detailRed(String text) {
		return Component.literal("  " + text).withStyle(ChatFormatting.RED);
	}
}
