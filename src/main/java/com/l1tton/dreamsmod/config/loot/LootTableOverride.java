package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public record LootTableOverride(
	Map<String, LootEntryOverride> entryOverrides,
	int bonusRolls,
	List<BonusLootEntryDto> bonusEntries
) {
	public static final LootTableOverride EMPTY = new LootTableOverride(Map.of(), 1, List.of());

	public LootTableOverride {
		entryOverrides = entryOverrides == null || entryOverrides.isEmpty()
			? Map.of()
			: Collections.unmodifiableMap(new LinkedHashMap<>(entryOverrides));
		bonusRolls = Math.max(1, bonusRolls);
		bonusEntries = bonusEntries == null || bonusEntries.isEmpty()
			? List.of()
			: List.copyOf(bonusEntries);
	}

	public boolean isEmpty() {
		return this.entryOverrides.isEmpty() && this.bonusEntries.isEmpty();
	}

	public LootTableOverride withEntryOverride(String entryKey, LootEntryOverride override) {
		Map<String, LootEntryOverride> next = new LinkedHashMap<>(this.entryOverrides);
		next.put(entryKey, override);
		return new LootTableOverride(next, this.bonusRolls, this.bonusEntries);
	}

	public LootTableOverride withoutEntryOverride(String entryKey) {
		if (!this.entryOverrides.containsKey(entryKey)) {
			return this;
		}
		Map<String, LootEntryOverride> next = new LinkedHashMap<>(this.entryOverrides);
		next.remove(entryKey);
		return new LootTableOverride(next, this.bonusRolls, this.bonusEntries);
	}

	public LootTableOverride withBonusRolls(int newRolls) {
		return new LootTableOverride(this.entryOverrides, Math.max(1, newRolls), this.bonusEntries);
	}

	public LootTableOverride withBonusEntries(List<BonusLootEntryDto> newEntries) {
		return new LootTableOverride(this.entryOverrides, this.bonusRolls, newEntries);
	}

	public static final StreamCodec<ByteBuf, LootTableOverride> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			ByteBufCodecs.VAR_INT.encode(buf, value.entryOverrides.size());
			for (Map.Entry<String, LootEntryOverride> entry : value.entryOverrides.entrySet()) {
				ByteBufCodecs.STRING_UTF8.encode(buf, entry.getKey());
				LootEntryOverride.STREAM_CODEC.encode(buf, entry.getValue());
			}
			ByteBufCodecs.VAR_INT.encode(buf, value.bonusRolls);
			ByteBufCodecs.VAR_INT.encode(buf, value.bonusEntries.size());
			for (BonusLootEntryDto bonus : value.bonusEntries) {
				BonusLootEntryDto.STREAM_CODEC.encode(buf, bonus);
			}
		},
		buf -> {
			int ovCount = ByteBufCodecs.VAR_INT.decode(buf);
			Map<String, LootEntryOverride> ovs = new LinkedHashMap<>();
			for (int i = 0; i < ovCount; i++) {
				String key = ByteBufCodecs.STRING_UTF8.decode(buf);
				LootEntryOverride ov = LootEntryOverride.STREAM_CODEC.decode(buf);
				ovs.put(key, ov);
			}
			int bonusRolls = ByteBufCodecs.VAR_INT.decode(buf);
			int bonusCount = ByteBufCodecs.VAR_INT.decode(buf);
			List<BonusLootEntryDto> bonuses = new ArrayList<>(Math.min(bonusCount, 128));
			for (int i = 0; i < bonusCount; i++) {
				bonuses.add(BonusLootEntryDto.STREAM_CODEC.decode(buf));
			}
			return new LootTableOverride(ovs, bonusRolls, bonuses);
		}
	);
}
