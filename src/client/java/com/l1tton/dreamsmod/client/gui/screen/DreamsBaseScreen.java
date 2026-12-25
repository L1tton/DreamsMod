package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.config.ClientAuthState;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Base Litematica-style translucent overlay screen for DreamsMod.
 * Polls volatile auth-state and loot-catalog references in {@link #tick()} to stay synchronized
 * with live S2C updates without leaking listeners.
 */
public abstract class DreamsBaseScreen extends Screen {
	private ClientAuthState observedAuthState;
	private String observedAuthName;
	private List<LootTableSummaryDto> observedLootCatalog;

	protected DreamsBaseScreen(Component title) {
		super(title);
		this.observedAuthState = ClientConfigBridge.getAuthState();
		this.observedAuthName = ClientConfigBridge.getAuthDisplayName();
		this.observedLootCatalog = ClientConfigBridge.getLootCatalog();
	}

	@Override
	public boolean isInGameUi() {
		return true;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		graphics.fillGradient(0, 0, this.width, this.height, DreamUiStyle.SCREEN_BG_TOP, DreamUiStyle.SCREEN_BG_BOTTOM);
	}

	@Override
	public void tick() {
		super.tick();
		ClientAuthState currentAuth = ClientConfigBridge.getAuthState();
		String currentName = ClientConfigBridge.getAuthDisplayName();
		List<LootTableSummaryDto> currentCatalog = ClientConfigBridge.getLootCatalog();

		boolean authChanged = currentAuth != this.observedAuthState || !java.util.Objects.equals(currentName, this.observedAuthName);
		boolean catalogChanged = currentCatalog != this.observedLootCatalog;

		if (authChanged) {
			this.observedAuthState = currentAuth;
			this.observedAuthName = currentName;
			this.onAuthStateChanged();
		}
		if (catalogChanged) {
			this.observedLootCatalog = currentCatalog;
			this.onLootCatalogChanged();
		}
	}

	protected void onAuthStateChanged() {
		this.rebuildWidgets();
	}

	protected void onLootCatalogChanged() {
	}

	protected void flushPendingEdits() {
	}

	@Override
	public void removed() {
		this.flushPendingEdits();
		super.removed();
	}
}
