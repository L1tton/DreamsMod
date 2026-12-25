package com.l1tton.dreamsmod.config.loot;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

public record VanillaLootEntrySummary(
	int poolIndex,
	String entryPath,
	Identifier itemId,
	String detailTag,
	String mode,
	int poolVanillaTotalWeight,
	int vanillaWeight,
	float vanillaProb,
	int vanillaMin,
	int vanillaMax,
	boolean countEditable
) {
	public static final String MODE_WEIGHT = "WEIGHT";
	public static final String MODE_PROB = "PROB";

	public VanillaLootEntrySummary {
		entryPath = entryPath == null ? "0" : entryPath;
		detailTag = detailTag == null ? "" : detailTag;
		mode = MODE_PROB.equals(mode) ? MODE_PROB : MODE_WEIGHT;
		poolVanillaTotalWeight = Math.max(0, poolVanillaTotalWeight);
		vanillaWeight = Math.max(0, vanillaWeight);
		vanillaMin = Math.max(0, vanillaMin);
		vanillaMax = Math.max(vanillaMin, vanillaMax);
	}

	public String entryKey() {
		return this.poolIndex + ":" + this.entryPath;
	}

	public boolean isWeightMode() {
		return MODE_WEIGHT.equals(this.mode);
	}

	public boolean isProbMode() {
		return MODE_PROB.equals(this.mode);
	}

	public static final StreamCodec<ByteBuf, VanillaLootEntrySummary> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			ByteBufCodecs.VAR_INT.encode(buf, value.poolIndex);
			ByteBufCodecs.STRING_UTF8.encode(buf, value.entryPath);
			Identifier.STREAM_CODEC.encode(buf, value.itemId);
			ByteBufCodecs.STRING_UTF8.encode(buf, value.detailTag);
			ByteBufCodecs.BOOL.encode(buf, value.isProbMode());
			ByteBufCodecs.VAR_INT.encode(buf, value.poolVanillaTotalWeight);
			ByteBufCodecs.VAR_INT.encode(buf, value.vanillaWeight);
			ByteBufCodecs.FLOAT.encode(buf, value.vanillaProb);
			ByteBufCodecs.VAR_INT.encode(buf, value.vanillaMin);
			ByteBufCodecs.VAR_INT.encode(buf, value.vanillaMax);
			ByteBufCodecs.BOOL.encode(buf, value.countEditable);
		},
		buf -> {
			int poolIndex = ByteBufCodecs.VAR_INT.decode(buf);
			String entryPath = ByteBufCodecs.STRING_UTF8.decode(buf);
			Identifier itemId = Identifier.STREAM_CODEC.decode(buf);
			String detailTag = ByteBufCodecs.STRING_UTF8.decode(buf);
			String mode = ByteBufCodecs.BOOL.decode(buf) ? MODE_PROB : MODE_WEIGHT;
			int poolVanillaTotalWeight = ByteBufCodecs.VAR_INT.decode(buf);
			int vanillaWeight = ByteBufCodecs.VAR_INT.decode(buf);
			float vanillaProb = ByteBufCodecs.FLOAT.decode(buf);
			int vanillaMin = ByteBufCodecs.VAR_INT.decode(buf);
			int vanillaMax = ByteBufCodecs.VAR_INT.decode(buf);
			boolean countEditable = ByteBufCodecs.BOOL.decode(buf);
			return new VanillaLootEntrySummary(
				poolIndex, entryPath, itemId, detailTag, mode,
				poolVanillaTotalWeight, vanillaWeight, vanillaProb,
				vanillaMin, vanillaMax, countEditable
			);
		}
	);
}
