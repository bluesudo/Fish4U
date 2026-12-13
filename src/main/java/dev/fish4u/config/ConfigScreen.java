package dev.fish4u.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.api.Requirement;
import me.shedaniel.clothconfig2.gui.entries.BooleanListEntry;
import me.shedaniel.clothconfig2.gui.entries.IntegerListEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

public final class ConfigScreen {
	private static final String PREFIX = "config.fish4u.";

	private ConfigScreen() {}

	@SuppressWarnings("null") // Cloth Config has no null annotations
	public static Screen create(@Nullable Screen parent) {
		Fish4UConfig config = Fish4UConfig.get();
		Fish4UConfig defaults = new Fish4UConfig();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(text("title"))
				.setSavingRunnable(Fish4UConfig::save);
		ConfigEntryBuilder entryBuilder = builder.entryBuilder();
		ConfigCategory general = builder.getOrCreateCategory(text("category.general"));

		general.addEntry(entryBuilder.startBooleanToggle(text("enabled"), config.m_enabled)
				.setDefaultValue(defaults.m_enabled)
				.setSaveConsumer(value -> config.m_enabled = value)
				.build());

		general.addEntry(entryBuilder.startIntField(text("reel_delay"), config.m_reelDelayMs)
				.setDefaultValue(defaults.m_reelDelayMs)
				.setMin(0).setMax(Fish4UConfig.MAX_REEL_DELAY_MS)
				.setTooltip(text("reel_delay.tooltip"))
				.setSaveConsumer(value -> config.m_reelDelayMs = value)
				.build());

		BooleanListEntry random = entryBuilder.startBooleanToggle(text("random_delay"), config.m_randomRecastDelay)
				.setDefaultValue(defaults.m_randomRecastDelay)
				.setTooltip(text("random_delay.tooltip"))
				.setSaveConsumer(value -> config.m_randomRecastDelay = value)
				.build();
		general.addEntry(random);

		general.addEntry(entryBuilder.startIntField(text("recast_delay"), config.m_recastDelayMs)
				.setDefaultValue(defaults.m_recastDelayMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setSaveConsumer(value -> config.m_recastDelayMs = value)
				.setDisplayRequirement(Requirement.isFalse(random))
				.build());

		IntegerListEntry min = entryBuilder.startIntField(text("recast_delay_min"), config.m_recastDelayMinMs)
				.setDefaultValue(defaults.m_recastDelayMinMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setSaveConsumer(value -> config.m_recastDelayMinMs = value)
				.setDisplayRequirement(Requirement.isTrue(random))
				.build();
		general.addEntry(min);

		general.addEntry(entryBuilder.startIntField(text("recast_delay_max"), config.m_recastDelayMaxMs)
				.setDefaultValue(defaults.m_recastDelayMaxMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setErrorSupplier(value -> value < min.getValue() ? Optional.of(text("recast_delay_max.error")) : Optional.empty())
				.setSaveConsumer(value -> config.m_recastDelayMaxMs = value)
				.setDisplayRequirement(Requirement.isTrue(random))
				.build());

		general.addEntry(entryBuilder.startIntField(text("stop_durability"), config.m_stopAtDurability)
				.setDefaultValue(defaults.m_stopAtDurability)
				.setMin(0).setMax(Fish4UConfig.MAX_STOP_DURABILITY)
				.setTooltip(text("stop_durability.tooltip"))
				.setSaveConsumer(value -> config.m_stopAtDurability = value)
				.build());

		return builder.build();
	}

	private static Component text(String key) {
		return Component.translatable(PREFIX + key);
	}
}
