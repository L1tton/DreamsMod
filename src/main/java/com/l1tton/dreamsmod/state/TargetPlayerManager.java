package com.l1tton.dreamsmod.state;

import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.config.SmeltableItemCatalog;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import com.l1tton.dreamsmod.network.DreamsModNetworking;
import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Central server/common authority for target player isolation, per-player config storage,
 * proximity gating (128-block nearest non-spectator rule), thread-safe worldgen snapshots,
 * and module lifecycle callbacks.
 *
 * Strictly zero {@code net.minecraft.client.*} imports so it is 100% safe on dedicated servers.
 */
public final class TargetPlayerManager {
	public record PlayerPosSnapshot(
		UUID uuid,
		ResourceKey<Level> dimension,
		double x,
		double y,
		double z,
		boolean target
	) {
	}

	private static volatile @Nullable MinecraftServer currentServer;
	private static volatile @Nullable Thread serverThread;
	private static volatile @Nullable DreamsSavedData savedData;
	private static volatile boolean lastPublishedState;
	private static volatile List<PlayerPosSnapshot> playerPosSnapshots = List.of();

	private static final ConcurrentHashMap<UUID, PlayerDreamsConfig> SERVER_CONFIGS = new ConcurrentHashMap<>();
	private static final CopyOnWriteArrayList<Consumer<ServerPlayer>> PLAYER_STATE_LISTENERS = new CopyOnWriteArrayList<>();
	private static final CopyOnWriteArrayList<Consumer<UUID>> CONFIG_INVALIDATION_LISTENERS = new CopyOnWriteArrayList<>();
	private static volatile @Nullable Function<MinecraftServer, List<LootTableSummaryDto>> lootCatalogProvider;

	private TargetPlayerManager() {
	}

	// =========================================================================
	// Server Lifecycle & Events
	// =========================================================================
	public static void onServerStarted(MinecraftServer server) {
		currentServer = server;
		serverThread = server.getRunningThread();
		SERVER_CONFIGS.clear();
		playerPosSnapshots = List.of();
		DreamsSavedData data = server.getDataStorage().computeIfAbsent(DreamsSavedData.TYPE);
		savedData = data;
		lastPublishedState = server.isPublished();

		if (!server.isDedicatedServer() && !server.isPublished()) {
			GameProfile sp = server.getSingleplayerProfile();
			if (sp != null && sp.id() != null) {
				data.syncSingleplayerOwner(sp.id());
			}
		}
	}

	public static void onServerStopped(MinecraftServer server) {
		if (currentServer == server) {
			currentServer = null;
			serverThread = null;
			savedData = null;
			SERVER_CONFIGS.clear();
			playerPosSnapshots = List.of();
			lastPublishedState = false;
		}
	}

	/**
	 * Common-safe check for whether the current thread is the active server thread
	 * (dedicated server or local integrated server). Used to isolate client-only
	 * visual hooks from integrated server logic in Open-to-LAN sessions with zero delay.
	 */
	public static boolean isServerThread() {
		Thread thread = serverThread;
		return thread != null && Thread.currentThread() == thread;
	}

	/**
	 * Common-safe 0-tick check for whether the current server is dedicated or published to LAN.
	 */
	public static boolean isCurrentServerPublished() {
		MinecraftServer server = currentServer;
		return server != null && (server.isDedicatedServer() || server.isPublished());
	}

	public static void onEndServerTick(MinecraftServer server) {
		if (currentServer != server) {
			return;
		}
		boolean published = server.isPublished();
		if (published != lastPublishedState) {
			lastPublishedState = published;
			broadcastAuthStateAll(server);
		}

		// Refresh lock-free non-spectator player position snapshot for worldgen threads
		List<ServerPlayer> players = server.getPlayerList().getPlayers();
		if (players.isEmpty()) {
			if (!playerPosSnapshots.isEmpty()) {
				playerPosSnapshots = List.of();
			}
			return;
		}
		List<PlayerPosSnapshot> snap = new ArrayList<>(players.size());
		for (ServerPlayer player : players) {
			if (player.isSpectator()) {
				continue;
			}
			snap.add(new PlayerPosSnapshot(
				player.getUUID(),
				player.level().dimension(),
				player.getX(),
				player.getY(),
				player.getZ(),
				isEffectiveTarget(player)
			));
		}
		playerPosSnapshots = Collections.unmodifiableList(snap);
	}

