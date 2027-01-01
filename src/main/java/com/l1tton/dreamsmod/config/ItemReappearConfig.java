package com.l1tton.dreamsmod.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Immutable, thread-safe configuration for Evidence 2.6.6 ("熔炉与容器取出物品重现").
 * Covers both furnace result rollback (furnace / blast furnace / smoker) and generic
 * persistent container last-taken item reappearance with an independent trigger probability.
 */
public final class ItemReappearConfig {
	public static final int MAX_WIRE_ITEMS = 2048;
	public static final Identifier IRON_INGOT = Identifier.withDefaultNamespace("iron_ingot");

	public static final ItemReappearConfig VANILLA = new ItemReappearConfig(
		0.00, false, false, Set.of(), false, false, Set.of()
	);
	public static final ItemReappearConfig DREAM = new ItemReappearConfig(
		0.35, true, false, Set.of(IRON_INGOT), false, false, Set.of()
	);

	private final double prob;
	private final boolean furnaceEnabled;
	private final boolean furnaceAllItems;
	private final Set<Identifier> furnaceItems;
	private final boolean containerEnabled;
	private final boolean containerAllItems;
	private final Set<Identifier> containerItems;

	public ItemReappearConfig(
		double prob,
		boolean furnaceEnabled,
		boolean furnaceAllItems,
		@Nullable Collection<Identifier> furnaceItems,
		boolean containerEnabled,
		boolean containerAllItems,
		@Nullable Collection<Identifier> containerItems
	) {
		this.prob = sanitizeProb(prob);
		this.furnaceEnabled = furnaceEnabled;
		this.furnaceAllItems = furnaceAllItems;
		this.furnaceItems = sanitizeItemSet(furnaceItems);
		this.containerEnabled = containerEnabled;
		this.containerAllItems = containerAllItems;
		this.containerItems = sanitizeItemSet(containerItems);
	}

	public static double sanitizeProb(double raw) {
		if (!Double.isFinite(raw)) {
			return 0.00;
		}
		double clamped = Math.clamp(raw, 0.00, 1.00);
		return Math.round(clamped * 100.0) / 100.0;
	}

	private static Set<Identifier> sanitizeItemSet(@Nullable Collection<Identifier> raw) {
		if (raw == null || raw.isEmpty()) {
			return Set.of();
		}
		LinkedHashSet<Identifier> ordered = new LinkedHashSet<>();
		for (Identifier id : raw) {
			if (id != null) {
				ordered.add(id);
				if (ordered.size() >= MAX_WIRE_ITEMS) {
					break;
				}
			}
		}
		return ordered.isEmpty() ? Set.of() : Collections.unmodifiableSet(ordered);
	}

	// =========================================================================
	// Getters
	// =========================================================================
	public double prob() {
		return this.prob;
	}

	public boolean furnaceEnabled() {
		return this.furnaceEnabled;
	}

	public boolean furnaceAllItems() {
		return this.furnaceAllItems;
	}

	public Set<Identifier> furnaceItems() {
		return this.furnaceItems;
	}

	public boolean containerEnabled() {
		return this.containerEnabled;
	}

	public boolean containerAllItems() {
		return this.containerAllItems;
	}

	public Set<Identifier> containerItems() {
		return this.containerItems;
	}

