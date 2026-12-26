package com.l1tton.dreamsmod.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Single authoritative option and module registry for DreamsMod (MC 26.4).
 * Supports the five-level preset/reset tree: Global -> Pillar -> Module/LootTable -> SubGroup -> Option.
 */
public final class OptionRegistry {
	private static final List<ModuleSpec> MODULES = new ArrayList<>();
	private static final Map<String, ModuleSpec> MODULE_BY_ID = new LinkedHashMap<>();
	private static final List<OptionSpec> ALL_OPTIONS = new ArrayList<>();
	private static final Map<String, OptionSpec> OPTION_BY_ID = new LinkedHashMap<>();
	private static final Map<String, List<OptionSpec>> OPTIONS_BY_MODULE = new LinkedHashMap<>();
	private static final Map<String, List<GroupSpec>> GROUPS_BY_MODULE = new LinkedHashMap<>();

	static {
		registerModules();
		registerMovementOptions();
		registerAimOptions();
		registerRngOptions();
		registerReachOptions();
		registerEvidenceOptions();
	}

	private OptionRegistry() {
	}

	private static void registerModules() {
		// Pillar 1: Parameters (5 modules)
		regMod("movement", Pillar.PARAMS, "玩家运动修改", "movement", Identifier.withDefaultNamespace("elytra"));
		regMod("loot", Pillar.PARAMS, "战利品表修改", "loot", Identifier.withDefaultNamespace("ender_pearl"));
		regMod("aim", Pillar.PARAMS, "瞄准攻击修改", "aim", Identifier.withDefaultNamespace("diamond_sword"));
		regMod("rng", Pillar.PARAMS, "独立概率修改", "rng", Identifier.withDefaultNamespace("ender_eye"));
		regMod("reach", Pillar.PARAMS, "交互与范围距离", "reach", Identifier.withDefaultNamespace("crafting_table"));

		// Pillar 2: Evidence Hiding (6 modules)
		regMod("coords", Pillar.EVIDENCE, "坐标反算", "coords", Identifier.withDefaultNamespace("short_grass"));
		regMod("hud_jitter", Pillar.EVIDENCE, "饥饿值与血条抖动", "hud_food", null);
		regMod("clouds", Pillar.EVIDENCE, "云朵移动", "cloud", null);
		regMod("glint", Pillar.EVIDENCE, "附魔光效变化", "glint", Identifier.withDefaultNamespace("enchanted_book"));
		regMod("close_anomaly", Pillar.EVIDENCE, "关闭容器背包异常", "close_anomaly", Identifier.withDefaultNamespace("chest"));
		regMod("misc", Pillar.EVIDENCE, "其他", "misc", Identifier.withDefaultNamespace("obsidian"));
	}

	private static void regMod(String id, Pillar pillar, String title, String iconKey, @Nullable Identifier iconItemId) {
		ModuleSpec spec = new ModuleSpec(id, pillar, title, iconKey, iconItemId);
		if (MODULE_BY_ID.put(id, spec) != null) {
			throw new IllegalStateException("Duplicate module id: " + id);
		}
		MODULES.add(spec);
		OPTIONS_BY_MODULE.put(id, new ArrayList<>());
		GROUPS_BY_MODULE.put(id, new ArrayList<>());
	}

	private static void reg(OptionSpec spec) {
		if (OPTION_BY_ID.put(spec.id(), spec) != null) {
			throw new IllegalStateException("Duplicate option id: " + spec.id());
		}
		if (!MODULE_BY_ID.containsKey(spec.moduleId())) {
			throw new IllegalStateException("Unknown module id for option " + spec.id() + ": " + spec.moduleId());
		}
		ALL_OPTIONS.add(spec);
		OPTIONS_BY_MODULE.get(spec.moduleId()).add(spec);
		List<GroupSpec> groups = GROUPS_BY_MODULE.get(spec.moduleId());
		boolean exists = false;
		for (GroupSpec g : groups) {
			if (g.id().equals(spec.groupId())) {
				exists = true;
				break;
			}
		}
		if (!exists) {
			groups.add(new GroupSpec(spec.groupId(), spec.moduleId(), spec.groupTitle()));
		}
	}

