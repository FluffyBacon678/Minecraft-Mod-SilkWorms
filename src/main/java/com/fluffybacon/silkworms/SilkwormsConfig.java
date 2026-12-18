package com.fluffybacon.silkworms;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.google.gson.Strictness;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Minimal user-facing settings, stored as plain JSON in
 * {@code config/silkworms.json}. Defaults come from {@link SilkwormsBalance};
 * values are clamped to sane ranges on load and save. Timers are edited in
 * seconds and converted to ticks where used.
 */
public class SilkwormsConfig {
	public int grassPlantsRequired = SilkwormsBalance.GRASS_PLANTS_REQUIRED;
	public int eatCooldownMinSeconds = SilkwormsBalance.SILKWORM_EAT_COOLDOWN_MIN / 20;
	public int eatCooldownMaxSeconds = SilkwormsBalance.SILKWORM_EAT_COOLDOWN_MAX / 20;
	public int cocoonGrowthSeconds = SilkwormsBalance.COCOON_GROWTH_TIME / 20;
	public int silkMothLifetimeSeconds = SilkwormsBalance.SILK_MOTH_LIFETIME / 20;
	/** Registered at startup, so changing this needs a game restart. */
	public boolean naturalSilkwormSpawning = true;

	public int silkwormAmbientDelaySeconds = 15;
	public int silkMothAmbientDelaySeconds = 8;
	public int mobSoundVolumePercent = 100;
	public boolean independentSoundVolume = false;
	public boolean soundSelfTestOnJoin = false;
	public int silkTrailDensityPercent = 100;

	// --- Phase-out toggles (v0.5.2): disable new mod content before removal.
	// Config-file only (config/silkworms.json); all default to enabled.
	public boolean enableSilkwormGrowth = true;
	public boolean enableCocoonHatching = true;
	public boolean enableMothTaming = true;
	public boolean enableMothRiding = true;

	private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.STRICT)
			.serializeNulls().setPrettyPrinting().create();
	private static SilkwormsConfig instance;
	private static boolean readFailed;

	public static SilkwormsConfig get() {
		if (instance == null) {
			load();
		}
		return instance;
	}

	public static void load() {
		try {
			instance = GSON.fromJson(readDocument(path()), SilkwormsConfig.class);
			instance.clamp();
			readFailed = false;
		} catch (Exception e) {
			instance = new SilkwormsConfig();
			readFailed = true;
			Silkworms.LOGGER.warn("Could not read {}. Using defaults without saving until reloaded.", path(), e);
			return;
		}
		save(); // ensure the file exists and holds sanitized values
	}

	private static JsonObject readDocument(Path path) throws IOException {
		if (Files.notExists(path)) return new JsonObject();
		JsonObject document = GSON.fromJson(Files.readString(path), JsonObject.class);
		if (document == null) throw new JsonSyntaxException("Expected a JSON object");
		// Gson otherwise silently coerces e.g. a misspelled boolean string to false.
		for (var field : GSON.toJsonTree(new SilkwormsConfig()).getAsJsonObject().entrySet()) {
			var value = document.get(field.getKey());
			if (value == null) continue;
			var primitive = value.getAsJsonPrimitive();
			if (field.getValue().getAsJsonPrimitive().isBoolean()) {
				if (!primitive.isBoolean()) throw new JsonSyntaxException("Expected boolean for " + field.getKey());
			} else {
				if (!primitive.isNumber()) throw new JsonSyntaxException("Expected integer for " + field.getKey());
				primitive.getAsBigDecimal().intValueExact();
			}
		}
		return document;
	}

	public static void save() {
		SilkwormsConfig current = get();
		if (readFailed) return;
		try {
			Path path = path();
			// Overlay only our fields. Older releases also stored sound and trail settings here.
			JsonObject document = readDocument(path);
			var fields = GSON.toJsonTree(current).getAsJsonObject();
			if (document.entrySet().containsAll(fields.entrySet())) return;
			fields.entrySet().forEach(field -> document.add(field.getKey(), field.getValue()));
			Files.createDirectories(path.getParent());
			Path temp = Files.createTempFile(path.getParent(), "silkworms-", ".tmp");
			try {
				Files.writeString(temp, GSON.toJson(document));
				try {
					Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
				} catch (AtomicMoveNotSupportedException e) {
					Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
				}
			} finally {
				Files.deleteIfExists(temp);
			}
		} catch (Exception e) {
			Silkworms.LOGGER.warn("Could not save Silkworms config", e);
		}
	}

	/** Used by the config screen when it closes. */
	public void sanitizeAndSave() {
		clamp();
		save();
	}

	private void clamp() {
		grassPlantsRequired = Math.clamp(grassPlantsRequired, 1, 10);
		eatCooldownMinSeconds = Math.clamp(eatCooldownMinSeconds, 2, 60);
		eatCooldownMaxSeconds = Math.clamp(eatCooldownMaxSeconds, eatCooldownMinSeconds, 120);
		cocoonGrowthSeconds = Math.clamp(cocoonGrowthSeconds, 10, 600);
		silkMothLifetimeSeconds = Math.clamp(silkMothLifetimeSeconds, 30, 1200);
		silkwormAmbientDelaySeconds = Math.clamp(silkwormAmbientDelaySeconds, 3, 120);
		silkMothAmbientDelaySeconds = Math.clamp(silkMothAmbientDelaySeconds, 3, 120);
		mobSoundVolumePercent = Math.clamp(mobSoundVolumePercent, 0, 200);
		silkTrailDensityPercent = Math.clamp(silkTrailDensityPercent, 0, 200);
	}

	public float soundVolume() {
		return mobSoundVolumePercent / 100.0F;
	}

	public int scaledTrailInterval(int baseTicks) {
		return silkTrailDensityPercent <= 0 ? Integer.MAX_VALUE
				: Math.max(1, Math.round(baseTicks * 100.0F / silkTrailDensityPercent));
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("silkworms.json");
	}
}
