package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.server.MinecraftServer;

/** Server-side selection flow for the inter-round vendor shops. */
public final class StoryShopManager {
	private static final List<String> ORDINARY_VENDORS = List.of(
			"rockstar_freddy", "rockstar_bonnie", "rockstar_chica",
			"rockstar_foxy", "spring_bonnie", "fredbear", "nightmare",
			"fazent", "glitchtrap", "candy_cadet", "el_chip");

	private StoryShopManager() {}

	/** Offers three distinct ordinary vendors for the current shop visit. */
	public static List<String> generateOffers(MinecraftServer server) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP)
			throw new IllegalStateException("Сейчас нельзя открыть межраундовый магазин.");
		List<String> pool = new ArrayList<>(ORDINARY_VENDORS);
		Collections.shuffle(pool);
		List<String> offers = List.copyOf(pool.subList(0, 3));
		data.setShopOffers(offers);
		return offers;
	}

	public static void choose(MinecraftServer server, String vendor) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP)
			throw new IllegalStateException("Сейчас нельзя выбирать продавца.");
		if (!data.chooseShop(vendor))
			throw new IllegalStateException("Продавец не входит в текущие предложения или уже выбран.");
	}

	/** Reroll cost rises by 2 LM each time and is reset when leaving the shop. */
	public static int reroll(MinecraftServer server) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP || data.getShopOffers().isEmpty())
			throw new IllegalStateException("Сначала открой предложения продавцов.");
		if (!data.getSelectedShop().isEmpty())
			throw new IllegalStateException("После выбора продавца обновлять предложения нельзя.");
		int cost = data.nextShopRerollCost();
		if (data.getLocalCoins() < cost)
			throw new IllegalStateException("Недостаточно ЛМ для обновления предложений. Нужно: " + cost);
		data.setLocalCoins(data.getLocalCoins() - cost);
		data.incrementShopRerolls();
		return cost;
	}

	/** Leaving the chosen vendor closes this shop visit and unlocks quota selection. */
	public static void leave(MinecraftServer server) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP)
			throw new IllegalStateException("Сейчас нельзя покинуть магазин.");
		if (data.getSelectedShop().isEmpty())
			throw new IllegalStateException("Сначала выбери одного из трёх предложенных продавцов.");
		data.clearShopVisit();
		data.setStage(StoryModeData.Stage.ANIMATRONIC_SELECTION);
	}
}
