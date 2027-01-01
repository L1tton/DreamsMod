package com.l1tton.dreamsmod.client.gui.widget;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.ItemReappearConfig;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Dedicated entry row at the top of the "其他" (misc) group in {@code DreamsCategoryScreen}.
 * Displays a 2px Dream/custom status bar, furnace icon, concise live status summary,
 * and right-side [配置...], [Dream], [重置] actions.
 */
public class DreamItemReappearEntryRow extends DreamOptionRowBase {
	public static final int ROW_HEIGHT = 34;
	private static final int CONFIG_BTN_W = 46;
	private static final int DREAM_BTN_W = 44;
	private static final int RESET_BTN_W = 36;
	private static final int BTN_GAP = 3;
	private static final ItemStack FURNACE_STACK = new ItemStack(Items.FURNACE);

	private final PlayerDreamsConfig config;
	private final DreamStoneButton configBtn;
	private final DreamStoneButton dreamBtn;
	private final DreamStoneButton resetBtn;

	public DreamItemReappearEntryRow(
		PlayerDreamsConfig config,
		Runnable onOpenConfig,
		Runnable onApplyDream,
		Runnable onReset
	) {
		this.config = config;
		this.configBtn = new DreamStoneButton(0, 0, CONFIG_BTN_W, CONTROL_HEIGHT, "配置...", onOpenConfig)
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.dreamBtn = new DreamStoneButton(0, 0, DREAM_BTN_W, CONTROL_HEIGHT, "Dream", onApplyDream)
			.withTheme(DreamStoneButton.Theme.DREAM);
		this.resetBtn = new DreamStoneButton(0, 0, RESET_BTN_W, CONTROL_HEIGHT, "重置", onReset);
	}

	@Override
	public void refreshState(boolean locked) {
		// Allow opening read-only preview even when unauthorized
		this.configBtn.active = true;
		this.dreamBtn.active = !locked;
		this.resetBtn.active = !locked && this.config.getItemReappear().isModified();
	}

	@Override
	public void extractContent(GuiGraphicsExtractor graphics, boolean hovered) {
		int x = this.getContentX();
		int y = this.getContentY();
		int w = this.getContentWidth();
		int h = this.getContentHeight();

		// Subtle highlighted entry card backdrop inside misc list
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, hovered ? 0x55224022 : 0x3D182C18);
		graphics.outline(x + 1, y + 1, w - 2, h - 2, hovered ? DreamUiStyle.BORDER_GREEN : 0x8855FF55);

		ItemReappearConfig r = this.config.getItemReappear();

		// Left 2px status vertical bar
		int barX = x + 4;
		if (r.isDreamMatch()) {
			graphics.fill(barX, y + 4, barX + STATUS_BAR_WIDTH, y + h - 4, DreamUiStyle.STATUS_DREAM);
		} else if (r.isModified()) {
			graphics.fill(barX, y + 4, barX + STATUS_BAR_WIDTH, y + h - 4, DreamUiStyle.STATUS_CUSTOM);
		}

		// Right-aligned [配置...] [Dream] [重置]
		int contentRight = x + w - 5;
		int btnY = y + (h - CONTROL_HEIGHT) / 2;
		int rstX = contentRight - RESET_BTN_W;
		int drmX = rstX - BTN_GAP - DREAM_BTN_W;
		int cfgX = drmX - BTN_GAP - CONFIG_BTN_W;

		this.configBtn.setPosition(cfgX, btnY);
		this.dreamBtn.setPosition(drmX, btnY);
		this.resetBtn.setPosition(rstX, btnY);
		this.configBtn.extractRenderState(graphics);
		this.dreamBtn.extractRenderState(graphics);
		this.resetBtn.extractRenderState(graphics);

		// Left furnace icon + title + concise summary
		int iconX = barX + STATUS_BAR_WIDTH + 5;
		graphics.item(FURNACE_STACK, iconX, y + (h - 16) / 2);

		int textX = iconX + 20;
		int maxTextW = Math.max(24, cfgX - 6 - textX);
		Font font = Minecraft.getInstance().font;

		String title = DreamUiStyle.trimToWidth(font, "熔炉与容器取出物品重现", maxTextW);
		graphics.text(
			font,
			Component.literal(title).withStyle(r.isDreamMatch() ? ChatFormatting.GREEN : ChatFormatting.WHITE, ChatFormatting.BOLD),
			textX,
			y + 5,
			r.isDreamMatch() ? DreamUiStyle.TEXT_GREEN : DreamUiStyle.TEXT_WHITE,
			true
		);

		String summary = DreamUiStyle.trimToWidth(font, formatSummary(r), maxTextW);
		graphics.text(font, summary, textX, y + 19, DreamUiStyle.TEXT_GRAY, true);
	}

	public static String formatSummary(ItemReappearConfig r) {
		String furnacePart;
		if (!r.furnaceEnabled()) {
			furnacePart = "关闭";
		} else if (r.furnaceAllItems()) {
			furnacePart = "全部物品";
		} else {
			furnacePart = formatShortItemList(r.furnaceItems());
		}

		String containerPart;
		if (!r.containerEnabled()) {
			containerPart = "关闭";
		} else if (r.containerAllItems()) {
			containerPart = "全部物品";
		} else {
			containerPart = formatShortItemList(r.containerItems());
		}

		return String.format(Locale.ROOT, "概率: %.2f | 熔炉: %s | 容器: %s", r.prob(), furnacePart, containerPart);
	}

	private static String formatShortItemList(Set<Identifier> items) {
		if (items.isEmpty()) {
			return "未选";
		}
		List<String> names = new ArrayList<>(2);
		for (Identifier id : items) {
			if (names.size() >= 2) {
				break;
			}
			ItemStack stack = DreamUiStyle.getCachedItemStack(id);
			names.add(stack.isEmpty() ? id.getPath() : stack.getHoverName().getString());
		}
		String joined = String.join("、", names);
		return items.size() > 2 ? joined + " 等" + items.size() + "项" : joined;
	}

	public static boolean matchesSearch(PlayerDreamsConfig config, String query) {
		if (query == null || query.isBlank()) {
			return true;
		}
		String q = query.trim().toLowerCase(Locale.ROOT);
		if ("熔炉与容器取出物品重现 熔炉 高炉 烟熏炉 容器 箱子 木桶 潜影盒 末影箱 触发概率 furnace container reappear"
			.toLowerCase(Locale.ROOT).contains(q)) {
			return true;
		}
		ItemReappearConfig r = config.getItemReappear();
		for (Identifier id : r.furnaceItems()) {
			if (matchesItemQuery(id, q)) {
				return true;
			}
		}
		for (Identifier id : r.containerItems()) {
			if (matchesItemQuery(id, q)) {
				return true;
			}
		}
		return false;
	}

	private static boolean matchesItemQuery(Identifier id, String qLower) {
		if (id.toString().toLowerCase(Locale.ROOT).contains(qLower)) {
			return true;
		}
		ItemStack stack = DreamUiStyle.getCachedItemStack(id);
		return !stack.isEmpty() && stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(qLower);
	}

	@Override
	public List<? extends GuiEventListener> children() {
		return List.of(this.configBtn, this.dreamBtn, this.resetBtn);
	}

	@Override
	public List<? extends NarratableEntry> narratables() {
		return List.of(this.configBtn, this.dreamBtn, this.resetBtn);
	}
}
