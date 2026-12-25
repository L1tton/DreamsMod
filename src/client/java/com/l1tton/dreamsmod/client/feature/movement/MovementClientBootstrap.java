package com.l1tton.dreamsmod.client.feature.movement;

import com.l1tton.dreamsmod.client.feature.combat.AimAssistController;
import com.l1tton.dreamsmod.client.feature.combat.AutoAttackController;
import com.l1tton.dreamsmod.config.ClientConfigBridge;

/**
 * Client bootstrap for the {@code move-combat} module.
 * Invoked once during {@code DreamsModClient.onInitializeClient()}.
 */
public final class MovementClientBootstrap {
	private MovementClientBootstrap() {
	}

	public static void initClient() {
		ClientConfigBridge.addClientChangeListener(() -> {
			if (!ClientConfigBridge.isClientAuthorized() || !ClientConfigBridge.getConfig().getBool("aim_on")) {
				AimAssistController.reset();
			}
			if (!ClientConfigBridge.isClientAuthorized()
				|| "关闭".equals(ClientConfigBridge.getConfig().getCycle("auto_atk"))) {
				AutoAttackController.reset();
			}
		});
	}
}