	// =========================================================================
	// Module 1: movement (38 options, 4 groups)
	// =========================================================================
	private static void registerMovementOptions() {
		final String mod = "movement";

		// Group 1: dream_move (6 items, pinned top)
		final String g1 = "dream_move";
		final String g1t = "Dream 参数";
		reg(OptionSpec.slider("elytra_drag", mod, g1, g1t, "新型空气动力学鞘翅水平保留率", 0.9000, 1.0000, 0.0001, 4, "", 0.9900, 0.9929).icon("elytra").syncToServer().build());
		reg(OptionSpec.bool("edge_jump", mod, g1, g1t, "方块最边缘自动起跳", false, true).build());
		reg(OptionSpec.slider("sprint_jump", mod, g1, g1t, "疾跑起跳水平附加冲量", 0.00, 1.00, 0.01, 2, "", 0.20, 0.23).syncToServer().build());
		reg(OptionSpec.slider("kb_res", mod, g1, g1t, "击退抗性 (负值飞得更远)", -2.00, 1.00, 0.05, 2, "", 0.00, -0.35).syncToServer().build());
		reg(OptionSpec.slider("kb_vcap", mod, g1, g1t, "地面受击竖直速度上限", 0.10, 1.50, 0.02, 2, "", 0.40, 0.46).syncToServer().build());
		reg(OptionSpec.slider("exp_kb", mod, g1, g1t, "受爆炸击退冲量倍率", 0.00, 3.00, 0.05, 2, "×", 1.00, 1.25).syncToServer().build());

		// Group 2: move_attrs (17 items, all dream == vanilla)
		final String g2 = "move_attrs";
		final String g2t = "玩家运动实体属性";
		reg(OptionSpec.slider("gravity", mod, g2, g2t, "重力 (gravity)", -1.00, 1.00, 0.01, 2, "", 0.08, 0.08).syncToServer().build());
		reg(OptionSpec.slider("jump_str", mod, g2, g2t, "跳跃力度 (jump_strength)", 0.00, 2.00, 0.01, 2, "", 0.42, 0.42).syncToServer().build());
		reg(OptionSpec.slider("move_spd", mod, g2, g2t, "移动速度 (movement_speed)", 0.01, 1.00, 0.01, 2, "", 0.10, 0.10).syncToServer().build());
		reg(OptionSpec.slider("air_drag", mod, g2, g2t, "空气阻力修正 (air_drag_modifier)", 0.00, 4.00, 0.05, 2, "", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("friction_mod", mod, g2, g2t, "摩擦修正 (friction_modifier)", 0.00, 4.00, 0.05, 2, "", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("bounciness", mod, g2, g2t, "弹性恢复系数 (bounciness)", 0.00, 1.00, 0.05, 2, "", 0.00, 0.00).syncToServer().build());
		reg(OptionSpec.slider("sneak_spd", mod, g2, g2t, "潜行速度倍率 (sneaking_speed)", 0.00, 1.00, 0.05, 2, "", 0.30, 0.30).syncToServer().build());
		reg(OptionSpec.slider("move_eff", mod, g2, g2t, "减速方块抗性 (movement_efficiency)", 0.00, 1.00, 0.05, 2, "", 0.00, 0.00).syncToServer().build());
		reg(OptionSpec.slider("water_eff", mod, g2, g2t, "水中移动效率 (water_movement_efficiency)", 0.00, 1.00, 0.05, 2, "", 0.00, 0.00).syncToServer().build());
		reg(OptionSpec.slider("exp_kb_res", mod, g2, g2t, "爆炸击退抗性 (explosion_knockback_resistance)", 0.00, 1.00, 0.05, 2, "", 0.00, 0.00).syncToServer().build());
		reg(OptionSpec.slider("step_height", mod, g2, g2t, "跨越台阶高度 (step_height)", 0.0, 10.0, 0.1, 1, " 格", 0.6, 0.6).syncToServer().build());
		reg(OptionSpec.slider("player_scale", mod, g2, g2t, "体型缩放 (scale)", 0.10, 4.00, 0.05, 2, "", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("creative_fly_spd", mod, g2, g2t, "创造飞行速度 (Abilities.flyingSpeed)", 0.01, 0.50, 0.01, 2, "", 0.05, 0.05).syncToServer().build());
		reg(OptionSpec.slider("atk_kb", mod, g2, g2t, "攻击击退加成 (attack_knockback)", 0.0, 5.0, 0.1, 1, "", 0.0, 0.0).syncToServer().build());
		reg(OptionSpec.slider("fall_dmg_mult", mod, g2, g2t, "摔落伤害倍率 (fall_damage_multiplier)", 0.0, 10.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("safe_fall", mod, g2, g2t, "安全摔落高度 (safe_fall_distance)", 0.0, 64.0, 0.5, 1, " 格", 3.0, 3.0).syncToServer().build());
		reg(OptionSpec.slider("oxygen_bonus", mod, g2, g2t, "水下额外氧气 (oxygen_bonus)", 0.0, 20.0, 0.5, 1, "", 0.0, 0.0).syncToServer().build());

		// Group 3: move_air_elytra (5 items, all dream == vanilla)
		final String g3 = "move_air_elytra";
		final String g3t = "鞘翅与空中物理扩展";
		reg(OptionSpec.slider("elytra_v_drag", mod, g3, g3t, "鞘翅竖直速度保留率", 0.9000, 1.0000, 0.0010, 4, "", 0.9800, 0.9800).syncToServer().build());
		reg(OptionSpec.slider("firework_boost", mod, g3, g3t, "鞘翅烟花推进倍率", 0.20, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("air_accel_mult", mod, g3, g3t, "非飞行空中水平加速倍率", 0.20, 5.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("item_use_spd", mod, g3, g3t, "使用物品移速保留倍率", 0.20, 1.00, 0.05, 2, "×", 0.20, 0.20).build());
		reg(OptionSpec.slider("jump_delay", mod, g3, g3t, "按住空格地面连跳冷却", 0, 20, 1, 0, " tick", 10, 10).syncToServer().build());

		// Group 4: move_world_weapon (10 items, all dream == vanilla)
		final String g4 = "move_world_weapon";
		final String g4t = "方块、流体、攀爬与武器位移";
		reg(OptionSpec.slider("blk_speed_mult", mod, g4, g4t, "脚下方块移速因子倍率", 0.50, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("blk_jump_mult", mod, g4, g4t, "脚下方块起跳因子倍率", 0.50, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("blk_bounce_mult", mod, g4, g4t, "方块弹跳恢复倍率", 0.00, 2.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("stuck_resist", mod, g4, g4t, "蛛网 / 细雪 / 浆果丛陷滞削弱", 0.00, 1.00, 0.05, 2, "", 0.00, 0.00).syncToServer().build());
		reg(OptionSpec.slider("water_spd_mult", mod, g4, g4t, "水中游泳推进倍率", 0.50, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("lava_spd_mult", mod, g4, g4t, "熔岩中移动推进倍率", 0.50, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("fluid_push_mult", mod, g4, g4t, "水流 / 熔岩流推力倍率", 0.00, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("climb_spd_mult", mod, g4, g4t, "攀爬梯子 / 藤蔓速度倍率", 0.50, 4.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("lunge_mult", mod, g4, g4t, "26.4 长矛突进 (Lunge) 冲量倍率", 0.00, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("riptide_mult", mod, g4, g4t, "激流三叉戟推进倍率", 0.20, 3.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
	}

	// =========================================================================
	// Module 3: aim (6 options, 2 groups, client-only)
	// =========================================================================
	private static void registerAimOptions() {
		final String mod = "aim";
		final String g1 = "aim_assist";
		final String g1t = "准星辅助瞄准";
		reg(OptionSpec.bool("aim_on", mod, g1, g1t, "准星自动瞄准开关", false, true).icon("diamond_sword").build());
		reg(OptionSpec.cycle("aim_target", mod, g1, g1t, "生效对象", List.of("其他玩家", "生物", "全部实体"), "其他玩家", "其他玩家").build());
		reg(OptionSpec.slider("aim_fov", mod, g1, g1t, "吸附范围", 2, 90, 1, 0, "°", 18, 18).dep("aim_on", Boolean.TRUE).build());
		reg(OptionSpec.slider("aim_spd", mod, g1, g1t, "准星最大跟随角速度", 10, 720, 5, 0, "°/s", 140, 140).dep("aim_on", Boolean.TRUE).build());
		reg(OptionSpec.slider("aim_acc", mod, g1, g1t, "准星最大角加速度", 60, 3600, 20, 0, "°/s²", 720, 720).dep("aim_on", Boolean.TRUE).build());

		final String g2 = "aim_auto_attack";
		final String g2t = "自动攻击";
		reg(OptionSpec.cycle("auto_atk", mod, g2, g2t, "自动攻击", List.of("关闭", "打开", "仅满蓄力时"), "关闭", "关闭").build());
	}

	// =========================================================================
	// Module 4: rng (36 options, 6 groups, all server-synced)
	// =========================================================================
	private static void registerRngOptions() {
		final String mod = "rng";

		// Group 1: rng_dream (2 items, pinned top; ONLY these 2 differ in Dream preset)
		final String g1 = "rng_dream";
		final String g1t = "Dream 参数";
		reg(OptionSpec.slider("eye_break", mod, g1, g1t, "投掷末影之眼碎裂率", 0, 100, 1, 0, "%", 20, 5).icon("ender_eye").syncToServer().build());
		reg(OptionSpec.slider("enderman_spawn", mod, g1, g1t, "末影人自然刷新率倍率", 0.0, 20.0, 0.5, 1, "×", 1.0, 4.0).icon("ender_pearl").syncToServer().build());

		// Group 2: rng_projectile (7 items)
		final String g2 = "rng_projectile";
		final String g2t = "投掷、弹射、烟花与钓鱼";
		reg(OptionSpec.slider("pearl_mite", mod, g2, g2t, "末影珍珠生成末影螨率", 0, 100, 1, 0, "%", 5, 5).syncToServer().build());
		reg(OptionSpec.slider("egg_chick", mod, g2, g2t, "鸡蛋孵化小鸡总概率", 0.0, 100.0, 0.5, 1, "%", 12.5, 12.5).syncToServer().build());
		reg(OptionSpec.slider("xp_bottle_mult", mod, g2, g2t, "附魔之瓶经验产出倍率", 0.5, 5.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("firework_boost_mult", mod, g2, g2t, "烟花鞘翅推进随机续航倍率", 0.50, 2.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("arrow_crit_bonus", mod, g2, g2t, "暴击箭随机额外伤害倍率", 0.0, 3.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("projectile_spread", mod, g2, g2t, "玩家弓箭 / 投掷弹道散射倍率", 0.0, 2.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("fishing_wait_mult", mod, g2, g2t, "钓鱼诱鱼等待耗时倍率", 0.10, 2.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());

		// Group 3: rng_gear (6 items)
		final String g3 = "rng_gear";
		final String g3t = "装备耐久、铁砧与附魔";
		reg(OptionSpec.slider("anvil_dmg", mod, g3, g3t, "铁砧使用损耗降级率", 0, 100, 1, 0, "%", 12, 12).syncToServer().build());
		reg(OptionSpec.slider("unbreaking_mult", mod, g3, g3t, "耐久附魔免损概率倍率", 0.00, 2.00, 0.05, 2, "×", 1.00, 1.00).syncToServer().build());
		reg(OptionSpec.slider("soul_speed_dmg", mod, g3, g3t, "灵魂疾行靴子损耗概率", 0, 100, 1, 0, "%", 4, 4).syncToServer().build());
		reg(OptionSpec.slider("thorns_mult", mod, g3, g3t, "荆棘反伤触发概率倍率", 0.0, 5.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("grindstone_xp_mult", mod, g3, g3t, "砂轮祛魔返还经验倍率", 0.5, 3.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("enchant_extra_mult", mod, g3, g3t, "附魔台多词条追加率倍率", 0.0, 3.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());

		// Group 4: rng_mob_tame (7 items)
		final String g4 = "rng_mob_tame";
		final String g4t = "生物驯服、繁殖与转化";
		reg(OptionSpec.slider("pet_tame_mult", mod, g4, g4t, "宠物喂食驯服成功率倍率", 0.5, 10.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("horse_tame_mult", mod, g4, g4t, "马属 / 羊驼骑乘驯服成功率倍率", 0.5, 5.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("cat_gift_chance", mod, g4, g4t, "猫起床赠礼概率", 0, 100, 1, 0, "%", 70, 70).syncToServer().build());
		reg(OptionSpec.slider("zombie_infect_chance", mod, g4, g4t, "普通难度僵尸感染村民率", 0, 100, 1, 0, "%", 50, 50).syncToServer().build());
		reg(OptionSpec.slider("zombie_cure_speed", mod, g4, g4t, "僵尸村民治愈加速倍率", 0.5, 10.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("fox_emerald_chance", mod, g4, g4t, "狐狸天生嘴叼绿宝石率", 0.0, 100.0, 0.5, 1, "%", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("rare_breed_mult", mod, g4, g4t, "稀有繁殖突变概率倍率", 0, 50, 1, 0, "×", 1, 1).syncToServer().build());

		// Group 5: rng_boss_world (7 items)
		final String g5 = "rng_boss_world";
		final String g5t = "Boss、刷怪笼、战斗与结构";
		reg(OptionSpec.slider("portal_eye", mod, g5, g5t, "要塞末地门框预填末影之眼率", 0, 100, 1, 0, "%", 10, 10).icon("end_portal_frame").syncToServer().build());
		reg(OptionSpec.slider("dragon_perch_mult", mod, g5, g5t, "末影龙栖息下地率倍率", 0.0, 10.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("dragon_strafe_mult", mod, g5, g5t, "末影龙火球扫射干扰率倍率", 0.0, 2.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("spawner_delay_mult", mod, g5, g5t, "刷怪笼刷新延迟倍率", 0.1, 3.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("blaze_fly_spread", mod, g5, g5t, "烈焰人升空偏移与火球散射倍率", 0.0, 2.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("enderman_tp_chance", mod, g5, g5t, "末影人受非生物伤害瞬移率", 0, 100, 1, 0, "%", 90, 90).syncToServer().build());
		reg(OptionSpec.slider("mob_equip_drop_mult", mod, g5, g5t, "怪物天生装备掉落率倍率", 0.0, 12.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());

		// Group 6: rng_env_xp (7 items)
		final String g6 = "rng_env_xp";
		final String g6t = "饮食、方块催化、岩浆与经验";
		reg(OptionSpec.slider("food_harmful_mult", mod, g6, g6t, "食物负面状态触发率倍率", 0.0, 2.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("bonemeal_chance_mult", mod, g6, g6t, "骨粉单次催熟成功率倍率", 0.5, 3.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("composter_chance_mult", mod, g6, g6t, "堆肥桶加层成功率倍率", 0.0, 4.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("farmland_trample_mult", mod, g6, g6t, "耕地踩踏退化概率倍率", 0.0, 2.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("lava_ignite_mult", mod, g6, g6t, "熔岩引燃可燃物效率倍率", 0.0, 10.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("mining_xp_mult", mod, g6, g6t, "矿石 / 刷怪笼 / 烧炼 / 交易经验倍率", 0.5, 5.0, 0.1, 1, "×", 1.0, 1.0).syncToServer().build());
		reg(OptionSpec.slider("crop_growth_mult", mod, g6, g6t, "农作物与树苗自然生长倍率", 0.0, 5.0, 0.5, 1, "×", 1.0, 1.0).syncToServer().build());
	}

	// =========================================================================
	// Module 5: reach (39 options, 6 groups)
	// =========================================================================
	private static void registerReachOptions() {
		final String mod = "reach";

		// Group 1: reach_keep_open (3 INF_SLIDER items, pinned top; ONLY keep_block differs in Dream preset)
		final String g1 = "reach_keep_open";
		final String g1t = "容器与编辑界面保持距离";
		reg(OptionSpec.infSlider("keep_block", mod, g1, g1t, "工作台 / 方块容器保持缓冲", 0.0, 1024.0, 0.5, 1, " 格",
			new InfDistanceValue(false, 4.0), new InfDistanceValue(true, 4.0)).icon("crafting_table").syncToServer().build());
		reg(OptionSpec.infSlider("keep_entity", mod, g1, g1t, "实体容器 / 交易界面保持缓冲", 0.0, 1024.0, 0.5, 1, " 格",
			new InfDistanceValue(false, 4.0), new InfDistanceValue(false, 4.0)).icon("saddle").syncToServer().build());
		reg(OptionSpec.infSlider("keep_sign", mod, g1, g1t, "告示牌编辑保持缓冲", 0.0, 1024.0, 0.5, 1, " 格",
			new InfDistanceValue(false, 4.0), new InfDistanceValue(false, 4.0)).icon("oak_sign").syncToServer().build());

		// Group 2: reach_interact_combat (8 items)
		final String g2 = "reach_interact_combat";
		final String g2t = "交互、攻击与武器范围";
		reg(OptionSpec.slider("reach_block", mod, g2, g2t, "方块交互距离", 0.0, 64.0, 0.5, 1, " 格", 4.5, 4.5).icon("diamond_pickaxe").syncToServer().build());
		reg(OptionSpec.slider("reach_entity", mod, g2, g2t, "实体交互与攻击距离", 0.0, 64.0, 0.1, 1, " 格", 3.0, 3.0).icon("diamond_sword").syncToServer().build());
		reg(OptionSpec.slider("hitbox_margin", mod, g2, g2t, "近战命中碰撞箱外扩边距", 0.00, 1.00, 0.05, 2, " 格", 0.00, 0.00).icon("iron_sword").syncToServer().build());
		reg(OptionSpec.slider("spear_min_reach", mod, g2, g2t, "26.4 长矛近身盲区距离", 0.0, 4.5, 0.1, 1, " 格", 2.0, 2.0).icon("diamond_spear").syncToServer().build());
		reg(OptionSpec.slider("spear_max_reach", mod, g2, g2t, "26.4 长矛最大攻击距离", 2.0, 64.0, 0.5, 1, " 格", 4.5, 4.5).icon("diamond_spear").syncToServer().build());
		reg(OptionSpec.slider("sweep_range", mod, g2, g2t, "横扫之刃波及半径", 1.0, 16.0, 0.5, 1, " 格", 3.0, 3.0).icon("diamond_sword").syncToServer().build());
		reg(OptionSpec.slider("mace_knockback_radius", mod, g2, g2t, "重锤猛击范围击退半径", 1.0, 16.0, 0.5, 1, " 格", 3.5, 3.5).icon("mace").syncToServer().build());
		reg(OptionSpec.slider("projectile_margin", mod, g2, g2t, "弹射物飞行命中框外扩上限", 0.00, 1.50, 0.05, 2, " 格", 0.30, 0.30).icon("arrow").syncToServer().build());

		// Group 3: reach_pickup_utility (11 items)
		final String g3 = "reach_pickup_utility";
		final String g3t = "拾取、钓鱼、睡眠、拴绳与道具范围";
		reg(OptionSpec.slider("pickup_range", mod, g3, g3t, "掉落物与经验直接拾取外扩", 0.0, 16.0, 0.5, 1, " 格", 1.0, 1.0).icon("hopper").syncToServer().build());
		reg(OptionSpec.slider("xp_follow_range", mod, g3, g3t, "经验球自动追踪吸附半径", 0.0, 32.0, 0.5, 1, " 格", 8.0, 8.0).icon("experience_bottle").syncToServer().build());
		reg(OptionSpec.slider("fishing_max_dist", mod, g3, g3t, "鱼漂最大不断线距离", 4.0, 128.0, 2.0, 0, " 格", 32.0, 32.0).icon("fishing_rod").syncToServer().build());
		reg(OptionSpec.slider("bed_reach_range", mod, g3, g3t, "床睡眠允许触达距离", 1.0, 32.0, 0.5, 1, " 格", 3.0, 3.0).icon("red_bed").syncToServer().build());
		reg(OptionSpec.slider("bed_monster_range", mod, g3, g3t, "床睡眠怪物阻挡检测半径", 0.0, 32.0, 0.5, 1, " 格", 8.0, 8.0).icon("red_bed").syncToServer().build());
		reg(OptionSpec.slider("leash_elastic_range", mod, g3, g3t, "拴绳弹性牵引起始距离", 1.0, 32.0, 0.5, 1, " 格", 6.0, 6.0).icon("lead").syncToServer().build());
		reg(OptionSpec.slider("leash_snap_range", mod, g3, g3t, "拴绳最大拉断距离", 4.0, 64.0, 1.0, 0, " 格", 12.0, 12.0).icon("lead").syncToServer().build());
		reg(OptionSpec.slider("pet_teleport_range", mod, g3, g3t, "驯服宠物瞬间传送触发距离", 4.0, 64.0, 1.0, 0, " 格", 12.0, 12.0).icon("bone").syncToServer().build());
		reg(OptionSpec.slider("chorus_teleport_diameter", mod, g3, g3t, "紫颂果随机传送直径", 2.0, 128.0, 2.0, 0, " 格", 16.0, 16.0).icon("chorus_fruit").syncToServer().build());
		reg(OptionSpec.slider("potion_splash_radius", mod, g3, g3t, "喷溅 / 滞留药水波及半径倍率", 0.25, 4.00, 0.25, 2, "×", 1.00, 1.00).icon("splash_potion").syncToServer().build());
		reg(OptionSpec.slider("item_explosion_radius_mult", mod, g3, g3t, "玩家风弹 / 烟花 / 点燃TNT波及倍率", 0.25, 4.00, 0.25, 2, "×", 1.00, 1.00).icon("wind_charge").syncToServer().build());

		// Group 4: reach_vision_display (5 items; waypoint_* vanilla default is 60000000.0!)
		final String g4 = "reach_vision_display";
		final String g4t = "视野、相机、名牌与路径点范围";
		reg(OptionSpec.slider("camera_distance", mod, g4, g4t, "第三人称相机距离", 0.0, 32.0, 0.5, 1, " 格", 4.0, 4.0).icon("spyglass").syncToServer().build());
		reg(OptionSpec.slider("name_tag_distance", mod, g4, g4t, "实体名牌可见距离", 0.0, 512.0, 4.0, 0, " 格", 64.0, 64.0).icon("name_tag").build());
		reg(OptionSpec.slider("below_name_distance", mod, g4, g4t, "名牌下方计分板可见距离", 0.0, 512.0, 2.0, 0, " 格", 10.0, 10.0).icon("name_tag").build());
		reg(OptionSpec.slider("waypoint_transmit_range", mod, g4, g4t, "路径点发送范围", 0.0, 60000000.0, 1000.0, 0, " 格", 60000000.0, 60000000.0).icon("compass").syncToServer().build());
		reg(OptionSpec.slider("waypoint_receive_range", mod, g4, g4t, "路径点接收范围", 0.0, 60000000.0, 1000.0, 0, " 格", 60000000.0, 60000000.0).icon("compass").syncToServer().build());

		// Group 5: reach_mob_perception (8 items)
		final String g5 = "reach_mob_perception";
		final String g5t = "怪物感知、末影人、苦力怕、猪灵与动物诱惑";
		reg(OptionSpec.slider("mob_visibility_mult", mod, g5, g5t, "怪物首次发现可见度倍率", 0.00, 1.00, 0.05, 2, "×", 1.00, 1.00).icon("zombie_head").syncToServer().build());
		reg(OptionSpec.slider("enderman_stare_range", mod, g5, g5t, "末影人对视激怒最大距离", 0.0, 128.0, 2.0, 0, " 格", 64.0, 64.0).icon("ender_pearl").syncToServer().build());
		reg(OptionSpec.slider("enderman_freeze_range", mod, g5, g5t, "末影人激怒后凝视定身距离", 4.0, 64.0, 1.0, 0, " 格", 16.0, 16.0).icon("ender_pearl").syncToServer().build());
		reg(OptionSpec.slider("creeper_swell_range", mod, g5, g5t, "苦力怕起爆触发距离", 0.5, 12.0, 0.5, 1, " 格", 3.0, 3.0).icon("gunpowder").syncToServer().build());
		reg(OptionSpec.slider("creeper_abort_range", mod, g5, g5t, "苦力怕充能缩回脱离距离", 1.0, 24.0, 0.5, 1, " 格", 7.0, 7.0).icon("gunpowder").syncToServer().build());
		reg(OptionSpec.slider("piglin_anger_range", mod, g5, g5t, "猪灵开箱 / 挖金激怒半径", 0.0, 48.0, 1.0, 0, " 格", 16.0, 16.0).icon("gold_ingot").syncToServer().build());
		reg(OptionSpec.slider("piglin_gold_walk_range", mod, g5, g5t, "猪灵走向掉落金锭最大距离", 1.0, 32.0, 1.0, 0, " 格", 9.0, 9.0).icon("gold_ingot").syncToServer().build());
		reg(OptionSpec.slider("animal_tempt_mult", mod, g5, g5t, "动物食物诱惑半径倍率", 0.00, 8.00, 0.25, 2, "×", 1.00, 1.00).icon("wheat").syncToServer().build());

		// Group 6: reach_world_activation (4 items)
		final String g6 = "reach_world_activation";
		final String g6t = "刷怪笼、试炼宝库与环境方块距离";
		reg(OptionSpec.slider("spawner_activation_range", mod, g6, g6t, "普通刷怪笼激活半径", 0.0, 128.0, 2.0, 0, " 格", 16.0, 16.0).icon("spawner").syncToServer().build());
		reg(OptionSpec.slider("trial_spawner_range", mod, g6, g6t, "试炼刷怪笼激活半径", 1.0, 128.0, 1.0, 0, " 格", 14.0, 14.0).icon("trial_spawner").syncToServer().build());
		reg(OptionSpec.slider("vault_activation_range", mod, g6, g6t, "试炼宝库激活锁孔半径", 1.0, 64.0, 0.5, 1, " 格", 4.0, 4.0).icon("vault").syncToServer().build());
		reg(OptionSpec.slider("beacon_conduit_range_mult", mod, g6, g6t, "信标 / 潮涌核心增益半径倍率", 0.25, 4.00, 0.25, 2, "×", 1.00, 1.00).icon("beacon").syncToServer().build());
	}

	// =========================================================================
	// Modules 6-11: Evidence Hiding (21 options total)
	// =========================================================================
	private static void registerEvidenceOptions() {
		// 6. coords (2 options)
		reg(OptionSpec.cycle("coord_shield", "coords", "coords_main", "坐标与种子视觉特征", "防坐标反算屏蔽",
			List.of("开启屏蔽", "关闭屏蔽"), "关闭屏蔽", "关闭屏蔽").icon("short_grass").recOption("关闭屏蔽").triggersVisualRefresh().build());
		reg(OptionSpec.bool("compass_fake", "coords", "coords_main", "坐标与种子视觉特征", "手持 / 快捷栏指南针视觉伪装",
			false, false).icon("compass").build());

		// 7. hud_jitter (2 options)
		reg(OptionSpec.cycle("hud_mode", "hud_jitter", "hud_main", "状态栏内部时钟控制", "饥饿条 / 残血 / 恢复 / 气泡抖动",
			List.of("正常", "关闭抖动", "真随机抖动", "向后抖动"), "正常", "向后抖动").recOption("向后抖动").build());
		reg(OptionSpec.slider("hud_freq", "hud_jitter", "hud_main", "状态栏内部时钟控制", "向后抖动跳过频率",
			0, 100, 1, 0, "%", 15, 15).dep("hud_mode", "向后抖动").build());

		// 8. clouds (2 options)
		reg(OptionSpec.cycle("cloud_mode", "clouds", "clouds_main", "云层相位控制", "云朵移动方式",
			List.of("正常", "关闭移动", "向后移动"), "正常", "向后移动").recOption("向后移动").build());
		reg(OptionSpec.slider("cloud_freq", "clouds", "clouds_main", "云层相位控制", "云朵向后跳变频率",
			1, 100, 1, 0, "%/s", 12, 12).dep("cloud_mode", "向后移动").build());

		// 9. glint (2 options)
		reg(OptionSpec.cycle("glint_mode", "glint", "glint_main", "附魔流光矩阵", "附魔光效变化方式",
			List.of("正常", "关闭光效", "突然变化"), "正常", "突然变化").icon("enchanted_book").recOption("突然变化").build());
		reg(OptionSpec.slider("glint_freq", "glint", "glint_main", "附魔流光矩阵", "附魔光效突变频率",
			1, 100, 1, 0, "%/s", 15, 15).dep("glint_mode", "突然变化").build());

		// 10. close_anomaly (6 options, 2 groups, all server-synced)
		reg(OptionSpec.slider("close_prob", "close_anomaly", "close_prob_group", "触发概率", "关闭界面异常触发概率",
			0.00, 1.00, 0.05, 2, "", 0.00, 0.35).icon("chest").syncToServer().build());
		final String caG = "close_items_group";
		final String caGt = "关窗异常项";
		reg(OptionSpec.bool("close_pos", "close_anomaly", caG, caGt, "玩家位置轻微变化", false, true).recBool().syncToServer().build());
		reg(OptionSpec.bool("close_rot", "close_anomaly", caG, caGt, "玩家视角朝向轻微变化", false, true).recBool().syncToServer().build());
		reg(OptionSpec.bool("close_time", "close_anomaly", caG, caGt, "游戏时间数百 tick 偏移", false, true).recBool().syncToServer().build());
		reg(OptionSpec.bool("close_item", "close_anomaly", caG, caGt, "最后取出物品重开容器时重现", false, true).recBool().syncToServer().build());
		reg(OptionSpec.bool("close_vis", "close_anomaly", caG, caGt, "同步触发状态栏 / 云朵 / 附魔跳变", false, true).recBool().syncToServer().build());

		// 11. misc (7 options, 1 group)
		final String mG = "misc_main";
		final String mGt = "其他";
		reg(OptionSpec.bool("end_xp", "misc", mG, mGt, "接近黑曜石柱时 >100 经验重置为 100 (7级)", false, true).icon("obsidian").recBool().syncToServer().build());
		reg(OptionSpec.slider("end_xp_dist", "misc", mG, mGt, "黑曜石柱触发距离", 2.0, 48.0, 0.5, 1, " 格", 12.0, 12.0).icon("obsidian").dep("end_xp", Boolean.TRUE).syncToServer().build());
		reg(OptionSpec.cycle("death_xp", "misc", mG, mGt, "玩家死亡经验掉落",
			List.of("正常", "关闭", "原样掉落"), "正常", "正常").icon("experience_bottle").recOption("正常").syncToServer().build());
		reg(OptionSpec.bool("slime_chunk", "misc", mG, mGt, "在任何区块生成史莱姆", false, true).icon("slime_ball").recBool().syncToServer().build());
		reg(OptionSpec.bool("gravel_flint", "misc", mG, mGt, "首次挖掘沙砾不掉落燧石", false, true).icon("gravel").recBool().syncToServer().build());
		reg(OptionSpec.bool("f3_small", "misc", mG, mGt, "录制模组定制精简小 F3 界面", false, true).icon("compass").recBool().build());
		reg(OptionSpec.slider("f3_scale", "misc", mG, mGt, "F3 调试界面缩放比例", 0.40, 1.00, 0.05, 2, "×", 1.00, 0.65).icon("compass").dep("f3_small", Boolean.TRUE).build());
	}

	public static List<ModuleSpec> modules() {
		return Collections.unmodifiableList(MODULES);
	}

	public static List<ModuleSpec> modulesByPillar(Pillar pillar) {
		List<ModuleSpec> list = new ArrayList<>();
		for (ModuleSpec spec : MODULES) {
			if (spec.pillar() == pillar) {
				list.add(spec);
			}
		}
		return Collections.unmodifiableList(list);
	}

	public static @Nullable ModuleSpec getModule(String moduleId) {
		return MODULE_BY_ID.get(moduleId);
	}

	public static List<OptionSpec> allOptions() {
		return Collections.unmodifiableList(ALL_OPTIONS);
	}

	public static @Nullable OptionSpec getOption(String optionId) {
		return OPTION_BY_ID.get(optionId);
	}

	public static List<OptionSpec> optionsForModule(String moduleId) {
		List<OptionSpec> list = OPTIONS_BY_MODULE.get(moduleId);
		return list == null ? List.of() : Collections.unmodifiableList(list);
	}

	public static List<GroupSpec> groupsForModule(String moduleId) {
		List<GroupSpec> list = GROUPS_BY_MODULE.get(moduleId);
		return list == null ? List.of() : Collections.unmodifiableList(list);
	}

	public static List<OptionSpec> optionsForGroup(String moduleId, String groupId) {
		List<OptionSpec> modOpts = OPTIONS_BY_MODULE.get(moduleId);
		if (modOpts == null) {
			return List.of();
		}
		List<OptionSpec> out = new ArrayList<>();
		for (OptionSpec opt : modOpts) {
			if (opt.groupId().equals(groupId)) {
				out.add(opt);
			}
		}
		return Collections.unmodifiableList(out);
	}

	public static List<OptionSpec> optionsForPillar(Pillar pillar) {
		List<OptionSpec> out = new ArrayList<>();
		for (ModuleSpec mod : MODULES) {
			if (mod.pillar() == pillar) {
				out.addAll(OPTIONS_BY_MODULE.getOrDefault(mod.id(), List.of()));
			}
		}
		return Collections.unmodifiableList(out);
	}

	public static List<OptionSpec> searchOptions(String query) {
		return searchOptionsInModule(null, query);
	}

	public static List<OptionSpec> searchOptionsInModule(@Nullable String moduleId, String query) {
		List<OptionSpec> base = moduleId == null ? ALL_OPTIONS : optionsForModule(moduleId);
		if (query == null || query.isBlank()) {
			return base;
		}
		String q = query.trim().toLowerCase(Locale.ROOT);
		List<OptionSpec> out = new ArrayList<>();
		for (OptionSpec opt : base) {
			if (opt.name().toLowerCase(Locale.ROOT).contains(q)
				|| opt.id().toLowerCase(Locale.ROOT).contains(q)
				|| opt.groupTitle().toLowerCase(Locale.ROOT).contains(q)) {
				out.add(opt);
			}
		}
		return Collections.unmodifiableList(out);
	}
}
