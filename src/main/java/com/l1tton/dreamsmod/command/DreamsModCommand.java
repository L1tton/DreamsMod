package com.l1tton.dreamsmod.command;

import com.l1tton.dreamsmod.state.TargetPlayerManager;
import com.mojang.brigadier.CommandDispatcher;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * Registers {@code /dreamsmod target add|remove|list|clear <players>}.
 * Requires OP (Gamemaster permission level) or integrated singleplayer host ownership.
 */
public final class DreamsModCommand {
	private DreamsModCommand() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
	}

	private static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(
			Commands.literal("dreamsmod")
				.requires(DreamsModCommand::hasTargetAdminPermission)
				.then(
					Commands.literal("target")
						.then(
							Commands.literal("add")
								.then(
									Commands.argument("players", EntityArgument.players())
										.executes(ctx -> addTargets(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))
								)
						)
						.then(
							Commands.literal("remove")
								.then(
									Commands.argument("players", EntityArgument.players())
										.executes(ctx -> removeTargets(ctx.getSource(), EntityArgument.getPlayers(ctx, "players")))
								)
						)
						.then(
							Commands.literal("list")
								.executes(ctx -> listTargets(ctx.getSource()))
						)
						.then(
							Commands.literal("clear")
								.executes(ctx -> clearTargets(ctx.getSource()))
						)
				)
		);
	}

	private static boolean hasTargetAdminPermission(CommandSourceStack source) {
		if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
			return true;
		}
		ServerPlayer player = source.getPlayer();
		return player != null && source.getServer().isSingleplayerOwner(player.nameAndId());
	}

	private static int addTargets(CommandSourceStack source, Collection<ServerPlayer> players) {
		MinecraftServer server = source.getServer();
		List<String> addedNames = new ArrayList<>();
		for (ServerPlayer player : players) {
			if (TargetPlayerManager.addTarget(server, player.getUUID())) {
				addedNames.add(player.getGameProfile().name());
			}
		}
		TargetPlayerManager.broadcastAuthStateAll(server);
		if (addedNames.isEmpty()) {
			source.sendSuccess(
				() -> Component.literal("[DreamsMod] 所选玩家均已在目标名单中。").withStyle(ChatFormatting.YELLOW),
				false
			);
			return 0;
		}
		String joined = String.join(", ", addedNames);
		source.sendSuccess(
			() -> Component.literal("[DreamsMod] 已添加目标玩家 (" + addedNames.size() + "): " + joined).withStyle(ChatFormatting.GREEN),
			true
		);
		return addedNames.size();
	}

	private static int removeTargets(CommandSourceStack source, Collection<ServerPlayer> players) {
		MinecraftServer server = source.getServer();
		List<String> removedNames = new ArrayList<>();
		for (ServerPlayer player : players) {
			if (TargetPlayerManager.removeTarget(server, player.getUUID())) {
				removedNames.add(player.getGameProfile().name());
			}
		}
		TargetPlayerManager.broadcastAuthStateAll(server);
		if (removedNames.isEmpty()) {
			source.sendSuccess(
				() -> Component.literal("[DreamsMod] 所选玩家均不在目标名单中。").withStyle(ChatFormatting.YELLOW),
				false
			);
			return 0;
		}
		String joined = String.join(", ", removedNames);
		source.sendSuccess(
			() -> Component.literal("[DreamsMod] 已移除目标玩家 (" + removedNames.size() + "): " + joined).withStyle(ChatFormatting.GOLD),
			true
		);
		return removedNames.size();
	}

	private static int listTargets(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		Set<UUID> targets = TargetPlayerManager.getTargetPlayers();
		if (targets.isEmpty()) {
			source.sendSuccess(
				() -> Component.literal("[DreamsMod] 当前目标玩家名单为空（全员保持原版）。").withStyle(ChatFormatting.GRAY),
				false
			);
			return 0;
		}
		List<String> labels = new ArrayList<>(targets.size());
		for (UUID uuid : targets) {
			ServerPlayer online = server.getPlayerList().getPlayer(uuid);
			if (online != null) {
				labels.add(online.getGameProfile().name() + " (在线)");
			} else {
				labels.add(uuid.toString() + " (离线)");
			}
		}
		String joined = String.join(", ", labels);
		source.sendSuccess(
			() -> Component.literal("[DreamsMod] 当前目标玩家 (" + labels.size() + "): " + joined).withStyle(ChatFormatting.GREEN),
			false
		);
		return labels.size();
	}

	private static int clearTargets(CommandSourceStack source) {
		MinecraftServer server = source.getServer();
		List<UUID> removed = TargetPlayerManager.clearTargets(server);
		TargetPlayerManager.broadcastAuthStateAll(server);
		source.sendSuccess(
			() -> Component.literal("[DreamsMod] 已清空目标玩家名单（移除 " + removed.size() + " 人，全员恢复原版）。").withStyle(ChatFormatting.GOLD),
			true
		);
		return removed.size();
	}
}
