package com.l1tton.dreamsmod.feature.reach;

import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Synchronizes the five reach/vision/waypoint player attributes using transient {@link AttributeModifier}s.
 *
 * <ul>
 *   <li>Uses {@code ADD_VALUE} delta from vanilla player defaults ({@code 4.5}, {@code 3.0}, {@code 4.0},
 *       {@code 60000000.0}, {@code 60000000.0}) so Creative mode bonuses ({@code +0.5}/{@code +2.0}) and
 *       waypoint hide modifiers ({@code -100% ADD_MULTIPLIED_TOTAL}) stack cleanly.</li>
 *   <li>Removes transient modifiers whenever the player is not a target or the option equals vanilla default,
 *       guaranteeing clean restoration without polluting NBT and never zeroing {@code waypoint_*}.</li>
 * </ul>
 */
public final class ReachAttributeSync {
	private static final double EPS = 1.0E-6;

	public static final double VANILLA_BLOCK_REACH = 4.5;
	public static final double VANILLA_ENTITY_REACH = 3.0;
	public static final double VANILLA_CAMERA_DISTANCE = 4.0;
	public static final double VANILLA_WAYPOINT_RANGE = 6.0E7;

	private static final Identifier BLOCK_REACH_MOD_ID = Identifier.fromNamespaceAndPath("dreamsmod", "reach_block_interaction_range");
	private static final Identifier ENTITY_REACH_MOD_ID = Identifier.fromNamespaceAndPath("dreamsmod", "reach_entity_interaction_range");
	private static final Identifier CAMERA_DIST_MOD_ID = Identifier.fromNamespaceAndPath("dreamsmod", "reach_camera_distance");
	private static final Identifier WAYPOINT_TX_MOD_ID = Identifier.fromNamespaceAndPath("dreamsmod", "reach_waypoint_transmit_range");
	private static final Identifier WAYPOINT_RX_MOD_ID = Identifier.fromNamespaceAndPath("dreamsmod", "reach_waypoint_receive_range");

	private ReachAttributeSync() {
	}

	public static void syncAttributes(ServerPlayer player) {
		if (player == null) {
			return;
		}
		boolean isTarget = TargetPlayerManager.isTarget(player);
		PlayerDreamsConfig cfg = isTarget ? TargetPlayerManager.getServerConfigOrVanilla(player.getUUID()) : PlayerDreamsConfig.VANILLA_READONLY;

		syncDelta(player, Attributes.BLOCK_INTERACTION_RANGE, BLOCK_REACH_MOD_ID,
			isTarget ? cfg.getDouble("reach_block") : VANILLA_BLOCK_REACH, VANILLA_BLOCK_REACH);
		syncDelta(player, Attributes.ENTITY_INTERACTION_RANGE, ENTITY_REACH_MOD_ID,
			isTarget ? cfg.getDouble("reach_entity") : VANILLA_ENTITY_REACH, VANILLA_ENTITY_REACH);
		syncDelta(player, Attributes.CAMERA_DISTANCE, CAMERA_DIST_MOD_ID,
			isTarget ? cfg.getDouble("camera_distance") : VANILLA_CAMERA_DISTANCE, VANILLA_CAMERA_DISTANCE);
		syncDelta(player, Attributes.WAYPOINT_TRANSMIT_RANGE, WAYPOINT_TX_MOD_ID,
			isTarget ? cfg.getDouble("waypoint_transmit_range") : VANILLA_WAYPOINT_RANGE, VANILLA_WAYPOINT_RANGE);
		syncDelta(player, Attributes.WAYPOINT_RECEIVE_RANGE, WAYPOINT_RX_MOD_ID,
			isTarget ? cfg.getDouble("waypoint_receive_range") : VANILLA_WAYPOINT_RANGE, VANILLA_WAYPOINT_RANGE);
	}

	private static void syncDelta(
		ServerPlayer player,
		Holder<Attribute> attribute,
		Identifier modifierId,
		double configuredValue,
		double vanillaDefault
	) {
		AttributeInstance instance = player.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		double delta = configuredValue - vanillaDefault;
		if (Math.abs(delta) < EPS) {
			instance.removeModifier(modifierId);
		} else {
			instance.addOrUpdateTransientModifier(
				new AttributeModifier(modifierId, delta, AttributeModifier.Operation.ADD_VALUE)
			);
		}
	}
}
