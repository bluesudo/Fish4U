package dev.fish4u.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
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

	// @SerializedName keeps the JSON keys the same as before the m_ prefix.
	@SerializedName("enabled")
	public boolean m_enabled = true;
	@SerializedName("reelDelayMs")
	public int m_reelDelayMs = 100;
	@SerializedName("randomRecastDelay")
	public boolean m_randomRecastDelay = false;
	@SerializedName("recastDelayMs")
	public int m_recastDelayMs = 1000;
	@SerializedName("recastDelayMinMs")
	public int m_recastDelayMinMs = 800;
	@SerializedName("recastDelayMaxMs")
	public int m_recastDelayMaxMs = 2000;
	// 0 means fish until the rod breaks
	@SerializedName("stopAtDurability")
	public int m_stopAtDurability = 2;

	public static Fish4UConfig get() {
		return instance;
	}

	public int nextRecastDelayMs() {
		if (!m_randomRecastDelay) {
			return m_recastDelayMs;
		}

		int minDelay = Math.min(m_recastDelayMinMs, m_recastDelayMaxMs);
		int maxDelay = Math.max(m_recastDelayMinMs, m_recastDelayMaxMs);

		return ThreadLocalRandom.current().nextInt(minDelay, maxDelay + 1);
	}

	private void clamp() {
		m_reelDelayMs = clamp(m_reelDelayMs, MAX_REEL_DELAY_MS);
		m_recastDelayMs = clamp(m_recastDelayMs, MAX_RECAST_DELAY_MS);
		m_recastDelayMinMs = clamp(m_recastDelayMinMs, MAX_RECAST_DELAY_MS);
		m_recastDelayMaxMs = clamp(m_recastDelayMaxMs, MAX_RECAST_DELAY_MS);
		m_stopAtDurability = clamp(m_stopAtDurability, MAX_STOP_DURABILITY);
	}

	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(value, max));
	}

	public static void load() {
		if (Files.exists(FILE)) {
			try (Reader reader = Files.newBufferedReader(FILE)) {
				@Nullable Fish4UConfig loaded = GSON.fromJson(reader, Fish4UConfig.class);
				if (loaded != null) {
					instance = loaded;
				}
			} catch (Exception readError) {
				Path backup = FILE.resolveSibling(FILE.getFileName() + ".bad");
				Fish4UClient.LOGGER.warn("Could not read {}, using defaults. Old file kept as {}", FILE, backup, readError);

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
		Path tempFile = FILE.resolveSibling(FILE.getFileName() + ".tmp");
		try {
			try (Writer writer = Files.newBufferedWriter(tempFile)) {
				GSON.toJson(instance, writer);
			}

			Files.move(tempFile, FILE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (Exception saveError) {
			Fish4UClient.LOGGER.warn("Could not save {}", FILE, saveError);
		}
	}
}
