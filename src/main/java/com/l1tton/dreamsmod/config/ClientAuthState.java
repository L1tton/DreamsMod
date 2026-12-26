package com.l1tton.dreamsmod.config;

public enum ClientAuthState {
	UNMODDED_SERVER,
	SINGLEPLAYER,
	MULTIPLAYER_TARGET,
	MULTIPLAYER_READONLY;

	public boolean isServerModded() {
		return this != UNMODDED_SERVER;
	}

	public boolean canEdit() {
		return this == SINGLEPLAYER || this == MULTIPLAYER_TARGET;
	}

	public boolean isAuthorized() {
		return this == SINGLEPLAYER || this == MULTIPLAYER_TARGET;
	}
}