	public static void onPlayerJoin(ServerPlayer player, MinecraftServer server) {
		DreamsSavedData data = getOrLoadSavedData(server);
		if (data != null && !server.isDedicatedServer() && !server.isPublished()
			&& server.isSingleplayerOwner(player.nameAndId())) {
			data.syncSingleplayerOwner(player.getUUID());
		}
		syncAuthStateToPlayer(server, player);
		syncLootCatalogToPlayer(server, player);
		notifyPlayerState(player);
	}

	public static void onPlayerDisconnect(@Nullable ServerPlayer player) {
		if (player == null) {
			return;
		}
		UUID uuid = player.getUUID();
		SERVER_CONFIGS.remove(uuid);
		notifyConfigInvalidated(uuid);
	}

	public static void onPlayerRespawn(ServerPlayer newPlayer) {
		notifyPlayerState(newPlayer);
	}

	public static void onDataPackReloaded(MinecraftServer server) {
		broadcastLootCatalogAll(server);
	}

	public static @Nullable DreamsSavedData getOrLoadSavedData(@Nullable MinecraftServer server) {
		DreamsSavedData data = savedData;
		if (data != null) {
			return data;
		}
		MinecraftServer srv = server != null ? server : currentServer;
		if (srv == null) {
			return null;
		}
		data = srv.getDataStorage().computeIfAbsent(DreamsSavedData.TYPE);
		savedData = data;
		return data;
	}

	// =========================================================================
	// Target Whitelist Management
	// =========================================================================
	public static Set<UUID> getTargetPlayers() {
		DreamsSavedData data = savedData;
		return data == null ? Set.of() : data.getTargetPlayers();
	}

	public static boolean isTarget(@Nullable UUID uuid) {
		DreamsSavedData data = savedData;
		return uuid != null && data != null && data.isTarget(uuid);
	}

	public static boolean isTarget(@Nullable ServerPlayer player) {
		return player != null && isTarget(player.getUUID());
	}

	public static boolean addTarget(MinecraftServer server, UUID uuid) {
		DreamsSavedData data = getOrLoadSavedData(server);
		if (data == null) {
			return false;
		}
		boolean added = data.addTarget(uuid);
		if (added) {
			notifyConfigInvalidated(uuid);
			ServerPlayer online = server.getPlayerList().getPlayer(uuid);
			if (online != null) {
				syncAuthStateToPlayer(server, online);
				syncLootCatalogToPlayer(server, online);
				notifyPlayerState(online);
			}
		}
		return added;
	}

	public static boolean removeTarget(MinecraftServer server, UUID uuid) {
		DreamsSavedData data = getOrLoadSavedData(server);
		if (data == null) {
			return false;
		}
		boolean removed = data.removeTarget(uuid);
		if (removed) {
			SERVER_CONFIGS.remove(uuid);
			notifyConfigInvalidated(uuid);
			ServerPlayer online = server.getPlayerList().getPlayer(uuid);
			if (online != null) {
				syncAuthStateToPlayer(server, online);
				DreamsModNetworking.sendLootCatalog(online, List.of(), List.of());
				notifyPlayerState(online);
			}
		}
		return removed;
	}

	public static List<UUID> clearTargets(MinecraftServer server) {
		DreamsSavedData data = getOrLoadSavedData(server);
		if (data == null) {
			return List.of();
		}
		List<UUID> removed = data.clearTargets();
		SERVER_CONFIGS.clear();
		for (UUID uuid : removed) {
			notifyConfigInvalidated(uuid);
			ServerPlayer online = server.getPlayerList().getPlayer(uuid);
			if (online != null) {
				syncAuthStateToPlayer(server, online);
				DreamsModNetworking.sendLootCatalog(online, List.of(), List.of());
				notifyPlayerState(online);
			}
		}
		return removed;
	}

	// =========================================================================
	// First Gravel Tracking (Evidence 2.6.3)
	// =========================================================================
	public static boolean hasMinedFirstGravel(@Nullable UUID uuid) {
		DreamsSavedData data = savedData;
		return uuid != null && data != null && data.hasMinedFirstGravel(uuid);
	}

	/**
	 * Marks that the player has mined their first gravel block in this world.
	 *
	 * @return {@code true} if this was the player's first gravel block, {@code false} if already recorded.
	 */
	public static boolean markMinedFirstGravel(@Nullable UUID uuid) {
		DreamsSavedData data = savedData;
		return uuid != null && data != null && data.markMinedFirstGravel(uuid);
	}

	// =========================================================================
	// Per-Player Config Access (Zero Client Imports, Dual-Side Safe)
	// =========================================================================

