package com.l1tton.dreamsmod.client;

import com.l1tton.dreamsmod.DreamsMod;
import net.fabricmc.api.ClientModInitializer;

public class DreamsModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		DreamsMod.LOGGER.info("DreamsMod client initialized.");
	}
}
