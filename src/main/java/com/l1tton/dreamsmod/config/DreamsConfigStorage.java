package com.l1tton.dreamsmod.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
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
		Path path = getConfigPath();
		try {
			Files.createDirectories(path.getParent());
			Path tmp = path.resolveSibling("dreamsmod.json.tmp");
			Files.writeString(tmp, GSON.toJson(config.toJson()), StandardCharsets.UTF_8);
			Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException atomicEx) {
			try {
				Files.writeString(path, GSON.toJson(config.toJson()), StandardCharsets.UTF_8);
			} catch (IOException e) {
				DreamsMod.LOGGER.error("Failed to save DreamsMod config to {}", path, e);
			}
		}
	}
}
