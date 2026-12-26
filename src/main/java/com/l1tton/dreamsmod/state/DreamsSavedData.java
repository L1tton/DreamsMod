package com.l1tton.dreamsmod.state;

import com.l1tton.dreamsmod.DreamsMod;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.datafix.DataFixTypes;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jspecify.annotations.Nullable;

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
				.forGetter(data -> data.initializedSingleplayer),
			UUIDUtil.STRING_CODEC.optionalFieldOf("last_singleplayer_owner")
				.forGetter(data -> Optional.ofNullable(data.lastSingleplayerOwner))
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
	private volatile @Nullable UUID lastSingleplayerOwner;

	public DreamsSavedData() {
		this(List.of(), List.of(), false, Optional.empty());
	}

	private DreamsSavedData(
		List<UUID> targetPlayers,
		List<UUID> minedFirstGravelPlayers,
		boolean initializedSingleplayer,
		Optional<UUID> lastSingleplayerOwner
	) {
		this.targetPlayers.addAll(targetPlayers);
		this.minedFirstGravelPlayers.addAll(minedFirstGravelPlayers);
		this.initializedSingleplayer = initializedSingleplayer;
		this.lastSingleplayerOwner = lastSingleplayerOwner.orElse(null);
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

	public @Nullable UUID getLastSingleplayerOwner() {
		return this.lastSingleplayerOwner;
	}

	/**
	 * Ensures the current solo singleplayer host UUID is always present in {@code targetPlayers}.
	 * If the offline/dev host UUID changed since the previous load, evicts the stale previous owner UUID
	 * while preserving any manually added multiplayer target UUIDs.
	 */
	public boolean syncSingleplayerOwner(@Nullable UUID currentOwnerUuid) {
		if (currentOwnerUuid == null) {
			return false;
		}
		boolean changed = false;
		UUID previous = this.lastSingleplayerOwner;
		if (previous != null && !previous.equals(currentOwnerUuid)) {
			if (this.targetPlayers.remove(previous)) {
				changed = true;
			}
		}
		if (this.targetPlayers.add(currentOwnerUuid)) {
			changed = true;
		}
		if (!currentOwnerUuid.equals(previous)) {
			this.lastSingleplayerOwner = currentOwnerUuid;
			changed = true;
		}
		if (!this.initializedSingleplayer) {
			this.initializedSingleplayer = true;
			changed = true;
		}
		if (changed) {
			this.setDirty();
		}
		return changed;
	}
}
