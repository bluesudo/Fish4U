package dev.fish4u.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.fish4u.Fish4UClient;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ThreadLocalRandom;

public class Fish4UConfig {
	public static final int MAX_REEL_DELAY_MS = 1000;
	public static final int MAX_RECAST_DELAY_MS = 60000;
	public static final int MAX_STOP_DURABILITY = 64;

	@SuppressWarnings("null") // Gson has no null annotations
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	@SuppressWarnings("null") // Fabric Loader has no null annotations
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(Fish4UClient.MOD_ID + ".json");
	private static Fish4UConfig instance = new Fish4UConfig();

	public boolean enabled = true;
	public int reelDelayMs = 100;
	public boolean randomRecastDelay = false;
	public int recastDelayMs = 1000;
	public int recastDelayMinMs = 800;
	public int recastDelayMaxMs = 2000;
	// 0 means fish until the rod breaks
	public int stopAtDurability = 2;

	public static Fish4UConfig get() { return instance; }

	public int nextRecastDelayMs() {
		if (!randomRecastDelay) return recastDelayMs;
		int lo = Math.min(recastDelayMinMs, recastDelayMaxMs);
		int hi = Math.max(recastDelayMinMs, recastDelayMaxMs);
		return ThreadLocalRandom.current().nextInt(lo, hi + 1);
	}

	private void clamp() {
		reelDelayMs = clamp(reelDelayMs, MAX_REEL_DELAY_MS);
		recastDelayMs = clamp(recastDelayMs, MAX_RECAST_DELAY_MS);
		recastDelayMinMs = clamp(recastDelayMinMs, MAX_RECAST_DELAY_MS);
		recastDelayMaxMs = clamp(recastDelayMaxMs, MAX_RECAST_DELAY_MS);
		stopAtDurability = clamp(stopAtDurability, MAX_STOP_DURABILITY);
	}

	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(value, max));
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try (Reader r = Files.newBufferedReader(FILE)) {
				@Nullable Fish4UConfig loaded = GSON.fromJson(r, Fish4UConfig.class);
				if (loaded != null) instance = loaded;
			} catch (Exception e) {
				Path backup = FILE.resolveSibling(FILE.getFileName() + ".bad");
				Fish4UClient.LOGGER.warn("Could not read {}, using defaults. Old file kept as {}", FILE, backup, e);
				try {
					Files.move(FILE, backup, StandardCopyOption.REPLACE_EXISTING);
				} catch (Exception moveError) {
					Fish4UClient.LOGGER.warn("Could not back up {}", FILE, moveError);
				}
			}
		}
		save();
	}

	public static void save() {
		instance.clamp();
		// Write to a temp file first so a crash mid-save can't corrupt the config.
		Path tmp = FILE.resolveSibling(FILE.getFileName() + ".tmp");
		try {
			try (Writer w = Files.newBufferedWriter(tmp)) {
				GSON.toJson(instance, w);
			}
			Files.move(tmp, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (Exception e) {
			Fish4UClient.LOGGER.warn("Could not save {}", FILE, e);
		}
	}
}