	/**
	 * Universal dual-side check for whether an entity is an authorized target player whose master switch is enabled.
	 * On server side: checks {@link #isTarget(UUID)} and {@link PlayerDreamsConfig#isEnabled()}.
	 * On client side: checks {@code player.isLocalPlayer() && ClientConfigBridge.isFunctionalityEnabled()}.
	 */
	public static boolean isEffectiveTarget(@Nullable Entity entity) {
		if (!(entity instanceof Player player)) {
			return false;
		}
		if (!player.level().isClientSide()) {
			if (!isTarget(player.getUUID())) {
				return false;
			}
			PlayerDreamsConfig cfg = SERVER_CONFIGS.get(player.getUUID());
			return cfg == null || cfg.isEnabled();
		}
		return player.isLocalPlayer() && ClientConfigBridge.isFunctionalityEnabled();
	}

	/**
	 * Universal dual-side effective config getter.
	 * Always returns {@link PlayerDreamsConfig#VANILLA_READONLY} for non-target/hunter players.
	 */
	public static PlayerDreamsConfig getEffectiveConfig(@Nullable Player player) {
		if (player == null) {
			return PlayerDreamsConfig.VANILLA_READONLY;
		}
		if (!player.level().isClientSide()) {
			return getServerConfigOrVanilla(player.getUUID());
		}
		if (player.isLocalPlayer() && ClientConfigBridge.isFunctionalityEnabled()) {
			return ClientConfigBridge.getConfig();
		}
		return PlayerDreamsConfig.VANILLA_READONLY;
	}

	public static @Nullable PlayerDreamsConfig getServerConfigIfTarget(@Nullable UUID uuid) {
		if (!isTarget(uuid)) {
			return null;
		}
		PlayerDreamsConfig existing = SERVER_CONFIGS.get(uuid);
		if (existing != null) {
			return existing.isEnabled() ? existing : null;
		}
		return SERVER_CONFIGS.computeIfAbsent(uuid, ignored -> new PlayerDreamsConfig());
	}

	public static PlayerDreamsConfig getServerConfigOrVanilla(@Nullable UUID uuid) {
		PlayerDreamsConfig cfg = getServerConfigIfTarget(uuid);
		return cfg != null ? cfg : PlayerDreamsConfig.VANILLA_READONLY;
	}

	public static void updateServerConfig(ServerPlayer player, PlayerDreamsConfig incoming) {
		if (player == null || incoming == null || !isTarget(player.getUUID())) {
			return;
		}
		SERVER_CONFIGS.put(player.getUUID(), incoming.copy());
		notifyConfigInvalidated(player.getUUID());
		notifyPlayerState(player);
	}

	// =========================================================================
	// 128-Block Nearest Non-Spectator Target Gating Helpers
	// =========================================================================
	public static @Nullable ServerPlayer findNearestTarget(ServerLevel level, double x, double y, double z, double maxDist) {
		if (level == null) {
			return null;
		}
		Player nearest = level.getNearestPlayer(x, y, z, maxDist, false);
		if (nearest instanceof ServerPlayer sp && isEffectiveTarget(sp)) {
			return sp;
		}
		return null;
	}

	public static @Nullable ServerPlayer findNearestTarget(ServerLevel level, Vec3 pos, double maxDist) {
		return pos == null ? null : findNearestTarget(level, pos.x, pos.y, pos.z, maxDist);
	}

	public static @Nullable ServerPlayer findNearestTarget(ServerLevel level, BlockPos pos, double maxDist) {
		return pos == null ? null : findNearestTarget(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, maxDist);
	}

	public static boolean isTargetNear(ServerLevel level, double x, double y, double z, double maxDist) {
		return findNearestTarget(level, x, y, z, maxDist) != null;
	}

	public static boolean isTargetNear(ServerLevel level, Vec3 pos, double maxDist) {
		return findNearestTarget(level, pos, maxDist) != null;
	}

	public static boolean isTargetNear(ServerLevel level, BlockPos pos, double maxDist) {
		return findNearestTarget(level, pos, maxDist) != null;
	}

	public static boolean isTargetNearWith(ServerLevel level, double x, double y, double z, double maxDist, Predicate<PlayerDreamsConfig> condition) {
		ServerPlayer target = findNearestTarget(level, x, y, z, maxDist);
		if (target == null) {
			return false;
		}
		return condition.test(getServerConfigOrVanilla(target.getUUID()));
	}

	public static boolean isTargetNearWith(ServerLevel level, Vec3 pos, double maxDist, Predicate<PlayerDreamsConfig> condition) {
		return pos != null && isTargetNearWith(level, pos.x, pos.y, pos.z, maxDist, condition);
	}

