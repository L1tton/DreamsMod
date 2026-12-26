package com.l1tton.dreamsmod.client.gui.screen;

import com.l1tton.dreamsmod.client.gui.DreamUiStyle;
import com.l1tton.dreamsmod.client.gui.GuiClientBootstrap;
import com.l1tton.dreamsmod.client.network.DreamsModClientNetworking;
import com.l1tton.dreamsmod.config.ClientAuthState;
import com.l1tton.dreamsmod.config.ClientConfigBridge;
import com.l1tton.dreamsmod.config.loot.LootTableSummaryDto;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Base Litematica-style translucent overlay screen for DreamsMod.
 * Polls volatile auth-state and loot-catalog references in {@link #tick()} to stay synchronized
 * with live S2C updates without leaking listeners, enforces immediate closure if the server
 * becomes unmodded/disconnected, and discards uncommitted drafts on revocation.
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

	public boolean isCapturingKey() {
		return false;
	}

	protected boolean isTextInputFocused() {
		GuiEventListener current = this.getFocused();
		while (current != null) {
			if (current instanceof EditBox) {
				return true;
			}
			if (current instanceof ContainerEventHandler container) {
				current = container.getFocused();
			} else {
				break;
			}
		}
		return false;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics) {
		graphics.fillGradient(0, 0, this.width, this.height, DreamUiStyle.SCREEN_BG_TOP, DreamUiStyle.SCREEN_BG_BOTTOM);
	}

	@Override
	public void tick() {
		super.tick();
		if (!DreamsModClientNetworking.isServerModReady(this.minecraft)) {
			this.discardPendingEdits();
			this.minecraft.gui.setScreen(null);
			return;
		}
		ClientAuthState currentAuth = ClientConfigBridge.getAuthState();
		String currentName = ClientConfigBridge.getAuthDisplayName();
		List<LootTableSummaryDto> currentCatalog = ClientConfigBridge.getLootCatalog();

		boolean authChanged = currentAuth != this.observedAuthState || !java.util.Objects.equals(currentName, this.observedAuthName);
		boolean catalogChanged = currentCatalog != this.observedLootCatalog;

		if (authChanged) {
			this.observedAuthState = currentAuth;
			this.observedAuthName = currentName;
			if (!currentAuth.isAuthorized()) {
				this.discardPendingEdits();
			}
			this.onAuthStateChanged();
		}
		if (catalogChanged) {
			this.observedLootCatalog = currentCatalog;
			this.onLootCatalogChanged();
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!this.isCapturingKey()
			&& !this.isTextInputFocused()
			&& GuiClientBootstrap.openPanelKey != null
			&& GuiClientBootstrap.openPanelKey.matches(event)) {
			this.minecraft.gui.setScreen(null);
			return true;
		}
		return super.keyPressed(event);
	}

	protected void onAuthStateChanged() {
		this.rebuildWidgets();
	}

	protected void onLootCatalogChanged() {
	}

	protected void flushPendingEdits() {
	}

	protected void discardPendingEdits() {
	}

	@Override
	public void removed() {
		if (DreamUiStyle.isReadOnlyLocked()) {
			this.discardPendingEdits();
		} else {
			this.flushPendingEdits();
		}
		super.removed();
	}
}
