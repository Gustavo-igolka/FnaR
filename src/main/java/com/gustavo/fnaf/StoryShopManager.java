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


	private record ChicaItem(String id, String title, double easyPrice, boolean slot) {}
	private static final List<ChicaItem> CHICA_ITEMS = List.of(
			new ChicaItem("super_clock", "Сверх-часы", 3, true),
			new ChicaItem("ultra_battery", "Ультрабатарея", 6, true),
			new ChicaItem("ultra_cupcake", "Ультра-кекс", 7, true),
			new ChicaItem("ultra_trap", "Ультра-капкан", 22, true),
			new ChicaItem("ultra_doorway", "Ультра-дверной проём", 10, false),
			new ChicaItem("ultra_dice", "Ультра-кубики", 10, false),
			new ChicaItem("ultra_gift", "Ультра-подарок", 11, true),
			new ChicaItem("ultra_mouse", "Ультра-мышь", 12, false),
			new ChicaItem("ultra_deadcoin", "Ультра-дедкоин", 25, true),
			new ChicaItem("ultra_mimic_ball", "Ультра-мимик бол", 15.5, true),
			new ChicaItem("ultra_bomb", "Ультра-бомба", 15.5, true));

	public static List<String> catalog(MinecraftServer server) {
		StoryModeData data = StoryModeData.get(server);
		if (data.getSelectedShop().equals("rockstar_chica")) {
			return CHICA_ITEMS.stream().map(i -> i.id() + " — " + i.title() + " — "
					+ String.format(java.util.Locale.ROOT, "%.1f ГМ", price(data, i.easyPrice()))).toList();
		}
		throw new IllegalStateException("Каталог этого продавца ещё не подключён.");
	}

	private static double price(StoryModeData data, double easyPrice) {
		return switch (data.getDifficulty()) {
			case EASY -> easyPrice;
			case NORMAL -> easyPrice + 1.5;
			case HARD -> easyPrice + 3.0;
		};
	}

	/** Purchases a persistent Rockstar Chica ability item. */
	public static double buy(MinecraftServer server, String itemId) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP)
			throw new IllegalStateException("Покупки доступны только в межраундовом магазине.");
		if (!"rockstar_chica".equals(data.getSelectedShop()))
			throw new IllegalStateException("Покупки пока подключены только для Rockstar Chica.");
		ChicaItem item = CHICA_ITEMS.stream().filter(i -> i.id().equals(itemId)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Неизвестный предмет: " + itemId));
		if (data.getStoryItems().contains(itemId))
			throw new IllegalStateException("Этот предмет уже куплен в текущем забеге.");
		double cost = price(data, item.easyPrice());
		if (data.getGlobalCoins() + 1.0e-6 < cost)
			throw new IllegalStateException("Недостаточно ГМ. Нужно: " + String.format(java.util.Locale.ROOT, "%.1f", cost));
		data.setGlobalCoins(data.getGlobalCoins() - cost);
		data.addStoryItem(itemId);
		data.countVisitPurchase();
		return cost;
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
