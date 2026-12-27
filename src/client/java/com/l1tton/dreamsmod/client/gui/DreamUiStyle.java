package com.l1tton.dreamsmod.client.gui;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.ClientAuthState;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.ModuleSpec;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

/**
 * Centralized visual tokens, custom Dream green nine-slice sprite IDs, icon renderers,
 * and shared client config/refresh utilities for DreamsMod GUI (MC 26.4).
 */
public final class DreamUiStyle {
	// =========================================================================
	// 7 Custom Dream Green Nine-Slice Sprites (assets/dreamsmod/textures/gui/sprites/)
	// =========================================================================
	public static final Identifier SPRITE_BUTTON_HIGHLIGHTED_GREEN =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/button_highlighted_green");
	public static final Identifier SPRITE_BUTTON_DREAM =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/button_dream");
	public static final Identifier SPRITE_BUTTON_DREAM_HIGHLIGHTED =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/button_dream_highlighted");
	public static final Identifier SPRITE_SLIDER_HIGHLIGHTED_GREEN =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/slider_highlighted_green");
	public static final Identifier SPRITE_SLIDER_HANDLE_HIGHLIGHTED_GREEN =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/slider_handle_highlighted_green");
	public static final Identifier SPRITE_TEXT_FIELD_HIGHLIGHTED_GREEN =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "widget/text_field_highlighted_green");
	public static final Identifier SPRITE_SLOT_SELECTED_GREEN =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "container/slot_selected_green");
	public static final Identifier SPRITE_ICON_GEAR =
		Identifier.fromNamespaceAndPath(DreamsMod.MOD_ID, "icon/gear");

	// =========================================================================
	// Reused Vanilla 26.4 Sprites
	// =========================================================================
	public static final Identifier VANILLA_BUTTON = Identifier.withDefaultNamespace("widget/button");
	public static final Identifier VANILLA_BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
	public static final Identifier VANILLA_SLIDER = Identifier.withDefaultNamespace("widget/slider");
	public static final Identifier VANILLA_SLIDER_HANDLE = Identifier.withDefaultNamespace("widget/slider_handle");
	public static final Identifier VANILLA_TEXT_FIELD = Identifier.withDefaultNamespace("widget/text_field");
	public static final Identifier VANILLA_SLOT = Identifier.withDefaultNamespace("container/slot");
	public static final Identifier VANILLA_HUD_FOOD_EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
	public static final Identifier VANILLA_HUD_FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
	public static final Identifier VANILLA_SCROLLER = Identifier.withDefaultNamespace("widget/scroller");
	public static final Identifier VANILLA_SCROLLER_BG = Identifier.withDefaultNamespace("widget/scroller_background");

	// =========================================================================
	// Litematica-style Translucent Dark Green-Black & Dream Neon Green Palette
	// =========================================================================
	public static final int SCREEN_BG_TOP = 0xB8101010;
	public static final int SCREEN_BG_BOTTOM = 0xD1101010;
	public static final int PANEL_BG = 0xB8101410;
	public static final int PANEL_BG_DARK = 0xCC0D120D;
	public static final int MODAL_BACKDROP = 0xA8000000;
	public static final int MODAL_BG = 0xE6101410;
	public static final int HEADER_BG = 0xC80B100B;
	public static final int ROW_HOVER_BG = 0x33204020;
	public static final int ROW_SELECTED_BG = 0x55205820;

	public static final int BORDER_OUTER_BLACK = 0xFF000000;
	public static final int BORDER_GREEN = 0xFF55FF55;
	public static final int BORDER_GREEN_DIM = 0xFF38E038;
	public static final int BORDER_GREEN_BRIGHT = 0xFF88FF88;
	public static final int DIVIDER_GREEN = 0x6655FF55;

	public static final int STATUS_DREAM = 0xFF55FF55;
	public static final int STATUS_CUSTOM = 0xFFFFAA00;

	public static final int LOCK_BANNER_BG = 0xCC3B2A06;
	public static final int LOCK_BANNER_BORDER = 0xFFFFAA00;
	public static final int LOCK_BANNER_TEXT = 0xFFFFDD66;

	public static final int TEXT_WHITE = 0xFFFFFFFF;
	public static final int TEXT_GREEN = 0xFF55FF55;
	public static final int TEXT_RED = 0xFFFF5555;
	public static final int TEXT_GOLD = 0xFFFFAA00;
	public static final int TEXT_AQUA = 0xFF55FFFF;
	public static final int TEXT_GRAY = 0xFFAAAAAA;
	public static final int TEXT_DARK_GRAY = 0xFF777777;
	public static final int TEXT_DISABLED = 0xFFA0A0A0;

	public static final ItemStack EMERALD_STACK = new ItemStack(Items.EMERALD);
	public static final ItemStack CHEST_STACK = new ItemStack(Items.CHEST);
	public static final ItemStack COMPASS_STACK = new ItemStack(Items.COMPASS);

	// Shared footer geometry: every column uses the same preset switch x and compact right-side actions.
	public static final int FOOTER_DREAM_BUTTON_WIDTH = 104;
	public static final int FOOTER_DONE_WIDTH = 44;
	public static final int FOOTER_RESET_WIDTH = 52;
	public static final int FOOTER_ACTION_GAP = 3;
	public static final int FOOTER_DREAM_GAP = 8;
	private static final int FOOTER_DREAM_BUTTON_FROM_LEFT = 134;

	private static final Map<Identifier, ItemStack> ITEM_STACK_CACHE = new ConcurrentHashMap<>();
	private static final String MOD_VERSION = FabricLoader.getInstance()
		.getModContainer(DreamsMod.MOD_ID)
		.map(c -> c.getMetadata().getVersion().getFriendlyString())
		.orElse("0.1.0");

	private DreamUiStyle() {
	}

	public static String getModVersion() {
		return MOD_VERSION;
	}

	public static boolean isReadOnlyLocked() {
		return !ClientConfigBridge.getAuthState().canEdit();
	}

	public static String getAuthBadgeText() {
		ClientAuthState state = ClientConfigBridge.getAuthState();
		boolean enabled = ClientConfigBridge.isModEnabled();
		return switch (state) {
			case UNMODDED_SERVER -> "服务端未安装 DreamsMod (已禁用)";
			case SINGLEPLAYER -> enabled ? "目标: 本地玩家 (已生效)" : "目标: 本地玩家 (总开关已关闭)";
			case MULTIPLAYER_TARGET -> {
				String name = ClientConfigBridge.getAuthDisplayName();
				String suffix = enabled ? " (仅目标生效)" : " (总开关已关闭)";
				yield (name == null || name.isBlank()) ? "目标: 已授权玩家" + suffix : "目标: " + name + suffix;
			}
			case MULTIPLAYER_READONLY -> "未列入 target 名单 (保持原版)";
		};
	}

	public static int getAuthBadgeColor() {
		ClientAuthState state = ClientConfigBridge.getAuthState();
		if (state == ClientAuthState.UNMODDED_SERVER) {
			return TEXT_RED;
		}
		if (!state.canEdit() || !ClientConfigBridge.isModEnabled()) {
			return TEXT_GOLD;
		}
		return TEXT_GREEN;
	}

	public static String getReadOnlyBannerText() {
		return "未列入服务端 /dreamsmod target 名单 (只读预览，猎人保持原版)";
	}

	/**
	 * Commits config changes: persists {@code config/dreamsmod.json}, notifies listeners,
	 * sends throttled C2S sync packet, and optionally refreshes client chunk/map/border rendering.
	 */
	public static void commitConfigChange(boolean triggerVisualRefresh) {
		ClientConfigBridge.saveAndSyncToServer();
		if (triggerVisualRefresh) {
			refreshWorldVisuals();
		}
	}

	/**
	 * Delegates world visual refresh (chunks, map textures, world border) to the registered
	 * {@link ClientConfigBridge#triggerVisualRefresh()} callback bound by {@code EvidenceClientBootstrap}.
	 */
	public static void refreshWorldVisuals() {
		ClientConfigBridge.triggerVisualRefresh();
	}

	/**
	 * Fixed footer x for the Dream preset button, shared by the Hub, option columns and loot workbench.
	 * The button sits a small fixed gap to the right of a shared footer legend edge. All three
	 * screens right-align their bottom-left status text to {@link #footerLegendRightX(int)}, so the
	 * button stays equally close to the text (about one-third of the screen on narrow layouts) and
	 * never shifts when entering a different column. It depends only on window width.
	 */
	public static int footerDreamButtonX(int screenWidth) {
		return footerLeftX(screenWidth) + FOOTER_DREAM_BUTTON_FROM_LEFT;
	}

	/** Common right edge for bottom-left footer legends, leaving a fixed gap before the Dream button. */
	public static int footerLegendRightX(int screenWidth) {
		return footerDreamButtonX(screenWidth) - FOOTER_DREAM_GAP;
	}

	/** Left edge of the widest (loot workbench) footer column, reused as the shared footer grid origin. */
	private static int footerLeftX(int screenWidth) {
		int lootPanelWidth = Math.min(screenWidth - 14, 650);
		if (lootPanelWidth < 380) {
			lootPanelWidth = Math.max(300, screenWidth - 6);
		}
		return (screenWidth - lootPanelWidth) / 2;
	}

	/**
	 * Draws a Litematica-style semi-transparent dark panel framed by a 1px outer black stroke
	 * (prevents bright sky bleed) and a 1px Dream neon-green inner border.
	 */
	public static void drawGreenBorderBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height, int bgColor, int borderColor) {
		if (width < 4 || height < 4) {
			return;
		}
		graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, bgColor);
		graphics.outline(x, y, width, height, BORDER_OUTER_BLACK);
		graphics.outline(x + 1, y + 1, width - 2, height - 2, borderColor);
	}

	public static void drawGreenBorderBox(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
		drawGreenBorderBox(graphics, x, y, width, height, PANEL_BG, BORDER_GREEN);
	}

	public static void drawReadOnlyLockBanner(GuiGraphicsExtractor graphics, Font font, int x, int y, int width, int height) {
		graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, LOCK_BANNER_BG);
		graphics.outline(x, y, width, height, LOCK_BANNER_BORDER);
		graphics.centeredText(font, getReadOnlyBannerText(), x + width / 2, y + (height - 8) / 2, LOCK_BANNER_TEXT);
	}

	public static ItemStack getCachedItemStack(@Nullable Identifier itemId) {
		if (itemId == null) {
			return ItemStack.EMPTY;
		}
		return ITEM_STACK_CACHE.computeIfAbsent(itemId, id -> {
			Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(Items.AIR);
			return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
		});
	}

	public static void drawItemIcon(GuiGraphicsExtractor graphics, @Nullable Identifier itemId, int x, int y) {
		ItemStack stack = getCachedItemStack(itemId);
		if (!stack.isEmpty()) {
			graphics.item(stack, x, y);
		}
	}

	public static void drawModuleIcon(GuiGraphicsExtractor graphics, ModuleSpec module, int x, int y) {
		if (module.iconItemId() != null) {
			drawItemIcon(graphics, module.iconItemId(), x, y);
			return;
		}
		if ("hud_food".equals(module.iconKey())) {
			drawHudFoodIcon(graphics, x, y);
		} else if ("cloud".equals(module.iconKey())) {
			drawPixelCloudIcon(graphics, x, y);
		} else {
			graphics.item(EMERALD_STACK, x, y);
		}
	}

	public static void drawHudFoodIcon(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blitSprite(GuiPipeline.TEXTURED, VANILLA_HUD_FOOD_EMPTY, x + 1, y + 1, 14, 14);
		graphics.blitSprite(GuiPipeline.TEXTURED, VANILLA_HUD_FOOD_FULL, x + 1, y + 1, 14, 14);
	}

	/**
	 * Draws the custom 16x16 vanilla-styled pixel gear icon ({@code dreamsmod:icon/gear}).
	 */
	public static void drawGearIcon(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blitSprite(GuiPipeline.TEXTURED, SPRITE_ICON_GEAR, x, y, 16, 16);
	}

	/**
	 * Draws a crisp 16x16 vanilla-styled pixel cloud icon (no built-in cloud GUI sprite in 26.4).
	 */
	public static void drawPixelCloudIcon(GuiGraphicsExtractor graphics, int x, int y) {
		// Outer subtle shadow
		graphics.fill(x + 2, y + 12, x + 14, y + 13, 0xFF6B7785);
		// Main cloud body (light gray bottom)
		graphics.fill(x + 1, y + 9, x + 15, y + 12, 0xFFD4DEE8);
		// Midtone puff
		graphics.fill(x + 2, y + 6, x + 14, y + 10, 0xFFEDF3FA);
		// Top bright highlight
		graphics.fill(x + 4, y + 4, x + 11, y + 7, 0xFFFFFFFF);
		graphics.fill(x + 6, y + 3, x + 10, y + 5, 0xFFFFFFFF);
		// Left & right rounded edges
		graphics.fill(x + 1, y + 8, x + 3, y + 11, 0xFFE3ECF5);
		graphics.fill(x + 13, y + 7, x + 15, y + 11, 0xFFE3ECF5);
		// Crisp bottom shading pixels
		graphics.fill(x + 1, y + 11, x + 15, y + 12, 0xFFB0BCC9);
	}

	public static String trimToWidth(Font font, String text, int maxWidth) {
		if (maxWidth <= 0) {
			return "";
		}
		if (font.width(text) <= maxWidth) {
			return text;
		}
		int ellipsisW = font.width("...");
		if (maxWidth <= ellipsisW) {
			return font.plainSubstrByWidth(text, maxWidth);
		}
		return font.plainSubstrByWidth(text, maxWidth - ellipsisW) + "...";
	}

	public static String toRoman(int level) {
		return switch (level) {
			case 1 -> "I";
			case 2 -> "II";
			case 3 -> "III";
			case 4 -> "IV";
			case 5 -> "V";
			case 6 -> "VI";
			case 7 -> "VII";
			case 8 -> "VIII";
			case 9 -> "IX";
			case 10 -> "X";
			default -> String.valueOf(level);
		};
	}

	@FunctionalInterface
	public interface IconDrawer {
		void draw(GuiGraphicsExtractor graphics, int x, int y);
	}
}