	// =========================================================================
	// Immutable Mutators
	// =========================================================================
	public ItemReappearConfig withProb(double prob) {
		return new ItemReappearConfig(
			prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig resetProb() {
		return withProb(VANILLA.prob);
	}

	public ItemReappearConfig withFurnaceEnabled(boolean enabled) {
		return new ItemReappearConfig(
			this.prob,
			enabled, this.furnaceAllItems, this.furnaceItems,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig withFurnaceAllItems(boolean allItems) {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, allItems, this.furnaceItems,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig withFurnaceItems(@Nullable Collection<Identifier> items) {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, items,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig resetFurnace() {
		return new ItemReappearConfig(
			this.prob,
			VANILLA.furnaceEnabled, VANILLA.furnaceAllItems, VANILLA.furnaceItems,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig withContainerEnabled(boolean enabled) {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			enabled, this.containerAllItems, this.containerItems
		);
	}

	public ItemReappearConfig withContainerAllItems(boolean allItems) {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			this.containerEnabled, allItems, this.containerItems
		);
	}

	public ItemReappearConfig withContainerItems(@Nullable Collection<Identifier> items) {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			this.containerEnabled, this.containerAllItems, items
		);
	}

	public ItemReappearConfig resetContainer() {
		return new ItemReappearConfig(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			VANILLA.containerEnabled, VANILLA.containerAllItems, VANILLA.containerItems
		);
	}

	// =========================================================================
	// Status & Preset Matching Helpers
	// =========================================================================
	public boolean isProbModified() {
		return Math.abs(this.prob - VANILLA.prob) > 1e-6;
	}

	public boolean isProbDreamMatch() {
		return Math.abs(this.prob - DREAM.prob) <= 1e-6;
	}

	public boolean isFurnaceModified() {
		return this.furnaceEnabled != VANILLA.furnaceEnabled
			|| this.furnaceAllItems != VANILLA.furnaceAllItems
			|| !this.furnaceItems.isEmpty();
	}

	public boolean isFurnaceDreamMatch() {
		return this.furnaceEnabled
			&& !this.furnaceAllItems
			&& this.furnaceItems.equals(DREAM.furnaceItems);
	}

	public boolean isContainerModified() {
		return this.containerEnabled != VANILLA.containerEnabled
			|| this.containerAllItems != VANILLA.containerAllItems
			|| !this.containerItems.isEmpty();
	}

	public int countModifiedParts() {
		int count = 0;
		if (isProbModified()) {
			count++;
		}
		if (isFurnaceModified()) {
			count++;
		}
		if (isContainerModified()) {
			count++;
		}
		return count;
	}

	public boolean isModified() {
		return countModifiedParts() > 0;
	}

	public boolean isDreamMatch() {
		return isProbDreamMatch() && isFurnaceDreamMatch() && !isContainerModified();
	}

	// =========================================================================
	// Runtime Item Matching Helpers
	// =========================================================================
	public boolean matchesFurnaceItem(@Nullable Identifier itemId) {
		return this.furnaceEnabled && itemId != null && (this.furnaceAllItems || this.furnaceItems.contains(itemId));
	}

	public boolean matchesContainerItem(@Nullable Identifier itemId) {
		return this.containerEnabled && itemId != null && (this.containerAllItems || this.containerItems.contains(itemId));
	}

	// =========================================================================
	// JSON Persistence
	// =========================================================================
	public JsonObject toJson() {
		JsonObject obj = new JsonObject();
		obj.addProperty("prob", this.prob);
		obj.addProperty("furnaceEnabled", this.furnaceEnabled);
		obj.addProperty("furnaceAllItems", this.furnaceAllItems);
		JsonArray fArr = new JsonArray();
		for (Identifier id : this.furnaceItems) {
			fArr.add(id.toString());
		}
		obj.add("furnaceItems", fArr);

		obj.addProperty("containerEnabled", this.containerEnabled);
		obj.addProperty("containerAllItems", this.containerAllItems);
		JsonArray cArr = new JsonArray();
		for (Identifier id : this.containerItems) {
			cArr.add(id.toString());
		}
		obj.add("containerItems", cArr);
		return obj;
	}

	public static ItemReappearConfig fromJson(@Nullable JsonObject obj) {
		if (obj == null) {
			return VANILLA;
		}
		try {
			double prob = obj.has("prob") && obj.get("prob").isJsonPrimitive()
				? obj.get("prob").getAsDouble()
				: VANILLA.prob;
			boolean furnaceEnabled = obj.has("furnaceEnabled") && obj.get("furnaceEnabled").isJsonPrimitive()
				&& obj.get("furnaceEnabled").getAsBoolean();
			boolean furnaceAllItems = obj.has("furnaceAllItems") && obj.get("furnaceAllItems").isJsonPrimitive()
				&& obj.get("furnaceAllItems").getAsBoolean();
			Set<Identifier> furnaceItems = parseIdArray(obj.get("furnaceItems"));

			boolean containerEnabled = obj.has("containerEnabled") && obj.get("containerEnabled").isJsonPrimitive()
				&& obj.get("containerEnabled").getAsBoolean();
			boolean containerAllItems = obj.has("containerAllItems") && obj.get("containerAllItems").isJsonPrimitive()
				&& obj.get("containerAllItems").getAsBoolean();
			Set<Identifier> containerItems = parseIdArray(obj.get("containerItems"));

			return new ItemReappearConfig(
				prob,
				furnaceEnabled, furnaceAllItems, furnaceItems,
				containerEnabled, containerAllItems, containerItems
			);
		} catch (Exception ignored) {
			return VANILLA;
		}
	}

	private static Set<Identifier> parseIdArray(@Nullable JsonElement elem) {
		if (elem == null || !elem.isJsonArray()) {
			return Set.of();
		}
		LinkedHashSet<Identifier> out = new LinkedHashSet<>();
		for (JsonElement entry : elem.getAsJsonArray()) {
			if (!entry.isJsonPrimitive()) {
				continue;
			}
			Identifier id = Identifier.tryParse(entry.getAsString());
			if (id != null) {
				out.add(id);
				if (out.size() >= MAX_WIRE_ITEMS) {
					break;
				}
			}
		}
		return out;
	}

	// =========================================================================
	// Network StreamCodec (with DoS size cap MAX_WIRE_ITEMS = 2048 per list)
	// =========================================================================
	public static final StreamCodec<ByteBuf, ItemReappearConfig> STREAM_CODEC = StreamCodec.of(
		(buf, value) -> {
			ItemReappearConfig cfg = value == null ? VANILLA : value;
			ByteBufCodecs.DOUBLE.encode(buf, cfg.prob);
			ByteBufCodecs.BOOL.encode(buf, cfg.furnaceEnabled);
			ByteBufCodecs.BOOL.encode(buf, cfg.furnaceAllItems);
			encodeIdSet(buf, cfg.furnaceItems);
			ByteBufCodecs.BOOL.encode(buf, cfg.containerEnabled);
			ByteBufCodecs.BOOL.encode(buf, cfg.containerAllItems);
			encodeIdSet(buf, cfg.containerItems);
		},
		buf -> {
			double prob = ByteBufCodecs.DOUBLE.decode(buf);
			boolean furnaceEnabled = ByteBufCodecs.BOOL.decode(buf);
			boolean furnaceAllItems = ByteBufCodecs.BOOL.decode(buf);
			Set<Identifier> furnaceItems = decodeIdSet(buf, "furnaceItems");
			boolean containerEnabled = ByteBufCodecs.BOOL.decode(buf);
			boolean containerAllItems = ByteBufCodecs.BOOL.decode(buf);
			Set<Identifier> containerItems = decodeIdSet(buf, "containerItems");
			return new ItemReappearConfig(
				prob,
				furnaceEnabled, furnaceAllItems, furnaceItems,
				containerEnabled, containerAllItems, containerItems
			);
		}
	);

	private static void encodeIdSet(ByteBuf buf, Set<Identifier> items) {
		int count = Math.min(items.size(), MAX_WIRE_ITEMS);
		ByteBufCodecs.VAR_INT.encode(buf, count);
		int written = 0;
		for (Identifier id : items) {
			if (written >= count) {
				break;
			}
			Identifier.STREAM_CODEC.encode(buf, id);
			written++;
		}
	}

	private static Set<Identifier> decodeIdSet(ByteBuf buf, String fieldName) {
		int count = ByteBufCodecs.VAR_INT.decode(buf);
		if (count < 0 || count > MAX_WIRE_ITEMS) {
			throw new DecoderException("Invalid DreamsMod ItemReappearConfig." + fieldName + " count: " + count);
		}
		if (count == 0) {
			return Set.of();
		}
		LinkedHashSet<Identifier> set = new LinkedHashSet<>(Math.min(count, 256));
		for (int i = 0; i < count; i++) {
			set.add(Identifier.STREAM_CODEC.decode(buf));
		}
		return set;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (!(o instanceof ItemReappearConfig that)) {
			return false;
		}
		return Double.compare(this.prob, that.prob) == 0
			&& this.furnaceEnabled == that.furnaceEnabled
			&& this.furnaceAllItems == that.furnaceAllItems
			&& this.containerEnabled == that.containerEnabled
			&& this.containerAllItems == that.containerAllItems
			&& this.furnaceItems.equals(that.furnaceItems)
			&& this.containerItems.equals(that.containerItems);
	}

	@Override
	public int hashCode() {
		return Objects.hash(
			this.prob,
			this.furnaceEnabled, this.furnaceAllItems, this.furnaceItems,
			this.containerEnabled, this.containerAllItems, this.containerItems
		);
	}

	@Override
	public String toString() {
		return "ItemReappearConfig{prob=" + this.prob
			+ ", furnace=" + this.furnaceEnabled + "/" + (this.furnaceAllItems ? "ALL" : this.furnaceItems.size())
			+ ", container=" + this.containerEnabled + "/" + (this.containerAllItems ? "ALL" : this.containerItems.size())
			+ "}";
	}
}