	public static boolean isTargetNearWith(ServerLevel level, BlockPos pos, double maxDist, Predicate<PlayerDreamsConfig> condition) {
		return pos != null && isTargetNearWith(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, maxDist, condition);
	}

	/**
	 * Lock-free worldgen-safe query: finds the nearest non-spectator player within {@code maxDist}
	 * in {@code dimension}, returning their UUID only if that nearest player is a target.
	 */
	public static @Nullable UUID findNearestTargetAsync(ResourceKey<Level> dimension, double x, double y, double z, double maxDist) {
		if (dimension == null) {
			return null;
		}
		List<PlayerPosSnapshot> snap = playerPosSnapshots;
		double maxDistSq = maxDist < 0.0 ? Double.MAX_VALUE : maxDist * maxDist;
		double bestDistSq = Double.MAX_VALUE;
		PlayerPosSnapshot best = null;
		for (PlayerPosSnapshot entry : snap) {
			if (!dimension.equals(entry.dimension())) {
				continue;
			}
			double dx = entry.x() - x;
			double dy = entry.y() - y;
			double dz = entry.z() - z;
			double distSq = dx * dx + dy * dy + dz * dz;
			if (distSq < maxDistSq && distSq < bestDistSq) {
				bestDistSq = distSq;
				best = entry;
			}
		}
		return (best != null && best.target()) ? best.uuid() : null;
	}

	public static @Nullable PlayerDreamsConfig findNearestTargetConfigAsync(ResourceKey<Level> dimension, double x, double y, double z, double maxDist) {
		UUID target = findNearestTargetAsync(dimension, x, y, z, maxDist);
		return target == null ? null : getServerConfigIfTarget(target);
	}

	// =========================================================================
	// Module Callback Hooks & Network Sync Dispatch
	// =========================================================================
	public static void registerPlayerStateListener(Consumer<ServerPlayer> listener) {
		if (listener != null) {
			PLAYER_STATE_LISTENERS.add(listener);
		}
	}

	public static void registerConfigInvalidationListener(Consumer<UUID> listener) {
		if (listener != null) {
			CONFIG_INVALIDATION_LISTENERS.add(listener);
		}
	}

	public static void registerLootCatalogProvider(Function<MinecraftServer, List<LootTableSummaryDto>> provider) {
		lootCatalogProvider = provider;
	}

	private static void notifyPlayerState(ServerPlayer player) {
		for (Consumer<ServerPlayer> listener : PLAYER_STATE_LISTENERS) {
			listener.accept(player);
		}
	}

	private static void notifyConfigInvalidated(UUID uuid) {
		for (Consumer<UUID> listener : CONFIG_INVALIDATION_LISTENERS) {
			listener.accept(uuid);
		}
	}

	public static void syncAuthStateToPlayer(MinecraftServer server, ServerPlayer player) {
		boolean target = isTarget(player.getUUID());
		boolean multiplayerOrPublished = server.isDedicatedServer() || server.isPublished();
		boolean singleplayerSolo = !multiplayerOrPublished && target && server.isSingleplayerOwner(player.nameAndId());
		String displayName = player.getGameProfile().name();
		DreamsModNetworking.sendAuthState(player, target, singleplayerSolo, multiplayerOrPublished, displayName);
	}

	public static void broadcastAuthStateAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			syncAuthStateToPlayer(server, player);
		}
	}

	public static void syncLootCatalogToPlayer(MinecraftServer server, ServerPlayer player) {
		if (player == null || !isTarget(player.getUUID())) {
			return;
		}
		Function<MinecraftServer, List<LootTableSummaryDto>> provider = lootCatalogProvider;
		List<LootTableSummaryDto> catalog = provider != null ? provider.apply(server) : List.of();
		List<Identifier> smeltableIds = SmeltableItemCatalog.collectFromServer(server);
		DreamsModNetworking.sendLootCatalog(player, catalog == null ? List.of() : catalog, smeltableIds);
	}

	public static void broadcastLootCatalogAll(MinecraftServer server) {
		Function<MinecraftServer, List<LootTableSummaryDto>> provider = lootCatalogProvider;
		List<LootTableSummaryDto> catalog = provider != null ? provider.apply(server) : List.of();
		List<Identifier> smeltableIds = SmeltableItemCatalog.collectFromServer(server);
		List<LootTableSummaryDto> safeCatalog = catalog == null ? List.of() : catalog;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (isTarget(player.getUUID())) {
				DreamsModNetworking.sendLootCatalog(player, safeCatalog, smeltableIds);
			}
		}
	}
}
