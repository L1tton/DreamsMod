package com.l1tton.dreamsmod.feature.evidence;

import com.l1tton.dreamsmod.config.ItemReappearConfig;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.network.DreamsModNetworking;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Implements two strictly isolated server-side Evidence systems for target players:
 * <ol>
 *   <li>Evidence 2.5 (4 instant container-close anomalies governed by {@code close_prob}):
 *     position shift, view angle shift, world gameTime + MC 26.4 WorldClocks jump, and visual/F3 jump.</li>
 *   <li>Evidence 2.6.6 ({@link ItemReappearConfig}, governed independently by {@code itemReappear.prob()}):
 *     <ul>
 *       <li>Furnace result rollback (furnace / blast furnace / smoker): captures full pre-take furnace
 *           state before result extraction (including freshly smelted items) and restores it on next open.</li>
 *       <li>Generic persistent container last-taken item reappearance (mutually exclusive with furnaces,
 *           retaining persistent-container whitelist and single-slot + container-wide net-loss anti-dupe).</li>
 *     </ul>
 *   </li>
 * </ol>
 */
public final class CloseAnomalyTracker {
	private CloseAnomalyTracker() {
	}

	public record FurnaceClickPreState(
		AbstractFurnaceBlockEntity furnace,
		ItemStack preInput,
		ItemStack preFuel,
		ItemStack preResult,
		int litTimeRemaining,
		int litTotalTime,
		int cookingTimer,
		int cookingTotalTime,
		float speedMultiplier
	) {
	}

	public static final class CloseAnomalySession {
		final AbstractContainerMenu menu;
		final @Nullable AbstractFurnaceBlockEntity furnace;
		final List<Slot> externalSlots;
		final List<ItemStack> initialStacks;
		final @Nullable EnderChestBlockEntity capturedEnderChest;

		FurnaceRollbackDuck.@Nullable FurnaceRollbackSnapshot lastFurnaceTake;

		int lastTakenExternalIndex = -1;
		ItemStack lastTakenSample = ItemStack.EMPTY;
		int lastTakenCount = 0;

		CloseAnomalySession(AbstractContainerMenu menu, AbstractFurnaceBlockEntity furnace) {
			this.menu = menu;
			this.furnace = furnace;
			this.externalSlots = List.of();
			this.initialStacks = List.of();
			this.capturedEnderChest = null;
		}

		CloseAnomalySession(
			AbstractContainerMenu menu,
			List<Slot> externalSlots,
			List<ItemStack> initialStacks,
			@Nullable EnderChestBlockEntity capturedEnderChest
		) {
			this.menu = menu;
			this.furnace = null;
			this.externalSlots = externalSlots;
			this.initialStacks = initialStacks;
			this.capturedEnderChest = capturedEnderChest;
		}
	}

	public record PendingCloseContext(
		@Nullable CloseAnomalySession session,
		boolean enderChestRemovedBeforeClose
	) {
	}

	/**
	 * Called at the HEAD of {@code ServerPlayer.initMenu(AbstractContainerMenu)} — strictly BEFORE
	 * {@code container.setSynchronizer(...)} transmits initial slots and {@code ContainerData} to the client.
	 * Consumes and applies any pending furnace rollback for authorized target players only.
	 */
	public static void beforeInitMenu(ServerPlayer player, AbstractContainerMenu menu) {
		if (menu == player.inventoryMenu || !(menu instanceof AbstractFurnaceMenu furnaceMenu)) {
			return;
		}
		if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return;
		}
		AbstractFurnaceBlockEntity furnace = resolveAliveFurnace(furnaceMenu);
		if (furnace == null || !(furnace instanceof FurnaceRollbackDuck duck)) {
			return;
		}
		FurnaceRollbackDuck.FurnaceRollbackSnapshot snap = duck.dreamsmod$takePendingFurnaceRollback(player.getUUID());
		if (snap == null) {
			return;
		}
		if (!cfg.getItemReappear().matchesFurnaceItem(snap.itemId())) {
			return;
		}

