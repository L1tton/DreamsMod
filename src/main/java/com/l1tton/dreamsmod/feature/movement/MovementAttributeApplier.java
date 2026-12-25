package com.l1tton.dreamsmod.feature.movement;

import com.l1tton.dreamsmod.DreamsMod;
import com.l1tton.dreamsmod.config.PlayerDreamsConfig;
import com.l1tton.dreamsmod.state.TargetPlayerManager;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Applies and removes transient {@link AttributeModifier} entries on {@link ServerPlayer}
 * for all 17 mounted player movement attributes (including {@code knockback_resistance}
 * from the Dream group and all 16 remaining Part 1 & Part 2 mounted attributes).
 *
 * <p>Uses transient {@code ADD_VALUE} modifiers so:
 * <ul>
 *   <li>Player NBT saves are never polluted if the mod is removed or target status is revoked;</li>
 *   <li>{@code Player.readAdditionalSaveData()} overwriting {@code movement_speed} baseValue with
 *       {@code abilities.getWalkingSpeed()} never clobbers our speed modification;</li>
 *   <li>Vanilla dynamic modifiers (sprint, swiftness, soul speed, depth strider, armor KB res)
 *       continue to stack cleanly;</li>
 *   <li>Unmounted attributes ({@code flying_speed}, {@code follow_range},
 *       {@code spawn_reinforcements}, {@code tempt_range}) and Part 3 non-movement attributes
 *       are strictly untouched.</li>
 * </ul>
 */
public final class MovementAttributeApplier {
	private record AttributeBinding(
		String optionId,
		Holder<Attribute> attribute,
		double optionVanilla,
		double vanillaBaseValue,
		Identifier modifierId
	) {
		static AttributeBinding of(String optionId, Holder<Attribute> attribute, double vanilla) {
			return of(optionId, attribute, vanilla, vanilla);
		}

		static AttributeBinding of(String optionId, Holder<Attribute> attribute, double optionVanilla, double vanillaBaseValue) {
			return new AttributeBinding(
				optionId,
				attribute,
				optionVanilla,
				vanillaBaseValue,
				DreamsMod.id("movement_" + optionId)
			);
		}
	}

	private static final List<AttributeBinding> BINDINGS = List.of(
		// Dream group unique knockback_resistance (syncable=false, server-side)
		AttributeBinding.of("kb_res", Attributes.KNOCKBACK_RESISTANCE, 0.0),

		// Part 1 mounted movement attributes (excluding knockback_resistance above)
		AttributeBinding.of("gravity", Attributes.GRAVITY, 0.08),
		// Attributes.JUMP_STRENGTH registers default 0.42F (float widened to double)
		AttributeBinding.of("jump_str", Attributes.JUMP_STRENGTH, 0.42, (double) 0.42F),
		// Player.createAttributes() overrides MOVEMENT_SPEED base to 0.1F (float widened to double)
		AttributeBinding.of("move_spd", Attributes.MOVEMENT_SPEED, 0.10, (double) 0.1F),
		AttributeBinding.of("air_drag", Attributes.AIR_DRAG_MODIFIER, 1.0),
		AttributeBinding.of("friction_mod", Attributes.FRICTION_MODIFIER, 1.0),
		AttributeBinding.of("bounciness", Attributes.BOUNCINESS, 0.0),
		AttributeBinding.of("sneak_spd", Attributes.SNEAKING_SPEED, 0.3),
		AttributeBinding.of("move_eff", Attributes.MOVEMENT_EFFICIENCY, 0.0),
		AttributeBinding.of("water_eff", Attributes.WATER_MOVEMENT_EFFICIENCY, 0.0),
		AttributeBinding.of("exp_kb_res", Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 0.0),
		AttributeBinding.of("step_height", Attributes.STEP_HEIGHT, 0.6),
		AttributeBinding.of("player_scale", Attributes.SCALE, 1.0),

		// Part 2 mounted movement-adjacent attributes (flying_speed is unmounted -> handled via creative_fly_spd)
		AttributeBinding.of("atk_kb", Attributes.ATTACK_KNOCKBACK, 0.0),
		AttributeBinding.of("fall_dmg_mult", Attributes.FALL_DAMAGE_MULTIPLIER, 1.0),
		AttributeBinding.of("safe_fall", Attributes.SAFE_FALL_DISTANCE, 3.0),
		AttributeBinding.of("oxygen_bonus", Attributes.OXYGEN_BONUS, 0.0)
	);

	private MovementAttributeApplier() {
	}

	public static void syncPlayerAttributes(ServerPlayer player) {
		if (player == null) {
			return;
		}
		boolean isTarget = TargetPlayerManager.isTarget(player.getUUID());
		PlayerDreamsConfig cfg = isTarget ? TargetPlayerManager.getServerConfigOrVanilla(player.getUUID()) : null;

		for (AttributeBinding binding : BINDINGS) {
			AttributeInstance instance = player.getAttribute(binding.attribute());
			if (instance == null) {
				continue;
			}
			if (cfg == null) {
				instance.removeModifier(binding.modifierId());
				continue;
			}

			double configured = cfg.getDouble(binding.optionId());
			if (!MovementConfigHelper.differs(configured, binding.optionVanilla())) {
				instance.removeModifier(binding.modifierId());
				continue;
			}

			double delta = configured - binding.vanillaBaseValue();
			AttributeModifier existing = instance.getModifier(binding.modifierId());
			if (existing != null
				&& existing.operation() == AttributeModifier.Operation.ADD_VALUE
				&& Double.compare(existing.amount(), delta) == 0) {
				continue;
			}

			instance.addOrUpdateTransientModifier(
				new AttributeModifier(binding.modifierId(), delta, AttributeModifier.Operation.ADD_VALUE)
			);
		}
	}
}
