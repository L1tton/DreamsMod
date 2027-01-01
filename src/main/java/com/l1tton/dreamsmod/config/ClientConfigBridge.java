package com.l1tton.dreamsmod.config;

import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/**
 * Common-safe bridge holding the local client's config, authorization status, and loot catalog.
 * Contains ZERO references to {@code net.minecraft.client.*} so common mixins (e.g. BlockStateBase.getOffset,
 * LivingEntity movement) can safely query local client authorization and config on both client and dedicated server.
 */
public final class ClientConfigBridge {
	private static final PlayerDreamsConfig CLIENT_CONFIG = new PlayerDreamsConfig();
	private static volatile ClientAuthState authState = ClientAuthState.UNMODDED_SERVER;
	private static volatile String authDisplayName = "";
	private static volatile boolean multiplayerOrPublished = false;
	private static volatile List<LootTableSummaryDto> lootCatalog = List.of();
	private static volatile Set<Identifier> smeltableOutputIds = Set.of();

	private static final CopyOnWriteArrayList<Runnable> CLIENT_CHANGE_LISTENERS = new CopyOnWriteArrayList<>();
	private static final CopyOnWriteArrayList<Runnable> LOOT_CATALOG_LISTENERS = new CopyOnWriteArrayList<>();
	private static volatile @Nullable Runnable syncToServerAction;
	private static volatile @Nullable Runnable visualRefreshAction;

	private ClientConfigBridge() {
	}

	public static PlayerDreamsConfig getConfig() {
		return CLIENT_CONFIG;
	}

	public static ClientAuthState getAuthState() {
		return authState;
	}

	public static boolean isServerModded() {
		return authState.isServerModded();
	}

	public static boolean isClientAuthorized() {
		return authState.isAuthorized();
	}

	/**
	 * Whether DreamsMod features are actually allowed to take effect right now.
	 * Distinct from {@link #isModEnabled()}: an authorized target may have the
	 * master switch turned off, while a hunter can never activate features.
	 */
	public static boolean isFunctionalityEnabled() {
		return isClientAuthorized() && CLIENT_CONFIG.isEnabled();
	}

	/** Raw master-switch state; safe to read even when the local player is read-only. */
	public static boolean isModEnabled() {
		return CLIENT_CONFIG.isEnabled();
	}

	/** Client-local preference for action-bar toggle reminders on F7-F10 shortcuts. */
	public static boolean isShortcutNotifyEnabled() {
		return CLIENT_CONFIG.isShortcutNotifyEnabled();
	}

	/**
	 * Updates the local shortcut reminder preference and persists it safely:
	 * authorized players write the full config; read-only players patch ONLY {@code "shortcut_notify"}
	 * on disk so no unauthorized in-memory config changes can ever be persisted.
	 */
	public static void setShortcutNotifyEnabled(boolean enabled) {
		CLIENT_CONFIG.setShortcutNotifyEnabled(enabled);
		if (isClientAuthorized()) {
			DreamsConfigStorage.save(CLIENT_CONFIG);
		} else {
			DreamsConfigStorage.saveShortcutNotifyOnly(enabled);
		}
	}

	public static String getAuthDisplayName() {
		return authDisplayName;
	}

	public static boolean isMultiplayerOrPublished() {
		return multiplayerOrPublished;
	}

	public static void updateAuthState(ClientAuthState newState, String displayName, boolean isMultiplayerOrPublished) {
		ClientAuthState resolved = newState == null ? ClientAuthState.UNMODDED_SERVER : newState;
		authState = resolved;
		authDisplayName = (resolved == ClientAuthState.UNMODDED_SERVER || displayName == null) ? "" : displayName;
		multiplayerOrPublished = resolved != ClientAuthState.UNMODDED_SERVER && isMultiplayerOrPublished;
		boolean clearedCatalog = false;
		if (!resolved.isAuthorized()) {
			lootCatalog = List.of();
			smeltableOutputIds = Set.of();
			clearedCatalog = true;
		}
		notifyClientChanged();
		if (clearedCatalog) {
			notifyLootCatalogChanged();
		}
	}

	public static void resetOnDisconnect() {
		authState = ClientAuthState.UNMODDED_SERVER;
		authDisplayName = "";
		multiplayerOrPublished = false;
		lootCatalog = List.of();
		smeltableOutputIds = Set.of();
		notifyClientChanged();
		notifyLootCatalogChanged();
	}

	public static List<LootTableSummaryDto> getLootCatalog() {
		return lootCatalog;
	}

	/**
	 * Returns the server-synced furnace/blast-furnace/smoker output item IDs when available,
	 * falling back to {@link SmeltableItemCatalog#VANILLA_FALLBACK} in read-only preview or before sync.
	 */
	public static Set<Identifier> getSmeltableOutputIds() {
		Set<Identifier> synced = smeltableOutputIds;
		return synced.isEmpty() ? SmeltableItemCatalog.VANILLA_FALLBACK : synced;
	}

	public static void setLootCatalog(List<LootTableSummaryDto> tables) {
		setLootCatalog(tables, List.of());
	}

	public static void setLootCatalog(List<LootTableSummaryDto> tables, List<Identifier> smeltableIds) {
		if (!isClientAuthorized()) {
			lootCatalog = List.of();
			smeltableOutputIds = Set.of();
		} else {
			lootCatalog = (tables == null || tables.isEmpty()) ? List.of() : List.copyOf(tables);
			if (smeltableIds == null || smeltableIds.isEmpty()) {
				smeltableOutputIds = Set.of();
			} else {
				LinkedHashSet<Identifier> ordered = new LinkedHashSet<>();
				for (Identifier id : smeltableIds) {
					if (id != null) {
						ordered.add(id);
					}
				}
				smeltableOutputIds = ordered.isEmpty() ? Set.of() : Collections.unmodifiableSet(ordered);
			}
		}
		notifyLootCatalogChanged();
	}

	public static void addClientChangeListener(Runnable listener) {
		if (listener != null) {
			CLIENT_CHANGE_LISTENERS.add(listener);
		}
	}

	public static void addLootCatalogListener(Runnable listener) {
		if (listener != null) {
			LOOT_CATALOG_LISTENERS.add(listener);
		}
	}

	public static void setSyncToServerAction(@Nullable Runnable action) {
		syncToServerAction = action;
	}

	public static void setVisualRefreshAction(@Nullable Runnable action) {
		visualRefreshAction = action;
	}

	public static void notifyClientChanged() {
		for (Runnable listener : CLIENT_CHANGE_LISTENERS) {
			listener.run();
		}
	}

	private static void notifyLootCatalogChanged() {
		for (Runnable listener : LOOT_CATALOG_LISTENERS) {
			listener.run();
		}
	}

	/**
	 * Saves client config to {@code config/dreamsmod.json}, notifies local listeners (e.g. CoordShieldState),
	 * and sends a sparse C2S config sync packet if connected and authorized.
	 * Called by GUI on slider release, edit commit, toggle/cycle/preset/reset, or screen close.
	 */
	public static void saveAndSyncToServer() {
		if (!isClientAuthorized()) {
			return;
		}
		DreamsConfigStorage.save(CLIENT_CONFIG);
		notifyClientChanged();
		Runnable action = syncToServerAction;
		if (action != null) {
			action.run();
		}
	}

	public static void saveClientConfigOnly() {
		if (!isClientAuthorized()) {
			return;
		}
		DreamsConfigStorage.save(CLIENT_CONFIG);
		notifyClientChanged();
	}

	public static void triggerVisualRefresh() {
		Runnable action = visualRefreshAction;
		if (action != null) {
			action.run();
		}
	}
}
