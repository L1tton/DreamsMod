package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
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
	public static final int MAX_BONUS_ROLLS = 64;
	private static final int MAX_WIRE_ENTRY_OVERRIDES = 256;
	private static final int MAX_WIRE_BONUS_ENTRIES = 128;

	public static final LootTableOverride EMPTY = new LootTableOverride(Map.of(), 1, List.of());

	public LootTableOverride {
		entryOverrides = entryOverrides == null || entryOverrides.isEmpty()
			? Map.of()
			: Collections.unmodifiableMap(new LinkedHashMap<>(entryOverrides));
		bonusRolls = Math.clamp(bonusRolls, 1, MAX_BONUS_ROLLS);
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
		return new LootTableOverride(this.entryOverrides, Math.clamp(newRolls, 1, MAX_BONUS_ROLLS), this.bonusEntries);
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
			if (ovCount < 0 || ovCount > MAX_WIRE_ENTRY_OVERRIDES) {
				throw new DecoderException("Invalid loot entry override count: " + ovCount);
			}
			Map<String, LootEntryOverride> ovs = new LinkedHashMap<>();
			for (int i = 0; i < ovCount; i++) {
				String key = ByteBufCodecs.STRING_UTF8.decode(buf);
				LootEntryOverride ov = LootEntryOverride.STREAM_CODEC.decode(buf);
				ovs.put(key, ov);
			}
			int bonusRolls = ByteBufCodecs.VAR_INT.decode(buf);
			if (bonusRolls < 0 || bonusRolls > MAX_BONUS_ROLLS) {
				throw new DecoderException("Invalid loot bonusRolls: " + bonusRolls);
			}
			int bonusCount = ByteBufCodecs.VAR_INT.decode(buf);
			if (bonusCount < 0 || bonusCount > MAX_WIRE_BONUS_ENTRIES) {
				throw new DecoderException("Invalid loot bonus entry count: " + bonusCount);
			}
			List<BonusLootEntryDto> bonuses = new ArrayList<>(bonusCount);
			for (int i = 0; i < bonusCount; i++) {
				bonuses.add(BonusLootEntryDto.STREAM_CODEC.decode(buf));
			}
			return new LootTableOverride(ovs, bonusRolls, bonuses);
		}
	);
}
