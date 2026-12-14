package com.hexagram2021.server_precheck.server.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.hexagram2021.server_precheck.common.utils.SPCLogger;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Loads {@code config/server_precheck-config.json}. The file format is unchanged from the 1.21.x versions.
 *
 * <ul>
 *   <li>The file is hot-reloaded: it is re-read automatically the next time a player connects after it was saved.</li>
 *   <li>A broken file never takes the server down or gets overwritten; the last good config stays active.</li>
 *   <li>Missing keys are added with their defaults, existing values are never touched.</li>
 * </ul>
 */
public final class SPCServerConfig {
	private static final String FILE_NAME = "server_precheck-config.json";
	private static final String README_NAME = "server_precheck-config-readme.md";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Pattern COMPACT_UUID = Pattern.compile("[0-9a-fA-F]{32}");

	private static final Map<String, JsonElement> DEFAULTS = defaults();

	private static volatile Settings current = parse(new JsonObject());
	private static volatile long loadedStamp = Long.MIN_VALUE;

	private SPCServerConfig() {
	}

	private static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
	}

	/** Called once at server start-up. */
	public static synchronized void load() {
		Path file = configFile();
		try {
			Files.createDirectories(file.getParent());
			writeReadmeIfMissing(file.getParent().resolve(README_NAME));
			if (Files.notExists(file)) {
				write(file, new JsonObject());
			}
			reload(file, true);
		} catch (IOException e) {
			SPCLogger.LOGGER.error("Could not initialise {}; using built-in defaults.", FILE_NAME, e);
		}
	}

	/** @return the active settings, re-reading the file first if it changed on disk (one cheap stat call). */
	public static Settings get() {
		Path file = configFile();
		long stamp = stamp(file);
		if (stamp != loadedStamp) {
			synchronized (SPCServerConfig.class) {
				if (stamp != loadedStamp) {
					reload(file, false);
				}
			}
		}
		return current;
	}

	private static long stamp(Path file) {
		try {
			return Files.getLastModifiedTime(file).toMillis() ^ (Files.size(file) << 40);
		} catch (IOException e) {
			return Long.MIN_VALUE + 1;
		}
	}

	private static void reload(Path file, boolean initial) {
		long stamp = stamp(file);
		try {
			JsonElement root = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8));
			if (!root.isJsonObject()) {
				throw new IllegalStateException("top-level JSON value must be an object");
			}
			JsonObject json = root.getAsJsonObject();

			boolean added = false;
			for (Map.Entry<String, JsonElement> entry : DEFAULTS.entrySet()) {
				if (!json.has(entry.getKey())) {
					json.add(entry.getKey(), entry.getValue().deepCopy());
					added = true;
				}
			}
			current = parse(json);
			if (added) {
				write(file, json);
				stamp = stamp(file);
			}
			if (!initial) {
				SPCLogger.LOGGER.info("Reloaded {}.", FILE_NAME);
			}
		} catch (Exception e) {
			SPCLogger.LOGGER.error("Could not read {} ({}). Keeping the previous settings; fix the file and save it again.",
					FILE_NAME, e.getMessage());
		}
		loadedStamp = stamp;
	}

	private static void write(Path file, JsonObject overrides) throws IOException {
		JsonObject out = new JsonObject();
		for (Map.Entry<String, JsonElement> entry : DEFAULTS.entrySet()) {
			out.add(entry.getKey(), overrides.has(entry.getKey()) ? overrides.get(entry.getKey()) : entry.getValue().deepCopy());
		}
		for (Map.Entry<String, JsonElement> entry : overrides.entrySet()) {
			if (!out.has(entry.getKey())) {
				out.add(entry.getKey(), entry.getValue());
			}
		}
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, GSON.toJson(out) + System.lineSeparator(), StandardCharsets.UTF_8);
		try {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException atomicNotSupported) {
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
		}
	}

	private static Settings parse(JsonObject json) {
		RuleSet rules = new RuleSet(
				bool(json, "USE_WHITELIST_ONLY"),
				strings(json, "CLIENT_MOD_NECESSARY"),
				strings(json, "CLIENT_MOD_WHITELIST"),
				strings(json, "CLIENT_MOD_BLACKLIST"),
				uuids(json, "EXEMPT_PLAYERS"));
		return new Settings(
				rules,
				string(json, "MODPACK_NAME"),
				string(json, "CUSTOM_DISCONNECT_MESSAGE"),
				string(json, "MSG_HEADER"),
				string(json, "MSG_UNAUTHORIZED_HEADER"),
				string(json, "MSG_MISSING_HEADER"),
				string(json, "MSG_MOD_ENTRY"),
				string(json, "MSG_MODPACK_INSTRUCTION"),
				string(json, "MSG_CONTACT_ADMIN"),
				string(json, "MSG_NOT_INSTALLED"));
	}

	// ---- typed accessors: a wrongly typed value falls back to the default for that key only ----

	private static String string(JsonObject json, String key) {
		JsonElement element = json.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
			return element.getAsString();
		}
		warnType(key, "a string");
		return DEFAULTS.get(key).getAsString();
	}

	private static boolean bool(JsonObject json, String key) {
		JsonElement element = json.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
			return element.getAsBoolean();
		}
		warnType(key, "true or false");
		return DEFAULTS.get(key).getAsBoolean();
	}

	private static List<String> strings(JsonObject json, String key) {
		JsonElement element = json.get(key);
		if (element == null || !element.isJsonArray()) {
			warnType(key, "an array of strings");
			element = DEFAULTS.get(key);
		}
		List<String> out = new ArrayList<>();
		for (JsonElement item : element.getAsJsonArray()) {
			if (item.isJsonPrimitive() && item.getAsJsonPrimitive().isString()) {
				out.add(item.getAsString());
			} else {
				SPCLogger.LOGGER.warn("Ignoring non-string entry in {}: {}", key, item);
			}
		}
		return out;
	}

	private static List<UUID> uuids(JsonObject json, String key) {
		List<UUID> out = new ArrayList<>();
		for (String raw : strings(json, key)) {
			UUID uuid = parseUuid(raw);
			if (uuid == null) {
				SPCLogger.LOGGER.warn("Ignoring invalid UUID in {}: \"{}\"", key, raw);
			} else {
				out.add(uuid);
			}
		}
		return out;
	}

	/** Accepts UUIDs with or without dashes. */
	static UUID parseUuid(String raw) {
		String text = raw.trim();
		try {
			if (COMPACT_UUID.matcher(text).matches()) {
				text = text.substring(0, 8) + '-' + text.substring(8, 12) + '-' + text.substring(12, 16) + '-'
						+ text.substring(16, 20) + '-' + text.substring(20);
			}
			return UUID.fromString(text);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}

	private static void warnType(String key, String expected) {
		SPCLogger.LOGGER.warn("Config value {} must be {}; using the default for it.", key, expected);
	}

	// ---- defaults ----

	private static Map<String, JsonElement> defaults() {
		Map<String, JsonElement> map = new LinkedHashMap<>();
		map.put("MODPACK_NAME", new JsonPrimitive(""));
		map.put("CUSTOM_DISCONNECT_MESSAGE", new JsonPrimitive(""));
		map.put("MSG_HEADER", new JsonPrimitive("Connection rejected: Mod list mismatch\n\n"));
		map.put("MSG_UNAUTHORIZED_HEADER", new JsonPrimitive("Unauthorized mods detected:\n"));
		map.put("MSG_MISSING_HEADER", new JsonPrimitive("Missing required mods:\n"));
		map.put("MSG_MOD_ENTRY", new JsonPrimitive("  - %s\n"));
		map.put("MSG_MODPACK_INSTRUCTION", new JsonPrimitive("Please install and run only the following modpack:\n"));
		map.put("MSG_CONTACT_ADMIN", new JsonPrimitive("Please contact the server administrator for the correct mod list."));
		map.put("MSG_NOT_INSTALLED", new JsonPrimitive("Connection rejected: Server Pre-Check not installed\n\n"
				+ "This server requires the Server Pre-Check mod to be installed on your client.\n"
				+ "Please install the mod and try again."));
		map.put("USE_WHITELIST_ONLY", new JsonPrimitive(false));
		map.put("CLIENT_MOD_NECESSARY", array("server_precheck"));
		map.put("CLIENT_MOD_WHITELIST", array("server_precheck", "fabric-api", "fabricloader", "java", "minecraft", "mixinextras"));
		map.put("CLIENT_MOD_BLACKLIST", array("aristois", "bleachhack", "meteor-client", "wurst"));
		map.put("EXEMPT_PLAYERS", new JsonArray());
		return map;
	}

	private static JsonArray array(String... values) {
		JsonArray array = new JsonArray();
		for (String value : values) {
			array.add(value);
		}
		return array;
	}

	private static void writeReadmeIfMissing(Path readme) throws IOException {
		if (Files.exists(readme)) {
			return;
		}
		Files.writeString(readme, """
				# Server Pre-Check configuration

				Server Pre-Check must be installed on the server AND on every client. When a player connects, the client
				reports the ids of its installed mods and the server checks them against `server_precheck-config.json`.
				Note that this is an honour-system check: a client that has been modified to lie cannot be detected.

				The config file is reloaded automatically when you save it (no restart needed, applies to the next login).

				| Key | Meaning |
				| --- | --- |
				| `USE_WHITELIST_ONLY` | `false` = blacklist mode (default), `true` = whitelist mode |
				| `CLIENT_MOD_NECESSARY` | Mod ids every client must have |
				| `CLIENT_MOD_BLACKLIST` | Banned mod ids (blacklist mode only) |
				| `CLIENT_MOD_WHITELIST` | The only allowed mod ids (whitelist mode only) |
				| `EXEMPT_PLAYERS` | Player UUIDs (with or without dashes) that skip every check |
				| `MODPACK_NAME` | Shown to rejected players ("install this modpack") |
				| `CUSTOM_DISCONNECT_MESSAGE` | If set, replaces the detailed disconnect message |
				| `MSG_*` | Individual message templates; may be translation keys. `MSG_MOD_ENTRY` uses `%s` for the mod id |

				Mod id lists are case-insensitive and support wildcards: `*` (any characters) and `?` (one character),
				for example `"fabric-*"` or `"*xray*"`.

				Finding a mod id: open the mod's jar, then `fabric.mod.json`, and read the `"id"` field.
				Building a whitelist: run `/serverprecheck build whitelist` on a client with the allowed mods.
				""", StandardCharsets.UTF_8);
	}
}
