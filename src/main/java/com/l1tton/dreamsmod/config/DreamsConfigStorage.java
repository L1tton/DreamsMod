package com.l1tton.dreamsmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.l1tton.dreamsmod.DreamsMod;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Local JSON persistence for client configuration at {@code config/dreamsmod.json}.
 */
public final class DreamsConfigStorage {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private DreamsConfigStorage() {
	}

	public static Path getConfigPath() {
		return FabricLoader.getInstance().getConfigDir().resolve("dreamsmod.json");
	}

	public static PlayerDreamsConfig load() {
		Path path = getConfigPath();
		if (!Files.exists(path)) {
			return new PlayerDreamsConfig();
		}
		try {
			String content = Files.readString(path, StandardCharsets.UTF_8);
			JsonElement element = JsonParser.parseString(content);
			if (element.isJsonObject()) {
				return PlayerDreamsConfig.fromJson(element.getAsJsonObject());
			}
		} catch (Exception e) {
			DreamsMod.LOGGER.warn("Failed to load DreamsMod config from {}, using vanilla defaults", path, e);
		}
		return new PlayerDreamsConfig();
	}

	public static void save(PlayerDreamsConfig config) {
		writeJsonAtomically(config.toJson());
	}

	/**
	 * Updates ONLY the {@code "shortcut_notify"} boolean field on disk without flushing
	 * any in-memory parameter/loot/master-switch state. Used in read-only multiplayer mode
	 * so players can configure their own local reminder preference without violating H2 lock guarantees.
	 */
	public static void saveShortcutNotifyOnly(boolean enabled) {
		Path path = getConfigPath();
		JsonObject root = null;
		if (Files.exists(path)) {
			try {
				String content = Files.readString(path, StandardCharsets.UTF_8);
				JsonElement element = JsonParser.parseString(content);
				if (element.isJsonObject()) {
					root = element.getAsJsonObject();
				}
			} catch (Exception e) {
				DreamsMod.LOGGER.warn("Failed to read existing DreamsMod config when saving shortcut_notify, creating minimal file", e);
			}
		}
		if (root == null) {
			root = new JsonObject();
			root.addProperty("schemaVersion", 1);
		}
		root.addProperty("shortcut_notify", enabled);
		writeJsonAtomically(root);
	}

	private static void writeJsonAtomically(JsonObject root) {
		Path path = getConfigPath();
		String serialized = GSON.toJson(root);
		try {
			Files.createDirectories(path.getParent());
			Path tmp = path.resolveSibling("dreamsmod.json.tmp");
			Files.writeString(tmp, serialized, StandardCharsets.UTF_8);
			Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException atomicEx) {
			try {
				Files.writeString(path, serialized, StandardCharsets.UTF_8);
			} catch (IOException e) {
				DreamsMod.LOGGER.error("Failed to save DreamsMod config to {}", path, e);
			}
		}
	}
}
