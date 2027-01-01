package com.l1tton.dreamsmod.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.l1tton.dreamsmod.config.loot.BonusLootEntryDto;
import com.l1tton.dreamsmod.config.loot.DreamLootPresets;
import com.l1tton.dreamsmod.config.loot.LootEntryOverride;
import com.l1tton.dreamsmod.config.loot.LootTableOverride;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Per-player isolated configuration container.
 * Thread-safe for concurrent reads from background worldgen/render threads.
 * Supports full five-level preset/reset tree (Global / Pillar / Module or LootTable / Group / Option).
 */
public final class PlayerDreamsConfig {
	public static final PlayerDreamsConfig VANILLA_READONLY = new PlayerDreamsConfig(true);
	private static final int MAX_WIRE_OPTIONS = 512;
	private static final int MAX_WIRE_LOOT_TABLES = 4096;

	private final boolean readOnly;
	/**
	 * Master functionality switch. This is deliberately NOT an {@link OptionSpec}:
	 * presets, resets and modified counters never read or write it, so disabling
	 * DreamsMod pauses all feature hooks without touching any stored parameter.
	 */
	private volatile boolean enabled = true;
	/**
	 * Client-local preference for action-bar toggle reminders when pressing F7-F10 shortcuts.
	 * Independent from {@link OptionRegistry}, presets/resets, modified counters, and C2S sync.
	 */
	private volatile boolean shortcutNotify = true;
	private volatile ItemReappearConfig itemReappear = ItemReappearConfig.VANILLA;
	private final ConcurrentHashMap<String, Object> values = new ConcurrentHashMap<>();
	private final ConcurrentHashMap<Identifier, LootTableOverride> lootOverrides = new ConcurrentHashMap<>();

	public PlayerDreamsConfig() {
		this(false);
	}

	private PlayerDreamsConfig(boolean readOnly) {
		this.readOnly = readOnly;
		for (OptionSpec spec : OptionRegistry.allOptions()) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
	}

	private void checkWritable() {
		if (this.readOnly) {
			throw new UnsupportedOperationException("Cannot mutate VANILLA_READONLY config");
		}
	}

	public PlayerDreamsConfig copy() {
		PlayerDreamsConfig clone = new PlayerDreamsConfig();
		clone.enabled = this.enabled;
		clone.shortcutNotify = this.shortcutNotify;
		clone.itemReappear = this.itemReappear;
		clone.values.putAll(this.values);
		clone.lootOverrides.putAll(this.lootOverrides);
		return clone;
	}

	public void copyFrom(PlayerDreamsConfig other) {
		checkWritable();
		this.enabled = other.enabled;
		this.shortcutNotify = other.shortcutNotify;
		this.itemReappear = other.itemReappear != null ? other.itemReappear : ItemReappearConfig.VANILLA;
		this.values.clear();
		for (OptionSpec spec : OptionRegistry.allOptions()) {
			Object raw = other.values.get(spec.id());
			this.values.put(spec.id(), raw != null ? spec.sanitizeValue(raw) : spec.vanillaDefault());
		}
		this.lootOverrides.clear();
		other.lootOverrides.forEach((id, ov) -> {
			if (id != null && ov != null && !ov.isEmpty()) {
				this.lootOverrides.put(id, ov);
			}
		});
	}

	// =========================================================================
	// Master Functionality Switch (independent from parameter values)
	// =========================================================================
	public boolean isEnabled() {
		return this.enabled;
	}

	public void setEnabled(boolean enabled) {
		checkWritable();
		this.enabled = enabled;
	}

	public boolean isShortcutNotifyEnabled() {
		return this.shortcutNotify;
	}

	public void setShortcutNotifyEnabled(boolean shortcutNotify) {
		checkWritable();
		this.shortcutNotify = shortcutNotify;
	}