		// Write directly into furnace.items to bypass FurnaceResultSlot.mayPlace() == false
		// and avoid AbstractFurnaceBlockEntity.setItem(0, ...) resetting cookingTimer to 0.
		furnace.items.set(0, snap.preInput().copy());
		furnace.items.set(1, snap.preFuel().copy());
		furnace.items.set(2, snap.preResult().copy());
		furnace.litTimeRemaining = snap.litTimeRemaining();
		furnace.litTotalTime = snap.litTotalTime();
		furnace.cookingTimer = snap.cookingTimer();
		furnace.cookingTotalTime = snap.cookingTotalTime();
		furnace.speedMultiplier = snap.speedMultiplier();

		if (furnace.getLevel() instanceof ServerLevel serverLevel) {
			BlockPos pos = furnace.getBlockPos();
			BlockState state = serverLevel.getBlockState(pos);
			boolean shouldBeLit = furnace.litTimeRemaining > 0;
			if (state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT) != shouldBeLit) {
				serverLevel.setBlockAndUpdate(pos, state.setValue(AbstractFurnaceBlock.LIT, shouldBeLit));
			}
		}
		furnace.setChanged();
	}

	/**
	 * Called at the TAIL of {@code ServerPlayer.initMenu(AbstractContainerMenu)}.
	 * Opens either a furnace-tracking session or a mutually exclusive persistent external container session.
	 */
	public static void onInitMenu(ServerPlayer player, AbstractContainerMenu menu) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return;
		}
		if (menu == player.inventoryMenu || !TargetPlayerManager.isEffectiveTarget(player)) {
			duck.dreamsmod$setCloseSession(null);
			return;
		}

		// Branch A: Furnace / Blast Furnace / Smoker (strictly separate from generic containers)
		if (menu instanceof AbstractFurnaceMenu furnaceMenu) {
			AbstractFurnaceBlockEntity furnace = resolveAliveFurnace(furnaceMenu);
			duck.dreamsmod$setCloseSession(furnace != null ? new CloseAnomalySession(menu, furnace) : null);
			return;
		}

		// Branch B: Other persistent external containers
		List<Slot> externalSlots = new ArrayList<>();
		List<ItemStack> initialStacks = new ArrayList<>();
		EnderChestBlockEntity capturedEnderChest = null;

		for (Slot slot : menu.slots) {
			if (isPersistentExternalSlot(menu, slot, player)) {
				externalSlots.add(slot);
				initialStacks.add(slot.getItem().copy());
				if (capturedEnderChest == null && slot.container instanceof PlayerEnderChestContainer enderContainer) {
					capturedEnderChest = enderContainer.activeChest;
				}
			}
		}

		if (externalSlots.isEmpty()) {
			duck.dreamsmod$setCloseSession(null);
		} else {
			duck.dreamsmod$setCloseSession(new CloseAnomalySession(menu, externalSlots, initialStacks, capturedEnderChest));
		}
	}

	public static void onDoCloseContainerTail(ServerPlayer player) {
		if (player instanceof ContainerCloseTrackerDuck duck) {
			duck.dreamsmod$setCloseSession(null);
		}
	}

	// =========================================================================
	// Furnace Slot-2 Pre-Take Snapshot Capture (supports freshly smelted items)
	// =========================================================================
	public static @Nullable FurnaceClickPreState captureFurnaceClickSnapshot(ServerPlayer player) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return null;
		}
		CloseAnomalySession session = duck.dreamsmod$getCloseSession();
		if (session == null || session.furnace == null || session.menu != player.containerMenu) {
			return null;
		}
		if (!(player.containerMenu instanceof AbstractFurnaceMenu)) {
			return null;
		}
		AbstractFurnaceBlockEntity furnace = session.furnace;
		if (!isContainerAlive(player, furnace)) {
			return null;
		}
		ItemStack beforeResult = furnace.getItem(AbstractFurnaceMenu.RESULT_SLOT);
		if (beforeResult.isEmpty()) {
			return null;
		}
		return new FurnaceClickPreState(
			furnace,
			furnace.getItem(AbstractFurnaceMenu.INGREDIENT_SLOT).copy(),
			furnace.getItem(AbstractFurnaceMenu.FUEL_SLOT).copy(),
			beforeResult.copy(),
			furnace.litTimeRemaining,
			furnace.litTotalTime,
			furnace.cookingTimer,
			furnace.cookingTotalTime,
			furnace.speedMultiplier
		);
	}

	public static void recordFurnaceResultTake(ServerPlayer player, @Nullable FurnaceClickPreState pre) {
		if (pre == null || !(player instanceof ContainerCloseTrackerDuck duck)) {
			return;
		}
		CloseAnomalySession session = duck.dreamsmod$getCloseSession();
		if (session == null || session.furnace != pre.furnace() || session.menu != player.containerMenu) {
			return;
		}
		if (!isContainerAlive(player, pre.furnace())) {
			return;
		}
		ItemStack beforeResult = pre.preResult();
		if (beforeResult.isEmpty()) {
			return;
		}
		ItemStack afterResult = pre.furnace().getItem(AbstractFurnaceMenu.RESULT_SLOT);
		boolean tookResult = !ItemStack.isSameItemSameComponents(beforeResult, afterResult)
			|| afterResult.getCount() < beforeResult.getCount();
		if (!tookResult) {
			return;
		}
		if (!TargetPlayerManager.isEffectiveTarget(player)) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return;
		}
		Identifier itemId = BuiltInRegistries.ITEM.getKey(beforeResult.getItem());
		if (itemId == null || !cfg.getItemReappear().matchesFurnaceItem(itemId)) {
			return;
		}
		session.lastFurnaceTake = new FurnaceRollbackDuck.FurnaceRollbackSnapshot(
			itemId,
			pre.preInput(),
			pre.preFuel(),
			beforeResult,
			pre.litTimeRemaining(),
			pre.litTotalTime(),
			pre.cookingTimer(),
			pre.cookingTotalTime(),
			pre.speedMultiplier()
		);
	}

	// =========================================================================
	// Generic Persistent Container Click Diff (mutually exclusive with furnace)
	// =========================================================================
	public static ItemStack @Nullable [] captureExternalSlotSnapshot(ServerPlayer player) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return null;
		}
		CloseAnomalySession session = duck.dreamsmod$getCloseSession();
		if (session == null || session.furnace != null || session.externalSlots.isEmpty() || session.menu != player.containerMenu) {
			return null;
		}
		int n = session.externalSlots.size();
		ItemStack[] snapshot = new ItemStack[n];
		for (int i = 0; i < n; i++) {
			snapshot[i] = session.externalSlots.get(i).getItem().copy();
		}
		return snapshot;
	}

	public static void recordExternalSlotDiff(ServerPlayer player, ItemStack @Nullable [] beforeStacks) {
		if (beforeStacks == null || !(player instanceof ContainerCloseTrackerDuck duck)) {
			return;
		}
		CloseAnomalySession session = duck.dreamsmod$getCloseSession();
		if (session == null || session.furnace != null || session.menu != player.containerMenu) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return;
		}
		ItemReappearConfig reappear = cfg.getItemReappear();
		if (!reappear.containerEnabled()) {
			return;
		}

		int n = Math.min(beforeStacks.length, session.externalSlots.size());
		for (int i = 0; i < n; i++) {
			ItemStack before = beforeStacks[i];
			if (before.isEmpty()) {
				continue;
			}
			ItemStack after = session.externalSlots.get(i).getItem();
			// Exclude in-place bundle insertion/extraction that mutates BUNDLE_CONTENTS without removing the bundle
			if (!after.isEmpty()
				&& before.is(after.getItem())
				&& before.has(DataComponents.BUNDLE_CONTENTS)
				&& before.getCount() == after.getCount()) {
				continue;
			}

			int taken = 0;
			if (!ItemStack.isSameItemSameComponents(before, after)) {
				taken = before.getCount();
			} else if (after.getCount() < before.getCount()) {
				taken = before.getCount() - after.getCount();
			}

			if (taken > 0) {
				Identifier itemId = BuiltInRegistries.ITEM.getKey(before.getItem());
				if (reappear.matchesContainerItem(itemId)) {
					session.lastTakenExternalIndex = i;
					session.lastTakenSample = before.copyWithCount(1);
					session.lastTakenCount = taken;
				}
			}
		}
	}

	/**
	 * Must run immediately BEFORE {@code player.doCloseContainer()} in {@code handleContainerClose}.
	 * Atomically takes and clears the pending session and snapshots ender chest liveness before {@code stopOpen()}.
	 */
	public static @Nullable PendingCloseContext beforeActiveClose(ServerPlayer player) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return null;
		}
		CloseAnomalySession session = duck.dreamsmod$takeCloseSession();
		if (session == null) {
			return null;
		}
		boolean enderRemoved = session.capturedEnderChest != null && session.capturedEnderChest.isRemoved();
		return new PendingCloseContext(session, enderRemoved);
	}

	/**
	 * Must run immediately AFTER {@code player.doCloseContainer()} in {@code handleContainerClose}.
	 * Evaluates Evidence 2.5 (close_prob) and Evidence 2.6.6 (itemReappear.prob) independently.
	 */
	public static void afterActiveClose(ServerPlayer player, @Nullable PendingCloseContext ctx) {
		if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return;
		}
		RandomSource random = player.getRandom();

		// =====================================================================
		// Track 1: Evidence 2.5 — 4 instant close anomalies (close_prob)
		// =====================================================================
		double closeProb = cfg.getDouble("close_prob");
		if (closeProb > 0.0 && (closeProb >= 1.0 || random.nextDouble() < closeProb)) {
			// 1 & 2. Subtle position + view rotation shift via relative teleport (excluding ROTATE_DELTA)
			boolean doPos = cfg.getBool("close_pos");
			boolean doRot = cfg.getBool("close_rot");
			double dx = 0.0;
			double dz = 0.0;
			if (doPos && !player.isPassenger()) {
				for (int attempt = 0; attempt < 4; attempt++) {
					double angle = random.nextDouble() * Math.PI * 2.0;
					double dist = 0.03 + random.nextDouble() * 0.09;
					double candX = Math.cos(angle) * dist;
					double candZ = Math.sin(angle) * dist;
					if (player.level().noCollision(player, player.getBoundingBox().move(candX, 0.0, candZ))) {
						dx = candX;
						dz = candZ;
						break;
					}
				}
			}

			float dYaw = 0.0F;
			float dPitch = 0.0F;
			if (doRot) {
				dYaw = (random.nextBoolean() ? 1.0F : -1.0F) * (0.4F + random.nextFloat() * 1.4F);
				dPitch = (random.nextBoolean() ? 1.0F : -1.0F) * (0.4F + random.nextFloat() * 1.4F);
			}

			if (dx != 0.0 || dz != 0.0 || dYaw != 0.0F || dPitch != 0.0F) {
				player.connection.teleport(
					new PositionMoveRotation(new Vec3(dx, 0.0, dz), Vec3.ZERO, dYaw, dPitch),
					EnumSet.complementOf(EnumSet.of(Relative.ROTATE_DELTA))
				);
			}

			// 3. World time + 26.4 WorldClocks dual-track shift (200..600 ticks)
			if (cfg.getBool("close_time")) {
				int deltaTicks = 200 + random.nextInt(401);
				MinecraftServer server = player.level().getServer();
				ServerLevelData overworldData = server.getWorldData().overworldData();
				overworldData.setGameTime(overworldData.getGameTime() + deltaTicks);
				Holder<WorldClock> overworldClock = server.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
				Holder<WorldClock> endClock = server.registryAccess().getOrThrow(WorldClocks.THE_END);
				server.clockManager().addTicks(overworldClock, deltaTicks);
				server.clockManager().addTicks(endClock, deltaTicks);
			}

			// 4. Visual jump (HUD/Cloud/Glint) + compact F3 Yaw single-frame unwind
			boolean jumpVis = cfg.getBool("close_vis");
			DreamsModNetworking.sendVisualJump(player, jumpVis, true);
		}

		// =====================================================================
		// Track 2: Evidence 2.6.6 — Furnace & Container Item Reappearance
		// =====================================================================
		if (ctx == null || ctx.session() == null) {
			return;
		}
		ItemReappearConfig reappear = cfg.getItemReappear();
		double reappearProb = reappear.prob();
		if (reappearProb <= 0.0) {
			return;
		}

		CloseAnomalySession session = ctx.session();
		if (session.furnace != null) {
			// Furnace branch: bind pre-take snapshot to furnace for restoration on target's next open
			FurnaceRollbackDuck.FurnaceRollbackSnapshot snap = session.lastFurnaceTake;
			if (snap != null
				&& isContainerAlive(player, session.furnace)
				&& session.furnace instanceof FurnaceRollbackDuck duck
				&& TargetPlayerManager.isEffectiveTarget(player)
				&& reappear.matchesFurnaceItem(snap.itemId())
				&& (reappearProb >= 1.0 || random.nextDouble() < reappearProb)) {
				duck.dreamsmod$putPendingFurnaceRollback(player.getUUID(), snap);
			}
		} else if (!ctx.enderChestRemovedBeforeClose() && !session.lastTakenSample.isEmpty()) {
			// Generic persistent container branch (mutually exclusive with furnaces)
			Identifier takenId = BuiltInRegistries.ITEM.getKey(session.lastTakenSample.getItem());
			if (reappear.containerEnabled()
				&& reappear.matchesContainerItem(takenId)
				&& (reappearProb >= 1.0 || random.nextDouble() < reappearProb)) {
				tryRestoreLastTakenItem(player, session);
			}
		}
	}

	private static void tryRestoreLastTakenItem(ServerPlayer player, CloseAnomalySession session) {
		int idx = session.lastTakenExternalIndex;
		if (idx < 0 || idx >= session.externalSlots.size() || session.lastTakenSample.isEmpty() || session.lastTakenCount <= 0) {
			return;
		}
		if (!isSessionContainerStillAlive(player, session)) {
			return;
		}

		Slot origSlot = session.externalSlots.get(idx);
		ItemStack initialSlotStack = session.initialStacks.get(idx);
		ItemStack sample = session.lastTakenSample;

		// Check (1): Taken item must match what was originally in that slot at menu open
		if (initialSlotStack.isEmpty() || !ItemStack.isSameItemSameComponents(sample, initialSlotStack)) {
			return;
		}

		// Check (2): Single-slot net loss must be positive
		ItemStack currentOrig = origSlot.getItem();
		int currentSameInSlot = ItemStack.isSameItemSameComponents(currentOrig, sample) ? currentOrig.getCount() : 0;
		int slotNetLoss = initialSlotStack.getCount() - currentSameInSlot;
		if (slotNetLoss <= 0) {
			return;
		}

		// Check (3): Container-wide net loss across ALL external persistent slots must be positive
		// (blocks moving item from slot A -> slot B inside the same chest to duplicate it)
		int sumInitial = 0;
		int sumCurrent = 0;
		for (int i = 0; i < session.externalSlots.size(); i++) {
			ItemStack init = session.initialStacks.get(i);
			if (!init.isEmpty() && ItemStack.isSameItemSameComponents(init, sample)) {
				sumInitial += init.getCount();
			}
			ItemStack cur = session.externalSlots.get(i).getItem();
			if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, sample)) {
				sumCurrent += cur.getCount();
			}
		}
		int totalContainerNetLoss = sumInitial - sumCurrent;
		if (totalContainerNetLoss <= 0) {
			return;
		}

		int remaining = Math.min(session.lastTakenCount, Math.min(slotNetLoss, totalContainerNetLoss));
		if (remaining <= 0) {
			return;
		}

		ItemStack probe = sample.copyWithCount(1);

		// Step 1: Restore into original slot if empty or mergeable same item
		if (canSafelyPlaceInSlot(origSlot, probe)) {
			int maxStack = origSlot.getMaxStackSize(probe);
			if (currentOrig.isEmpty()) {
				int put = Math.min(remaining, maxStack);
				if (put > 0) {
					origSlot.set(sample.copyWithCount(put));
					origSlot.container.setChanged();
					remaining -= put;
				}
			} else if (ItemStack.isSameItemSameComponents(currentOrig, sample) && currentOrig.getCount() < maxStack) {
				int put = Math.min(remaining, maxStack - currentOrig.getCount());
				if (put > 0) {
					origSlot.set(currentOrig.copyWithCount(currentOrig.getCount() + put));
					origSlot.container.setChanged();
					remaining -= put;
				}
			}
		}

		// Step 2a: Overflow into first mergeable same-item external slot
		if (remaining > 0) {
			for (Slot other : session.externalSlots) {
				if (other == origSlot) {
					continue;
				}
				ItemStack cur = other.getItem();
				if (!cur.isEmpty() && ItemStack.isSameItemSameComponents(cur, sample) && canSafelyPlaceInSlot(other, probe)) {
					int maxStack = other.getMaxStackSize(probe);
					int put = Math.min(remaining, maxStack - cur.getCount());
					if (put > 0) {
						other.set(cur.copyWithCount(cur.getCount() + put));
						other.container.setChanged();
						remaining -= put;
						if (remaining <= 0) {
							break;
						}
					}
				}
			}
		}

		// Step 2b: Overflow into first empty valid external slot (never overwrite newly placed items)
		if (remaining > 0) {
			for (Slot other : session.externalSlots) {
				if (other == origSlot) {
					continue;
				}
				if (other.getItem().isEmpty() && canSafelyPlaceInSlot(other, probe)) {
					int maxStack = other.getMaxStackSize(probe);
					int put = Math.min(remaining, maxStack);
					if (put > 0) {
						other.set(sample.copyWithCount(put));
						other.container.setChanged();
						remaining -= put;
						if (remaining <= 0) {
							break;
						}
					}
				}
			}
		}
	}

	private static @Nullable AbstractFurnaceBlockEntity resolveAliveFurnace(AbstractFurnaceMenu furnaceMenu) {
		if (furnaceMenu.slots.size() <= AbstractFurnaceMenu.RESULT_SLOT) {
			return null;
		}
		Slot resultSlot = furnaceMenu.getSlot(AbstractFurnaceMenu.RESULT_SLOT);
		if (resultSlot.container instanceof AbstractFurnaceBlockEntity furnace
			&& !furnace.isRemoved()
			&& furnace.getLevel() != null
			&& furnace.getLevel().getBlockEntity(furnace.getBlockPos()) == furnace) {
			return furnace;
		}
		return null;
	}

	private static boolean canSafelyPlaceInSlot(Slot slot, ItemStack probe) {
		if (!slot.isActive()) {
			return false;
		}
		if (slot.container instanceof CrafterBlockEntity crafter && crafter.isSlotDisabled(slot.getContainerSlot())) {
			return false;
		}
		return slot.mayPlace(probe);
	}

	private static boolean isPersistentExternalSlot(AbstractContainerMenu menu, Slot slot, Player player) {
		if (slot.container == player.getInventory()) {
			return false;
		}
		if (menu instanceof AbstractMountInventoryMenu) {
			return true;
		}
		return isPersistentContainer(slot.container);
	}

	private static boolean isPersistentContainer(Container container) {
		if (container instanceof BlockEntity) {
			return true;
		}
		if (container instanceof CompoundContainer compound) {
			return isPersistentContainer(compound.container1) && isPersistentContainer(compound.container2);
		}
		if (container instanceof PlayerEnderChestContainer) {
			return true;
		}
		return container instanceof ContainerEntity;
	}

	private static boolean isSessionContainerStillAlive(ServerPlayer player, CloseAnomalySession session) {
		if (session.menu instanceof AbstractMountInventoryMenu mountMenu) {
			Entity mount = mountMenu.mount;
			return mount != null && mount.isAlive() && !mount.isRemoved();
		}
		for (Slot slot : session.externalSlots) {
			if (!isContainerAlive(player, slot.container)) {
				return false;
			}
		}
		return true;
	}

	private static boolean isContainerAlive(ServerPlayer player, Container container) {
		if (container instanceof BlockEntity be) {
			return !be.isRemoved()
				&& be.getLevel() != null
				&& be.getLevel().getBlockEntity(be.getBlockPos()) == be;
		}
		if (container instanceof CompoundContainer compound) {
			return isContainerAlive(player, compound.container1) && isContainerAlive(player, compound.container2);
		}
		if (container instanceof ContainerEntity ce) {
			if (ce.isRemoved()) {
				return false;
			}
			return !(ce instanceof Entity entity) || entity.isAlive();
		}
		if (container instanceof PlayerEnderChestContainer) {
			return player.isAlive() && !player.isRemoved();
		}
		return false;
	}
}
