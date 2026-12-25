package com.l1tton.dreamsmod.state;

import com.l1tton.dreamsmod.DreamsMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * World-global persistent state saved to {@code <world>/data/dreamsmod/state.dat}
 * via {@code MinecraftServer.getDataStorage().computeIfAbsent(DreamsSavedData.TYPE)}.
 */
public final class DreamsSavedData extends SavedData {
	public static final Codec<DreamsSavedData> CODEC = RecordCodecBuilder.create(
		instance -> instance.group(
			UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("target_players", List.of())
				.forGetter(data -> new ArrayList<>(data.targetPlayers)),
			UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("mined_first_gravel_players", List.of())
				.forGetter(data -> new ArrayList<>(data.minedFirstGravelPlayers)),
			Codec.BOOL.optionalFieldOf("initialized_singleplayer", false)
				.forGetter(data -> data.initializedSingleplayer)
		).apply(instance, DreamsSavedData::new)
	);

	public static final SavedDataType<DreamsSavedData> TYPE = new SavedDataType<>(
		DreamsMod.id("state"),
		DreamsSavedData::new,
		CODEC,
		DataFixTypes.SAVED_DATA_COMMAND_STORAGE
	);

	private final Set<UUID> targetPlayers = ConcurrentHashMap.newKeySet();
	private final Set<UUID> minedFirstGravelPlayers = ConcurrentHashMap.newKeySet();
	private volatile boolean initializedSingleplayer;

	public DreamsSavedData() {
		this(List.of(), List.of(), false);
	}

	private DreamsSavedData(List<UUID> targetPlayers, List<UUID> minedFirstGravelPlayers, boolean initializedSingleplayer) {
		this.targetPlayers.addAll(targetPlayers);
		this.minedFirstGravelPlayers.addAll(minedFirstGravelPlayers);
		this.initializedSingleplayer = initializedSingleplayer;
	}

	public Set<UUID> getTargetPlayers() {
		return Collections.unmodifiableSet(this.targetPlayers);
	}

	public boolean isTarget(UUID uuid) {
		return uuid != null && this.targetPlayers.contains(uuid);
	}

	public boolean addTarget(UUID uuid) {
		if (uuid != null && this.targetPlayers.add(uuid)) {
			this.setDirty();
			return true;
		}
		return false;
	}

	public boolean removeTarget(UUID uuid) {
		if (uuid != null && this.targetPlayers.remove(uuid)) {
			this.setDirty();
			return true;
		}
		return false;
	}

	public List<UUID> clearTargets() {
		if (this.targetPlayers.isEmpty()) {
			return List.of();
		}
		List<UUID> removed = new ArrayList<>(this.targetPlayers);
		this.targetPlayers.clear();
		this.setDirty();
		return removed;
	}

	public Set<UUID> getMinedFirstGravelPlayers() {
		return Collections.unmodifiableSet(this.minedFirstGravelPlayers);
	}

	public boolean hasMinedFirstGravel(UUID uuid) {
		return uuid != null && this.minedFirstGravelPlayers.contains(uuid);
	}

	public boolean markMinedFirstGravel(UUID uuid) {
		if (uuid != null && this.minedFirstGravelPlayers.add(uuid)) {
			this.setDirty();
			return true;
		}
		return false;
	}

	public boolean isInitializedSingleplayer() {
		return this.initializedSingleplayer;
	}

	public void markInitializedSingleplayer() {
		if (!this.initializedSingleplayer) {
			this.initializedSingleplayer = true;
			this.setDirty();
		}
	}
}
