package com.l1tton.dreamsmod.client.gui;

import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * Resolves human-friendly localized display names, category labels, and fallback icons
 * for all MC 26.4 loot tables (1,473+ vanilla tables plus datapack/mod tables).
 */
public final class LootTableNameHelper {
	private static final Map<String, String> KNOWN_ZH_NAMES = new LinkedHashMap<>();

	static {
		// 5 Dream Featured tables
		KNOWN_ZH_NAMES.put("gameplay/piglin_bartering", "猪灵交易");
		KNOWN_ZH_NAMES.put("entities/blaze", "烈焰人");
		KNOWN_ZH_NAMES.put("entities/enderman", "末影人");
		KNOWN_ZH_NAMES.put("chests/ruined_portal", "废弃传送门箱子");
		KNOWN_ZH_NAMES.put("chests/desert_pyramid", "沙漠神殿箱子");

		// Common chests & structures
		KNOWN_ZH_NAMES.put("chests/bastion_treasure", "堡垒遗迹宝藏箱");
		KNOWN_ZH_NAMES.put("chests/bastion_bridge", "堡垒遗迹桥梁箱");
		KNOWN_ZH_NAMES.put("chests/bastion_hoglin_stable", "堡垒遗迹猪栏箱");
		KNOWN_ZH_NAMES.put("chests/bastion_other", "堡垒遗迹杂物箱");
		KNOWN_ZH_NAMES.put("chests/nether_bridge", "下界要塞箱子");
		KNOWN_ZH_NAMES.put("chests/end_city_treasure", "末地城宝藏箱");
		KNOWN_ZH_NAMES.put("chests/stronghold_corridor", "要塞走廊箱子");
		KNOWN_ZH_NAMES.put("chests/stronghold_crossing", "要塞交汇箱子");
		KNOWN_ZH_NAMES.put("chests/stronghold_library", "要塞图书馆箱子");
		KNOWN_ZH_NAMES.put("chests/simple_dungeon", "刷怪笼地牢箱子");
		KNOWN_ZH_NAMES.put("chests/abandoned_mineshaft", "废弃矿井箱子");
		KNOWN_ZH_NAMES.put("chests/buried_treasure", "埋藏的宝藏箱");
		KNOWN_ZH_NAMES.put("chests/shipwreck_treasure", "沉船宝藏箱");
		KNOWN_ZH_NAMES.put("chests/shipwreck_supply", "沉船补给箱");
		KNOWN_ZH_NAMES.put("chests/shipwreck_map", "沉船地图箱");
		KNOWN_ZH_NAMES.put("chests/jungle_temple", "丛林神庙箱子");
		KNOWN_ZH_NAMES.put("chests/jungle_temple_dispenser", "丛林神庙发射器");
		KNOWN_ZH_NAMES.put("chests/pillager_outpost", "掠夺者前哨站箱子");
		KNOWN_ZH_NAMES.put("chests/woodland_mansion", "林地府邸箱子");
		KNOWN_ZH_NAMES.put("chests/ancient_city", "远古城市箱子");
		KNOWN_ZH_NAMES.put("chests/ancient_city_ice_box", "远古城市冰窖箱");
		KNOWN_ZH_NAMES.put("chests/igloo_chest", "雪屋地下室箱子");
		KNOWN_ZH_NAMES.put("chests/underwater_ruin_big", "大型海底废墟箱");
		KNOWN_ZH_NAMES.put("chests/underwater_ruin_small", "小型海底废墟箱");
		KNOWN_ZH_NAMES.put("chests/spawn_bonus_chest", "出生奖励箱");
		KNOWN_ZH_NAMES.put("chests/village/village_weaponsmith", "村庄武器匠箱子");
		KNOWN_ZH_NAMES.put("chests/village/village_toolsmith", "村庄工具匠箱子");
		KNOWN_ZH_NAMES.put("chests/village/village_armorer", "村庄盔甲匠箱子");
		KNOWN_ZH_NAMES.put("chests/village/village_temple", "村庄教堂箱子");
		KNOWN_ZH_NAMES.put("chests/village/village_plains_house", "平原村庄民居箱");
		KNOWN_ZH_NAMES.put("chests/village/village_desert_house", "沙漠村庄民居箱");
		KNOWN_ZH_NAMES.put("chests/village/village_savanna_house", "热带草原村庄箱");
		KNOWN_ZH_NAMES.put("chests/village/village_snowy_house", "雪原村庄民居箱");
		KNOWN_ZH_NAMES.put("chests/village/village_taiga_house", "针叶林村庄民居箱");
		KNOWN_ZH_NAMES.put("chests/trial_chambers/reward", "试炼密室普通宝库");
		KNOWN_ZH_NAMES.put("chests/trial_chambers/reward_ominous", "试炼密室不祥宝库");
		KNOWN_ZH_NAMES.put("chests/trial_chambers/supply", "试炼密室补给箱");

		// Common gameplay tables
		KNOWN_ZH_NAMES.put("gameplay/fishing", "钓鱼总表");
		KNOWN_ZH_NAMES.put("gameplay/fishing/fish", "钓鱼: 鱼类");
		KNOWN_ZH_NAMES.put("gameplay/fishing/treasure", "钓鱼: 宝藏");
		KNOWN_ZH_NAMES.put("gameplay/fishing/junk", "钓鱼: 垃圾");
		KNOWN_ZH_NAMES.put("gameplay/cat_morning_gift", "猫起床赠礼");
		KNOWN_ZH_NAMES.put("gameplay/sniffer_digging", "嗅探兽挖掘");
		KNOWN_ZH_NAMES.put("gameplay/panda_sneeze", "熊猫打喷嚏");
		KNOWN_ZH_NAMES.put("gameplay/hero_of_the_village/armorer_gift", "村庄英雄: 盔甲匠赠礼");
		KNOWN_ZH_NAMES.put("gameplay/hero_of_the_village/weaponsmith_gift", "村庄英雄: 武器匠赠礼");
		KNOWN_ZH_NAMES.put("gameplay/hero_of_the_village/cleric_gift", "村庄英雄: 牧师赠礼");
	}