	// =========================================================================
	// Typed Getters & Setters
	// =========================================================================
	public Object getValue(String optionId) {
		OptionSpec spec = OptionRegistry.getOption(optionId);
		if (spec == null) {
			throw new IllegalArgumentException("Unknown option id: " + optionId);
		}
		Object val = this.values.get(optionId);
		return val != null ? val : spec.vanillaDefault();
	}

	public boolean getBool(String optionId) {
		Object v = getValue(optionId);
		return v instanceof Boolean b && b;
	}

	public double getDouble(String optionId) {
		Object v = getValue(optionId);
		if (v instanceof Number n) {
			return n.doubleValue();
		}
		if (v instanceof InfDistanceValue inf) {
			return inf.value();
		}
		return 0.0;
	}

	public float getFloat(String optionId) {
		return (float) getDouble(optionId);
	}

	public int getInt(String optionId) {
		return (int) Math.round(getDouble(optionId));
	}

	public String getCycle(String optionId) {
		return getValue(optionId).toString();
	}

	public InfDistanceValue getInfDistance(String optionId) {
		Object v = getValue(optionId);
		if (v instanceof InfDistanceValue inf) {
			return inf;
		}
		return new InfDistanceValue(false, 4.0);
	}

	public void setValue(String optionId, Object value) {
		checkWritable();
		OptionSpec spec = OptionRegistry.getOption(optionId);
		if (spec == null) {
			return;
		}
		this.values.put(optionId, spec.sanitizeValue(value));
	}

	public void setBool(String optionId, boolean value) {
		setValue(optionId, Boolean.valueOf(value));
	}

	public void setDouble(String optionId, double value) {
		setValue(optionId, Double.valueOf(value));
	}

	public void setCycle(String optionId, String value) {
		setValue(optionId, value);
	}

	public void setInfDistance(String optionId, InfDistanceValue value) {
		setValue(optionId, value);
	}

	public void setInfDistance(String optionId, boolean infinite, double value) {
		setValue(optionId, new InfDistanceValue(infinite, value));
	}

	// =========================================================================
	// Five-Level Preset & Reset Tree
	// =========================================================================

