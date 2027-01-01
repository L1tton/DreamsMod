package com.l1tton.dreamsmod.mixin.evidence;

import com.l1tton.dreamsmod.feature.evidence.CloseAnomalyTracker;
import com.l1tton.dreamsmod.feature.evidence.ContainerCloseTrackerDuck;
import com.l1tton.dreamsmod.feature.evidence.EndSpikeXpHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Evidence 2.5 (container open/close session lifecycle) & Evidence 2.6.1 (End obsidian pillar 100 XP reset).
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEvidenceMixin implements ContainerCloseTrackerDuck {
	@Unique
	private CloseAnomalyTracker.@Nullable CloseAnomalySession dreamsmod$closeSession;

	@Unique
	private boolean dreamsmod$inEndSpikeZone;

	@Override
	public CloseAnomalyTracker.@Nullable CloseAnomalySession dreamsmod$getCloseSession() {
		return this.dreamsmod$closeSession;
	}

	@Override
	public void dreamsmod$setCloseSession(CloseAnomalyTracker.@Nullable CloseAnomalySession session) {
		this.dreamsmod$closeSession = session;
	}

	@Override
	public CloseAnomalyTracker.@Nullable CloseAnomalySession dreamsmod$takeCloseSession() {
		CloseAnomalyTracker.CloseAnomalySession current = this.dreamsmod$closeSession;
		this.dreamsmod$closeSession = null;
		return current;
	}

	@Override
	public boolean dreamsmod$isInEndSpikeZone() {
		return this.dreamsmod$inEndSpikeZone;
	}

	@Override
	public void dreamsmod$setInEndSpikeZone(boolean inZone) {
		this.dreamsmod$inEndSpikeZone = inZone;
	}

	@Inject(method = "initMenu", at = @At("HEAD"))
	private void dreamsmod$beforeInitMenu(AbstractContainerMenu container, CallbackInfo ci) {
		CloseAnomalyTracker.beforeInitMenu((ServerPlayer) (Object) this, container);
	}

	@Inject(method = "initMenu", at = @At("TAIL"))
	private void dreamsmod$onInitMenu(AbstractContainerMenu container, CallbackInfo ci) {
		CloseAnomalyTracker.onInitMenu((ServerPlayer) (Object) this, container);
	}

	@Inject(method = "doCloseContainer", at = @At("TAIL"))
	private void dreamsmod$onDoCloseContainer(CallbackInfo ci) {
		CloseAnomalyTracker.onDoCloseContainerTail((ServerPlayer) (Object) this);
	}

	@Inject(
		method = "doTick",
		at = @At(
			value = "FIELD",
			target = "Lnet/minecraft/server/level/ServerPlayer;lastRecordedExperience:I",
			opcode = Opcodes.GETFIELD,
			ordinal = 0
		)
	)
	private void dreamsmod$tickEndSpikeXpReset(CallbackInfo ci) {
		EndSpikeXpHandler.tick((ServerPlayer) (Object) this);
	}
}
