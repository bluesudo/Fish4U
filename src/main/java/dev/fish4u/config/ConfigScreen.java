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
		Fish4UConfig c = Fish4UConfig.get();
		Fish4UConfig d = new Fish4UConfig();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(text("title"))
				.setSavingRunnable(Fish4UConfig::save);
		ConfigEntryBuilder e = builder.entryBuilder();
		ConfigCategory general = builder.getOrCreateCategory(text("category.general"));

		general.addEntry(e.startBooleanToggle(text("enabled"), c.enabled)
				.setDefaultValue(d.enabled)
				.setSaveConsumer(v -> c.enabled = v)
				.build());

		general.addEntry(e.startIntField(text("reel_delay"), c.reelDelayMs)
				.setDefaultValue(d.reelDelayMs)
				.setMin(0).setMax(Fish4UConfig.MAX_REEL_DELAY_MS)
				.setTooltip(text("reel_delay.tooltip"))
				.setSaveConsumer(v -> c.reelDelayMs = v)
				.build());

		BooleanListEntry random = e.startBooleanToggle(text("random_delay"), c.randomRecastDelay)
				.setDefaultValue(d.randomRecastDelay)
				.setTooltip(text("random_delay.tooltip"))
				.setSaveConsumer(v -> c.randomRecastDelay = v)
				.build();
		general.addEntry(random);

		general.addEntry(e.startIntField(text("recast_delay"), c.recastDelayMs)
				.setDefaultValue(d.recastDelayMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setSaveConsumer(v -> c.recastDelayMs = v)
				.setDisplayRequirement(Requirement.isFalse(random))
				.build());

		IntegerListEntry min = e.startIntField(text("recast_delay_min"), c.recastDelayMinMs)
				.setDefaultValue(d.recastDelayMinMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setSaveConsumer(v -> c.recastDelayMinMs = v)
				.setDisplayRequirement(Requirement.isTrue(random))
				.build();
		general.addEntry(min);

		general.addEntry(e.startIntField(text("recast_delay_max"), c.recastDelayMaxMs)
				.setDefaultValue(d.recastDelayMaxMs)
				.setMin(0).setMax(Fish4UConfig.MAX_RECAST_DELAY_MS)
				.setErrorSupplier(v -> v < min.getValue() ? Optional.of(text("recast_delay_max.error")) : Optional.empty())
				.setSaveConsumer(v -> c.recastDelayMaxMs = v)
				.setDisplayRequirement(Requirement.isTrue(random))
				.build());

		general.addEntry(e.startIntField(text("stop_durability"), c.stopAtDurability)
				.setDefaultValue(d.stopAtDurability)
				.setMin(0).setMax(Fish4UConfig.MAX_STOP_DURABILITY)
				.setTooltip(text("stop_durability.tooltip"))
				.setSaveConsumer(v -> c.stopAtDurability = v)
				.build());

		return builder.build();
	}

	private static Component text(String key) {
		return Component.translatable(PREFIX + key);
	}
}