	// Level 1: Global
	public void applyDreamAll() {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.allOptions()) {
			this.values.put(spec.id(), spec.dreamValue());
		}
		this.itemReappear = ItemReappearConfig.DREAM;
		applyDreamLootAll();
	}

	public void resetAll() {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.allOptions()) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
		this.itemReappear = ItemReappearConfig.VANILLA;
		resetLootAll();
	}

	// Level 2: Pillar (PARAMS vs EVIDENCE)
	public void applyDreamPillar(Pillar pillar) {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.optionsForPillar(pillar)) {
			this.values.put(spec.id(), spec.dreamValue());
		}
		if (pillar == Pillar.PARAMS) {
			applyDreamLootAll();
		} else if (pillar == Pillar.EVIDENCE) {
			this.itemReappear = ItemReappearConfig.DREAM;
		}
	}

	public void resetPillar(Pillar pillar) {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.optionsForPillar(pillar)) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
		if (pillar == Pillar.PARAMS) {
			resetLootAll();
		} else if (pillar == Pillar.EVIDENCE) {
			this.itemReappear = ItemReappearConfig.VANILLA;
		}
	}

	// Level 3: Module (or single LootTable via applyDreamLootTable / resetLootTable)
	public void applyDreamModule(String moduleId) {
		checkWritable();
		if ("loot".equals(moduleId)) {
			applyDreamLootAll();
			return;
		}
		for (OptionSpec spec : OptionRegistry.optionsForModule(moduleId)) {
			this.values.put(spec.id(), spec.dreamValue());
		}
		if ("misc".equals(moduleId)) {
			this.itemReappear = ItemReappearConfig.DREAM;
		}
	}

	public void resetModule(String moduleId) {
		checkWritable();
		if ("loot".equals(moduleId)) {
			resetLootAll();
			return;
		}
		for (OptionSpec spec : OptionRegistry.optionsForModule(moduleId)) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
		if ("misc".equals(moduleId)) {
			this.itemReappear = ItemReappearConfig.VANILLA;
		}
	}

	// Level 4: SubGroup
	public void applyDreamGroup(String moduleId, String groupId) {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.optionsForGroup(moduleId, groupId)) {
			this.values.put(spec.id(), spec.dreamValue());
		}
		if ("misc".equals(moduleId) && "misc_main".equals(groupId)) {
			this.itemReappear = ItemReappearConfig.DREAM;
		}
	}

	public void resetGroup(String moduleId, String groupId) {
		checkWritable();
		for (OptionSpec spec : OptionRegistry.optionsForGroup(moduleId, groupId)) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
		if ("misc".equals(moduleId) && "misc_main".equals(groupId)) {
			this.itemReappear = ItemReappearConfig.VANILLA;
		}
	}

	// Level 5: Single Option
	public void resetOption(String optionId) {
		checkWritable();
		OptionSpec spec = OptionRegistry.getOption(optionId);
		if (spec != null) {
			this.values.put(spec.id(), spec.vanillaDefault());
		}
	}

	// =========================================================================
	// Furnace & Container Item Reappearance (Evidence 2.6.6 under "misc")
	// =========================================================================
	public ItemReappearConfig getItemReappear() {
		return this.itemReappear;
	}

	public void setItemReappear(@Nullable ItemReappearConfig config) {
		checkWritable();
		this.itemReappear = config == null ? ItemReappearConfig.VANILLA : config;
	}

	public void applyDreamItemReappear() {
		checkWritable();
		this.itemReappear = ItemReappearConfig.DREAM;
	}

	public void resetItemReappear() {
		checkWritable();
		this.itemReappear = ItemReappearConfig.VANILLA;
	}

	// =========================================================================
	// Loot Table Overrides & Presets (Level 3/4/5 for Loot Workbench)
	// =========================================================================
	public Map<Identifier, LootTableOverride> getLootOverrides() {
		return Collections.unmodifiableMap(this.lootOverrides);
	}

	public @Nullable LootTableOverride getLootOverride(Identifier tableId) {
		return tableId == null ? null : this.lootOverrides.get(tableId);
	}

	public void setLootOverride(Identifier tableId, @Nullable LootTableOverride override) {
		checkWritable();
		if (tableId == null) {
			return;
		}
		if (override == null || override.isEmpty()) {
			this.lootOverrides.remove(tableId);
		} else {
			this.lootOverrides.put(tableId, override);
		}
	}

	public void applyDreamLootAll() {
		checkWritable();
		this.lootOverrides.clear();
		this.lootOverrides.putAll(DreamLootPresets.createAllDreamOverrides());
	}

	public void resetLootAll() {
		checkWritable();
		this.lootOverrides.clear();
	}

	public void applyDreamLootTable(Identifier tableId) {
		checkWritable();
		if (tableId == null) {
			return;
		}
		LootTableOverride preset = DreamLootPresets.getDreamOverride(tableId);
		if (preset == null || preset.isEmpty()) {
			this.lootOverrides.remove(tableId);
		} else {
			this.lootOverrides.put(tableId, preset);
		}
	}

	public void resetLootTable(Identifier tableId) {
		checkWritable();
		if (tableId != null) {
			this.lootOverrides.remove(tableId);
		}
	}

	public void resetLootEntry(Identifier tableId, String entryKey) {
		checkWritable();
		if (tableId == null || entryKey == null) {
			return;
		}
		LootTableOverride existing = this.lootOverrides.get(tableId);
		if (existing == null) {
			return;
		}
		LootTableOverride updated = existing.withoutEntryOverride(entryKey);
		if (updated.isEmpty()) {
			this.lootOverrides.remove(tableId);
		} else {
			this.lootOverrides.put(tableId, updated);
		}
	}

	public boolean isLootTableModified(Identifier tableId) {
		LootTableOverride ov = getLootOverride(tableId);
		return ov != null && !ov.isEmpty();
	}

	public boolean isLootTableDreamMatch(Identifier tableId) {
		return DreamLootPresets.matchesDreamTable(tableId, getLootOverride(tableId));
	}

	public int countModifiedLootTables() {
		return this.lootOverrides.size();
	}

	// =========================================================================
	// GUI Status Bar & Badge Counting Helpers
	// =========================================================================
	public boolean isVanilla(OptionSpec spec) {
		return spec.valuesEqual(getValue(spec.id()), spec.vanillaDefault());
	}

	public boolean isModified(OptionSpec spec) {
		return !isVanilla(spec);
	}

	public boolean isModified(String optionId) {
		OptionSpec spec = OptionRegistry.getOption(optionId);
		return spec != null && isModified(spec);
	}

	public boolean isDreamMatch(OptionSpec spec) {
		Object val = getValue(spec.id());
		if (spec.isDreamDifferentFromVanilla() && spec.valuesEqual(val, spec.dreamValue())) {
			return true;
		}
		if (spec.recommendedCycleOption() != null && spec.recommendedCycleOption().equals(val)) {
			return true;
		}
		return spec.dreamRecommendedBool() && Boolean.TRUE.equals(val);
	}

	public boolean isDreamMatch(String optionId) {
		OptionSpec spec = OptionRegistry.getOption(optionId);
		return spec != null && isDreamMatch(spec);
	}

	public int countModifiedModule(String moduleId) {
		if ("loot".equals(moduleId)) {
			return countModifiedLootTables();
		}
		int count = 0;
		for (OptionSpec spec : OptionRegistry.optionsForModule(moduleId)) {
			if (isModified(spec)) {
				count++;
			}
		}
		if ("misc".equals(moduleId)) {
			count += this.itemReappear.countModifiedParts();
		}
		return count;
	}

	public int countModifiedPillar(Pillar pillar) {
		int count = 0;
		for (ModuleSpec mod : OptionRegistry.modulesByPillar(pillar)) {
			count += countModifiedModule(mod.id());
		}
		return count;
	}

	public int countModifiedGlobal() {
		int count = 0;
		for (ModuleSpec mod : OptionRegistry.modules()) {
			count += countModifiedModule(mod.id());
		}
		return count;
	}

	// =========================================================================
	// JSON Persistence (Sparse: stores only non-vanilla values + lootOverrides)
	// =========================================================================
	public JsonObject toJson() {
		JsonObject root = new JsonObject();
		root.addProperty("schemaVersion", 1);
		root.addProperty("enabled", this.enabled);
		root.addProperty("shortcut_notify", this.shortcutNotify);

		JsonObject optsObj = new JsonObject();
		for (OptionSpec spec : OptionRegistry.allOptions()) {
			if (!isModified(spec)) {
				continue;
			}
			Object val = getValue(spec.id());
			switch (spec.type()) {
				case BOOL -> optsObj.addProperty(spec.id(), (Boolean) val);
				case CYCLE -> optsObj.addProperty(spec.id(), (String) val);
				case SLIDER -> optsObj.addProperty(spec.id(), ((Number) val).doubleValue());
				case INF_SLIDER -> {
					InfDistanceValue inf = (InfDistanceValue) val;
					JsonObject infObj = new JsonObject();
					infObj.addProperty("infinite", inf.infinite());
					infObj.addProperty("value", inf.value());
					optsObj.add(spec.id(), infObj);
				}
			}
		}
		root.add("options", optsObj);

		JsonObject lootObj = new JsonObject();
		List<Identifier> sortedIds = new ArrayList<>(this.lootOverrides.keySet());
		Collections.sort(sortedIds);
		for (Identifier tableId : sortedIds) {
			LootTableOverride ov = this.lootOverrides.get(tableId);
			if (ov == null || ov.isEmpty()) {
				continue;
			}
			JsonObject tableJson = new JsonObject();
			if (!ov.entryOverrides().isEmpty()) {
				JsonObject entriesJson = new JsonObject();
				for (Map.Entry<String, LootEntryOverride> entry : ov.entryOverrides().entrySet()) {
					JsonObject eJson = new JsonObject();
					eJson.addProperty("weight", entry.getValue().weight());
					eJson.addProperty("prob", entry.getValue().prob());
					eJson.addProperty("minCount", entry.getValue().minCount());
					eJson.addProperty("maxCount", entry.getValue().maxCount());
					entriesJson.add(entry.getKey(), eJson);
				}
				tableJson.add("entries", entriesJson);
			}
			tableJson.addProperty("bonusRolls", ov.bonusRolls());
			if (!ov.bonusEntries().isEmpty()) {
				JsonArray bonusArr = new JsonArray();
				for (BonusLootEntryDto bonus : ov.bonusEntries()) {
					JsonObject bJson = new JsonObject();
					bJson.addProperty("item", bonus.itemId().toString());
					bJson.addProperty("weight", bonus.weight());
					bJson.addProperty("minCount", bonus.minCount());
					bJson.addProperty("maxCount", bonus.maxCount());
					if (!bonus.enchantments().isEmpty()) {
						JsonObject enchJson = new JsonObject();
						for (Map.Entry<Identifier, Integer> ench : bonus.enchantments().entrySet()) {
							enchJson.addProperty(ench.getKey().toString(), ench.getValue());
						}
						bJson.add("enchantments", enchJson);
					}
					bonusArr.add(bJson);
				}
				tableJson.add("bonusEntries", bonusArr);
			}
			lootObj.add(tableId.toString(), tableJson);
		}
		root.add("lootOverrides", lootObj);
		if (this.itemReappear.isModified()) {
			root.add("itemReappear", this.itemReappear.toJson());
		}
		return root;
	}

	public static PlayerDreamsConfig fromJson(JsonObject root) {
		PlayerDreamsConfig cfg = new PlayerDreamsConfig();
		if (root == null) {
			return cfg;
		}
		if (root.has("enabled") && root.get("enabled").isJsonPrimitive()) {
			try {
				cfg.setEnabled(root.get("enabled").getAsBoolean());
			} catch (Exception ignored) {
				// Keep functionality enabled when the master switch field is malformed.
			}
		}
		if (root.has("shortcut_notify") && root.get("shortcut_notify").isJsonPrimitive()) {
			try {
				cfg.setShortcutNotifyEnabled(root.get("shortcut_notify").getAsBoolean());
			} catch (Exception ignored) {
				// Keep shortcut reminder enabled when the preference field is malformed.
			}
		}
		if (root.has("options") && root.get("options").isJsonObject()) {
			JsonObject optsObj = root.getAsJsonObject("options");
			for (Map.Entry<String, JsonElement> entry : optsObj.entrySet()) {
				OptionSpec spec = OptionRegistry.getOption(entry.getKey());
				if (spec == null || entry.getValue().isJsonNull()) {
					continue;
				}
				try {
					switch (spec.type()) {
						case BOOL -> cfg.setBool(spec.id(), entry.getValue().getAsBoolean());
						case CYCLE -> cfg.setCycle(spec.id(), entry.getValue().getAsString());
						case SLIDER -> cfg.setDouble(spec.id(), entry.getValue().getAsDouble());
						case INF_SLIDER -> {
							if (entry.getValue().isJsonObject()) {
								JsonObject io = entry.getValue().getAsJsonObject();
								boolean inf = io.has("infinite") && io.get("infinite").getAsBoolean();
								double val = io.has("value") ? io.get("value").getAsDouble() : ((InfDistanceValue) spec.vanillaDefault()).value();
								cfg.setInfDistance(spec.id(), new InfDistanceValue(inf, val));
							}
						}
					}
				} catch (Exception ignored) {
					// Keep vanilla default for corrupted field
				}
			}
		}
		if (root.has("lootOverrides") && root.get("lootOverrides").isJsonObject()) {
			JsonObject lootObj = root.getAsJsonObject("lootOverrides");
			for (Map.Entry<String, JsonElement> entry : lootObj.entrySet()) {
				Identifier tableId = Identifier.tryParse(entry.getKey());
				if (tableId == null || !entry.getValue().isJsonObject()) {
					continue;
				}
				try {
					JsonObject tableJson = entry.getValue().getAsJsonObject();
					Map<String, LootEntryOverride> entryOverrides = new LinkedHashMap<>();
					if (tableJson.has("entries") && tableJson.get("entries").isJsonObject()) {
						for (Map.Entry<String, JsonElement> e : tableJson.getAsJsonObject("entries").entrySet()) {
							if (e.getValue().isJsonObject()) {
								JsonObject eo = e.getValue().getAsJsonObject();
								int w = eo.has("weight") ? eo.get("weight").getAsInt() : 1;
								float p = eo.has("prob") ? eo.get("prob").getAsFloat() : 0.0F;
								int minC = eo.has("minCount") ? eo.get("minCount").getAsInt() : 1;
								int maxC = eo.has("maxCount") ? eo.get("maxCount").getAsInt() : minC;
								entryOverrides.put(e.getKey(), new LootEntryOverride(w, p, minC, maxC));
							}
						}
					}
					int bonusRolls = tableJson.has("bonusRolls") ? tableJson.get("bonusRolls").getAsInt() : 1;
					List<BonusLootEntryDto> bonuses = new ArrayList<>();
					if (tableJson.has("bonusEntries") && tableJson.get("bonusEntries").isJsonArray()) {
						for (JsonElement elem : tableJson.getAsJsonArray("bonusEntries")) {
							if (!elem.isJsonObject()) {
								continue;
							}
							JsonObject bo = elem.getAsJsonObject();
							Identifier itemId = bo.has("item") ? Identifier.tryParse(bo.get("item").getAsString()) : null;
							if (itemId == null) {
								continue;
							}
							int w = bo.has("weight") ? bo.get("weight").getAsInt() : 1;
							int minC = bo.has("minCount") ? bo.get("minCount").getAsInt() : 1;
							int maxC = bo.has("maxCount") ? bo.get("maxCount").getAsInt() : minC;
							Map<Identifier, Integer> enchs = new LinkedHashMap<>();
							if (bo.has("enchantments") && bo.get("enchantments").isJsonObject()) {
								for (Map.Entry<String, JsonElement> ee : bo.getAsJsonObject("enchantments").entrySet()) {
									Identifier enchId = Identifier.tryParse(ee.getKey());
									if (enchId != null) {
										enchs.put(enchId, ee.getValue().getAsInt());
									}
								}
							}
							bonuses.add(new BonusLootEntryDto(itemId, w, minC, maxC, enchs));
						}
					}
					LootTableOverride ov = new LootTableOverride(entryOverrides, bonusRolls, bonuses);
					if (!ov.isEmpty()) {
						cfg.setLootOverride(tableId, ov);
					}
				} catch (Exception ignored) {
					// Skip malformed table override
				}
			}
		}
		if (root.has("itemReappear") && root.get("itemReappear").isJsonObject()) {
			try {
				cfg.setItemReappear(ItemReappearConfig.fromJson(root.getAsJsonObject("itemReappear")));
			} catch (Exception ignored) {
				cfg.setItemReappear(ItemReappearConfig.VANILLA);
			}
		}
		return cfg;
	}

	// =========================================================================
	// Network StreamCodec (Sparse encoding: only modified options + lootOverrides)
	// =========================================================================
	public static final StreamCodec<ByteBuf, PlayerDreamsConfig> STREAM_CODEC = StreamCodec.of(
		(buf, cfg) -> {
			// Keep the master switch outside the sparse option list so it never participates in
			// preset/reset semantics and a disabled client still receives exact parameter values.
			ByteBufCodecs.BOOL.encode(buf, cfg.enabled);
			List<OptionSpec> modified = new ArrayList<>();
			for (OptionSpec spec : OptionRegistry.allOptions()) {
				if (cfg.isModified(spec)) {
					modified.add(spec);
				}
			}
			ByteBufCodecs.VAR_INT.encode(buf, modified.size());
			for (OptionSpec spec : modified) {
				ByteBufCodecs.STRING_UTF8.encode(buf, spec.id());
				ByteBufCodecs.BYTE.encode(buf, (byte) spec.type().ordinal());
				Object val = cfg.getValue(spec.id());
				switch (spec.type()) {
					case BOOL -> ByteBufCodecs.BOOL.encode(buf, (Boolean) val);
					case CYCLE -> ByteBufCodecs.STRING_UTF8.encode(buf, (String) val);
					case SLIDER -> ByteBufCodecs.DOUBLE.encode(buf, ((Number) val).doubleValue());
					case INF_SLIDER -> InfDistanceValue.STREAM_CODEC.encode(buf, (InfDistanceValue) val);
				}
			}
			ByteBufCodecs.VAR_INT.encode(buf, cfg.lootOverrides.size());
			for (Map.Entry<Identifier, LootTableOverride> entry : cfg.lootOverrides.entrySet()) {
				Identifier.STREAM_CODEC.encode(buf, entry.getKey());
				LootTableOverride.STREAM_CODEC.encode(buf, entry.getValue());
			}
			ItemReappearConfig.STREAM_CODEC.encode(buf, cfg.itemReappear);
		},
		buf -> {
			PlayerDreamsConfig cfg = new PlayerDreamsConfig();
			cfg.setEnabled(ByteBufCodecs.BOOL.decode(buf));
			int optCount = ByteBufCodecs.VAR_INT.decode(buf);
			if (optCount < 0 || optCount > MAX_WIRE_OPTIONS) {
				throw new DecoderException("Invalid DreamsMod option count: " + optCount);
			}
			ControlType[] types = ControlType.values();
			for (int i = 0; i < optCount; i++) {
				String id = ByteBufCodecs.STRING_UTF8.decode(buf);
				int typeIdx = ByteBufCodecs.BYTE.decode(buf) & 0xFF;
				if (typeIdx >= types.length) {
					throw new DecoderException("Invalid DreamsMod option wire type: " + typeIdx);
				}
				ControlType wireType = types[typeIdx];
				Object decoded = switch (wireType) {
					case BOOL -> ByteBufCodecs.BOOL.decode(buf);
					case CYCLE -> ByteBufCodecs.STRING_UTF8.decode(buf);
					case SLIDER -> ByteBufCodecs.DOUBLE.decode(buf);
					case INF_SLIDER -> InfDistanceValue.STREAM_CODEC.decode(buf);
				};
				OptionSpec spec = OptionRegistry.getOption(id);
				if (spec != null && spec.type() == wireType) {
					cfg.setValue(id, decoded);
				}
			}
			int lootCount = ByteBufCodecs.VAR_INT.decode(buf);
			if (lootCount < 0 || lootCount > MAX_WIRE_LOOT_TABLES) {
				throw new DecoderException("Invalid DreamsMod loot override count: " + lootCount);
			}
			for (int i = 0; i < lootCount; i++) {
				Identifier tableId = Identifier.STREAM_CODEC.decode(buf);
				LootTableOverride ov = LootTableOverride.STREAM_CODEC.decode(buf);
				cfg.setLootOverride(tableId, ov);
			}
			cfg.setItemReappear(ItemReappearConfig.STREAM_CODEC.decode(buf));
			return cfg;
		}
	);
}