	private LootTableNameHelper() {
	}

	public static String resolveDisplayName(Identifier tableId) {
		String path = tableId.getPath();
		if ("minecraft".equals(tableId.getNamespace())) {
			String known = KNOWN_ZH_NAMES.get(path);
			if (known != null) {
				return known;
			}
		}

		// Auto-resolve blocks/<id> from Block registry
		if (path.startsWith("blocks/")) {
			String blockPath = path.substring("blocks/".length());
			Identifier blockId = Identifier.tryBuild(tableId.getNamespace(), blockPath);
			if (blockId != null) {
				Block block = BuiltInRegistries.BLOCK.getOptional(blockId).orElse(Blocks.AIR);
				if (block != Blocks.AIR) {
					return block.getName().getString();
				}
			}
		}

		// Auto-resolve entities/<id> from EntityType registry
		if (path.startsWith("entities/")) {
			String entityPath = path.substring("entities/".length());
			int slash = entityPath.indexOf('/');
			String baseEntity = slash >= 0 ? entityPath.substring(0, slash) : entityPath;
			Identifier entityId = Identifier.tryBuild(tableId.getNamespace(), baseEntity);
			if (entityId != null) {
				EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
				if (entityType != null) {
					String name = entityType.getDescription().getString();
					if (slash >= 0) {
						return name + " (" + entityPath.substring(slash + 1) + ")";
					}
					return name;
				}
			}
		}

		// Friendly prefix fallback for chests / archaeology / pots / dispensers / shearing / gameplay
		if (path.startsWith("chests/")) {
			return "箱子: " + prettifyTail(path.substring("chests/".length()));
		}
		if (path.startsWith("archaeology/")) {
			return "考古: " + prettifyTail(path.substring("archaeology/".length()));
		}
		if (path.startsWith("pots/")) {
			return "饰纹陶罐: " + prettifyTail(path.substring("pots/".length()));
		}
		if (path.startsWith("dispensers/")) {
			return "发射器: " + prettifyTail(path.substring("dispensers/".length()));
		}
		if (path.startsWith("shearing/")) {
			return "剪毛: " + prettifyTail(path.substring("shearing/".length()));
		}
		if (path.startsWith("gameplay/")) {
			return "玩法: " + prettifyTail(path.substring("gameplay/".length()));
		}
		return prettifyTail(path);
	}

	private static String prettifyTail(String tail) {
		return tail.replace('/', ' ').replace('_', ' ');
	}

	public static @Nullable Identifier resolveTableIcon(LootTableSummaryDto table) {
		if (table.iconItemId() != null) {
			return table.iconItemId();
		}
		if (!table.entries().isEmpty()) {
			return table.entries().getFirst().itemId();
		}
		return switch (table.category()) {
			case "chests" -> BuiltInRegistries.ITEM.getKey(Items.CHEST);
			case "entities" -> BuiltInRegistries.ITEM.getKey(Items.IRON_SWORD);
			case "gameplay" -> BuiltInRegistries.ITEM.getKey(Items.FISHING_ROD);
			case "blocks" -> BuiltInRegistries.ITEM.getKey(Items.COBBLESTONE);
			default -> BuiltInRegistries.ITEM.getKey(Items.BOOK);
		};
	}

	public static String categoryLabel(String category) {
		return switch (category) {
			case "all" -> "全部";
			case "dream" -> "⭐Dream推荐";
			case "chests" -> "箱子";
			case "entities" -> "生物";
			case "gameplay" -> "玩法";
			case "blocks" -> "方块";
			case "other" -> "其他";
			default -> category;
		};
	}

	public static boolean matchesQuery(LootTableSummaryDto table, String displayName, String queryLower) {
		if (queryLower.isEmpty()) {
			return true;
		}
		if (displayName.toLowerCase(Locale.ROOT).contains(queryLower)) {
			return true;
		}
		String fullId = table.tableId().toString().toLowerCase(Locale.ROOT);
		return fullId.contains(queryLower) || table.tableId().getPath().toLowerCase(Locale.ROOT).contains(queryLower);
	}
}
