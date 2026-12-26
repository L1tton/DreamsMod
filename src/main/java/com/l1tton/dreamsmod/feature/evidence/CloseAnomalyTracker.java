package com.l1tton.dreamsmod.feature.evidence;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.network.DreamsModNetworking;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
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
import net.minecraft.world.inventory.AbstractMountInventoryMenu;
import net.minecraft.world.inventory.PlayerEnderChestContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Implements Evidence 2.5 (5 container/inventory close anomalies) strictly for target players:
 * 1) Subtle horizontal position shift (relative teleport excluding ROTATE_DELTA + noCollision check)
 * 2) Subtle view angle shift (Yaw/Pitch relative teleport)
 * 3) World gameTime + MC 26.4 WorldClocks dual-track jump (200..600 ticks)
 * 4) Last taken item reappearance with persistent-container whitelist & single-slot + container-wide net-loss anti-dupe
 * 5) S2C TriggerVisualJumpPayload for HUD/Cloud/Glint jump & compact F3 Yaw unwind
 */
public final class CloseAnomalyTracker {
	private CloseAnomalyTracker() {
	}

	public static final class CloseAnomalySession {
		final AbstractContainerMenu menu;
		final List<Slot> externalSlots;
		final List<ItemStack> initialStacks;
		final @Nullable EnderChestBlockEntity capturedEnderChest;
		int lastTakenExternalIndex = -1;
		ItemStack lastTakenSample = ItemStack.EMPTY;
		int lastTakenCount = 0;

		CloseAnomalySession(
			AbstractContainerMenu menu,
			List<Slot> externalSlots,
			List<ItemStack> initialStacks,
			@Nullable EnderChestBlockEntity capturedEnderChest
		) {
			this.menu = menu;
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
	 * Called at the tail of {@code ServerPlayer.initMenu(AbstractContainerMenu)}.
	 * Snapshots all external persistent container slots for target players.
	 */
	public static void onInitMenu(ServerPlayer player, AbstractContainerMenu menu) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return;
		}
		if (menu == player.inventoryMenu || !TargetPlayerManager.isEffectiveTarget(player)) {
			duck.dreamsmod$setCloseSession(null);
			return;
		}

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

	public static ItemStack @Nullable [] captureExternalSlotSnapshot(ServerPlayer player) {
		if (!(player instanceof ContainerCloseTrackerDuck duck)) {
			return null;
		}
		CloseAnomalySession session = duck.dreamsmod$getCloseSession();
		if (session == null || session.menu != player.containerMenu) {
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
		if (session == null || session.menu != player.containerMenu) {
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
				session.lastTakenExternalIndex = i;
				session.lastTakenSample = before.copyWithCount(1);
				session.lastTakenCount = taken;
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
	 */
	public static void afterActiveClose(ServerPlayer player, @Nullable PendingCloseContext ctx) {
		if (!player.isAlive() || player.isRemoved() || player.isSpectator()) {
			return;
		}
		PlayerDreamsConfig cfg = TargetPlayerManager.getServerConfigIfTarget(player.getUUID());
		if (cfg == null) {
			return;
		}

		double prob = cfg.getDouble("close_prob");
		if (prob <= 0.0) {
			return;
		}
		RandomSource random = player.getRandom();
		if (prob < 1.0 && random.nextDouble() >= prob) {
			return;
		}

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

		// 4. Last taken item rollback restoration with strict anti-duplication verification
		if (cfg.getBool("close_item") && ctx != null && ctx.session() != null && !ctx.enderChestRemovedBeforeClose()) {
			tryRestoreLastTakenItem(player, ctx.session());
		}

		// 5. Visual jump (HUD/Cloud/Glint) + compact F3 Yaw single-frame unwind
		boolean jumpVis = cfg.getBool("close_vis");
		DreamsModNetworking.sendVisualJump(player, jumpVis, true);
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
					remaining -= put;
				}
			} else if (ItemStack.isSameItemSameComponents(currentOrig, sample) && currentOrig.getCount() < maxStack) {
				int put = Math.min(remaining, maxStack - currentOrig.getCount());
				if (put > 0) {
					origSlot.set(currentOrig.copyWithCount(currentOrig.getCount() + put));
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
						remaining -= put;
						if (remaining <= 0) {
							break;
						}
					}
				}
			}
		}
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
