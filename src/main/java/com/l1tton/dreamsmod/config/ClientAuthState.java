package com.l1tton.dreamsmod.config;

public enum ClientAuthState {
	SINGLEPLAYER,
	MULTIPLAYER_TARGET,
	MULTIPLAYER_READONLY;

	public boolean canEdit() {
		return this != MULTIPLAYER_READONLY;
	}

	public boolean isAuthorized() {
		return this != MULTIPLAYER_READONLY;
	}
}
