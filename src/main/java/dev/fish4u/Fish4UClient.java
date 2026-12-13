package dev.fish4u;

import com.mojang.blaze3d.platform.InputConstants;
import dev.fish4u.config.Fish4UConfig;
import dev.fish4u.config.ConfigScreen;
import dev.fish4u.mixin.FishingHookAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Fish4UClient implements ClientModInitializer {
	public static final String MOD_ID = "fish4u";
	@SuppressWarnings("null") // SLF4J has no null annotations
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static final long CONFIRM_TIMEOUT_MS = 3000;
	private static final int MAX_RETRIES = 2;

	private enum State {
		WATCHING,
		REEL_PENDING,
		RECAST_PENDING,
		CAST_CONFIRM
	}

	private final KeyMapping.Category m_keyCategory =
			KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
	private final KeyMapping m_toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key." + MOD_ID + ".toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_J, m_keyCategory));
	private final KeyMapping m_settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
			"key." + MOD_ID + ".settings", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, m_keyCategory));

	private State m_state = State.WATCHING;
	private long m_actionAt;
	private InteractionHand m_rodHand = InteractionHand.MAIN_HAND;
	// The bobber we reeled in; it lingers client-side until the server removes it.
	private @Nullable FishingHook m_reeledHook;
	private long m_clickAt;
	private int m_retries;

	@Override
	public void onInitializeClient() {
		Fish4UConfig.load();
		ClientTickEvents.END_CLIENT_TICK.register(this::tick);
	}

	private void tick(Minecraft mc) {
		while (m_toggleKey.consumeClick()) {
			Fish4UConfig config = Fish4UConfig.get();
			config.m_enabled = !config.m_enabled;
			Fish4UConfig.save();
			reset();
			notify(mc, config.m_enabled ? "message.fish4u.enabled" : "message.fish4u.disabled",
					config.m_enabled ? ChatFormatting.GREEN : ChatFormatting.RED);
		}

		while (m_settingsKey.consumeClick()) {
			mc.gui.setScreen(ConfigScreen.create(mc.gui.screen()));
		}

		LocalPlayer player = mc.player;
		MultiPlayerGameMode gameMode = mc.gameMode;
		if (player == null || gameMode == null || !Fish4UConfig.get().m_enabled) {
			reset();
			return;
		}

		long currTime = System.currentTimeMillis();
		FishingHook hook = player.fishing;
		if (hook != null && hook.isRemoved()) {
			hook = null;
		}

		switch (m_state) {
			case WATCHING -> {
				if (hook != null && ((FishingHookAccessor) hook).fish4u$isBiting()) {
					m_state = State.REEL_PENDING;
					m_actionAt = currTime + Fish4UConfig.get().m_reelDelayMs;
				}
			}
			case REEL_PENDING -> {
				if (hook == null) { // reeled in by hand or line broke
					reset();
				} else if (currTime >= m_actionAt) {
					InteractionHand hand = findRodHand(player);
					if (hand == null) {
						reset();
						return;
					}

					m_rodHand = hand;
					gameMode.useItem(player, hand);
					m_reeledHook = hook;
					m_clickAt = currTime;
					m_retries = 0;
					m_state = State.RECAST_PENDING;
					m_actionAt = currTime + Fish4UConfig.get().nextRecastDelayMs();
				}
			}
			case RECAST_PENDING -> {
				if (hook != null && hook == m_reeledHook) {
					// Still out long after reeling: the click was lost, so retry (rod only).
					if (currTime - m_clickAt > CONFIRM_TIMEOUT_MS) {
						if (m_retries >= MAX_RETRIES || !holdingRod(player)) {
							reset();
							return;
						}

						gameMode.useItem(player, m_rodHand);
						m_clickAt = currTime;
						m_retries++;
					}
				} else if (hook != null) { // new bobber: manual recast, or a retry counted as a cast
					reset();
				} else if (currTime >= m_actionAt && mc.gui.screen() == null) {
					if (!canRecast(mc, player)) {
						reset();
						return;
					}

					gameMode.useItem(player, m_rodHand);
					m_clickAt = currTime;
					m_retries = 0;
					m_state = State.CAST_CONFIRM;
				}
			}
			case CAST_CONFIRM -> {
				if (hook != null && hook != m_reeledHook) {
					reset();
				} else if (currTime - m_clickAt > CONFIRM_TIMEOUT_MS && mc.gui.screen() == null) {
					// No bobber appeared, so the cast was lost.
					if (m_retries >= MAX_RETRIES) {
						notify(mc, "message.fish4u.recast_failed", ChatFormatting.YELLOW);
						reset();
						return;
					}

					if (!canRecast(mc, player)) {
						reset();
						return;
					}

					gameMode.useItem(player, m_rodHand);
					m_clickAt = currTime;
					m_retries++;
				}
			}
		}
	}

	private void reset() {
		m_state = State.WATCHING;
		m_reeledHook = null;
		m_retries = 0;
	}

	private boolean holdingRod(LocalPlayer player) {
		return player.getItemInHand(m_rodHand).is(Items.FISHING_ROD);
	}

	private boolean canRecast(Minecraft mc, LocalPlayer player) {
		if (!holdingRod(player)) {
			return false;
		}

		ItemStack rod = player.getItemInHand(m_rodHand);

		int stopAt = Fish4UConfig.get().m_stopAtDurability;
		if (stopAt > 0 && rod.isDamageableItem() && rod.getMaxDamage() - rod.getDamageValue() <= stopAt) {
			notify(mc, "message.fish4u.rod_low", ChatFormatting.YELLOW);
			return false;
		}

		return true;
	}

	private static @Nullable InteractionHand findRodHand(LocalPlayer player) {
		if (player.getMainHandItem().is(Items.FISHING_ROD)) {
			return InteractionHand.MAIN_HAND;
		}

		if (player.getOffhandItem().is(Items.FISHING_ROD)) {
			return InteractionHand.OFF_HAND;
		}

		return null;
	}

	private static void notify(Minecraft mc, String key, ChatFormatting color) {
		LocalPlayer player = mc.player;
		if (player != null) {
			player.sendOverlayMessage(Component.translatable(key).withStyle(color));
		}
	}
}
