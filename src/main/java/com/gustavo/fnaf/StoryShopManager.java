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


	private record FreddyUpgrade(String id, String title, String effect, double easyPrice, String prerequisite) {}
	private static final List<FreddyUpgrade> FREDDY_UPGRADES = List.of(
			new FreddyUpgrade("reroll", "Реролл", "Меняет товары в ассортименте Rockstar Freddy; стоимость каждого следующего реролла растёт на 2 ГМ.", 2, null),
			new FreddyUpgrade("dice", "Кубики", "Первый реролл за посещение магазина бесплатный.", 4, null),
			new FreddyUpgrade("dice_alt", "Кубики*", "Открывает весь ассортимент Rockstar Freddy и отключает рероллы.", 7.5, "dice"),
			new FreddyUpgrade("investment", "Инвестиция", "В начале каждого раунда +2 ЛМ.", 6, null),
			new FreddyUpgrade("investment_1", "Инвестиция+", "В начале каждого раунда +8 ЛМ.", 15, "investment"),
			new FreddyUpgrade("investment_2", "Инвестиция++", "В начале каждого раунда +15 ЛМ.", 21, "investment_1"),
			new FreddyUpgrade("investment_cupcake", "Инвестиция кекс*", "Вместо 15 ЛМ в начале раунда выдаёт Золотой кекс.", 26, "investment_2"),
			new FreddyUpgrade("discount", "Скидка", "Снижает цены товаров локального магазина на 10%.", 11.5, null),
			new FreddyUpgrade("discount_1", "Скидка+", "Снижает цены товаров локального магазина на 25%.", 19.5, "discount"),
			new FreddyUpgrade("super_flashlight", "Супнарик", "Увеличивает размер и эффективность фонаря на 10%.", 17, null),
			new FreddyUpgrade("super_flashlight_1", "Супнарик+", "Увеличивает размер и эффективность фонаря на 25%.", 20, "super_flashlight"),
			new FreddyUpgrade("black_market", "Чёрная торговля", "Добавляет 1 кандидата к стандартному количеству аниматроников.", 4, null),
			new FreddyUpgrade("black_market_1", "Чёрная торговля+", "Добавляет 2 кандидата.", 7, "black_market"),
			new FreddyUpgrade("black_market_2", "Чёрная торговля++", "Добавляет 3 кандидата.", 10, "black_market_1"),
			new FreddyUpgrade("felix_loan", "Займ Феликса", "Разрешает долг до −8 ЛМ; отрицательный баланс в конце ночи приводит к смерти.", 6.5, null),
			new FreddyUpgrade("felix_loan_1", "Займ Феликса+", "Разрешает долг до −14 ЛМ.", 9.5, "felix_loan"),
			new FreddyUpgrade("felix_loan_2", "Займ Феликса++", "Снимает ограничение долга.", 11.5, "felix_loan_1"),
			new FreddyUpgrade("generator", "Генератор", "Начало ночи со 110% энергии.", 11.5, null),
			new FreddyUpgrade("generator_1", "Генератор+", "Начало ночи со 125% энергии.", 13.5, "generator"),
			new FreddyUpgrade("half_hour_generator", "Получасовой генератор*", "Первые 30 минут ночи энергия не расходуется.", 16.5, "generator_1"),
			new FreddyUpgrade("delayed_start", "Запоздалое начало", "Аниматроники не активируются первые 8 секунд ночи.", 19.5, null),
			new FreddyUpgrade("delayed_start_1", "Запоздалое начало+", "Аниматроники не активируются первые 15 секунд ночи.", 21.5, "delayed_start"),
			new FreddyUpgrade("extra_gift", "Дополнительный подарок", "Запас каждого товара локального магазина увеличивается на 1.", 25, null),
			new FreddyUpgrade("extra_gift_1", "Дополнительный подарок+", "Запас каждого товара локального магазина увеличивается на 2.", 29, "extra_gift"),
			new FreddyUpgrade("mini_multiplier", "Мини-множитель", "Каждая выплата ЛМ из мини-игры ×1,25.", 17, null),
			new FreddyUpgrade("mini_multiplier_1", "Мини-множитель+", "Каждая выплата ЛМ из мини-игры ×1,5.", 19, "mini_multiplier"),
			new FreddyUpgrade("mini_multiplier_2", "Мини-множитель++", "Каждая выплата ЛМ из мини-игры ×2.", 25, "mini_multiplier_1"),
			new FreddyUpgrade("money_block", "Денежная блокировка", "Увеличивает предусмотренную компенсацию за защиту в 1,5 раза.", 16, null),
			new FreddyUpgrade("money_block_1", "Денежная блокировка+", "Увеличивает предусмотренную компенсацию за защиту в 2 раза.", 19, "money_block"),
			new FreddyUpgrade("mask_ears", "Уши маске", "Маска больше не заглушает звуки.", 10, null),
			new FreddyUpgrade("cool_glasses", "Крутые очки*", "Заменяют маску очками, сохраняя её функциональность.", 20, "mask_ears"),
			new FreddyUpgrade("spawn_killer", "Спавн киллер", "Начало ночи с Дедкоином.", 57, null),
			new FreddyUpgrade("flash_drive", "Флешка", "В начале ночи выдаёт дополнительную случайную мини-игру.", 10, null),
			new FreddyUpgrade("refund", "Возврат", "Возвращает цену неиспользованных предметов из локального магазина.", 10, null),
			new FreddyUpgrade("refund_1", "Возврат+", "Возвращает 1,5× покупную стоимость подходящих неиспользованных предметов.", 15, "refund"),
			new FreddyUpgrade("spatial_audio", "Объёмный звук", "При аудиоприманке каждый аниматроник отдельно получает шанс 20% привлечься.", 17.5, null),
			new FreddyUpgrade("spatial_audio_1", "Объёмный звук+", "Шанс привлечения каждого аниматроника — 50%.", 21.5, "spatial_audio"),
			new FreddyUpgrade("magnet", "Магнит*", "Позволяет правой кнопкой мыши установить вторую ловушку.", 24, "spatial_audio_1"),
			new FreddyUpgrade("mini_reaper", "Мини-жнец", "В начале ночи случайно убивает одного активного аниматроника.", 34, null),
			new FreddyUpgrade("mini_reaper_1", "Мини-жнец+", "В начале ночи случайно убивает двух активных аниматроников.", 38, "mini_reaper"),
			new FreddyUpgrade("extender", "Продлитель", "Длительность AR-маски и лазерных дверей ×1,5.", 21, null),
			new FreddyUpgrade("extender_1", "Продлитель+", "Длительность AR-маски и лазерных дверей ×2.", 24, "extender"),
			new FreddyUpgrade("storage", "Кладовка", "Увеличивает слоты предметов с 5 до 7.", 7, null),
			new FreddyUpgrade("storage_1", "Кладовка+", "Увеличивает слоты предметов с 7 до 10.", 11, "storage"),
			new FreddyUpgrade("block_1", "Блок-1", "Начало ночи с Капканом.", 40.5, null),
			new FreddyUpgrade("quarantine", "Карантин", "Двери автоматически закрываются за последние 8 секунд ночи.", 9, null),
			new FreddyUpgrade("quarantine_1", "Карантин+", "Двери автоматически закрываются за последние 15 секунд ночи.", 16, "quarantine"),
			new FreddyUpgrade("quarantine_2", "Карантин++", "Двери автоматически закрываются за последние 30 секунд ночи.", 25, "quarantine_1"));

	private record BonnieMinigame(String id, String title, boolean winning, double easyPrice) {}
	private static final List<BonnieMinigame> BONNIE_MINIGAMES = List.of(
			new BonnieMinigame("minesweeper", "Сапёр", true, 15),
			new BonnieMinigame("cupcake", "Кекс", true, 15),
			new BonnieMinigame("sudoku", "Судоку", true, 15));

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
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP || data.getSelectedShop().isEmpty())
			throw new IllegalStateException("Сначала выбери продавца в межраундовом магазине.");
		if ("rockstar_bonnie".equals(data.getSelectedShop())) {
			return BONNIE_MINIGAMES.stream().map(i -> i.id() + " — " + i.title() + " — "
					+ formatPrice(price(data, i.easyPrice()))
					+ (data.isMinigameUnlocked(i.id()) ? " [ОТКРЫТА]" : " [ЗАКРЫТА]")
					+ (i.winning() ? " — победная мини-игра" : " — рекордная мини-игра")).toList();
		}
		if ("rockstar_chica".equals(data.getSelectedShop())) {
			return CHICA_ITEMS.stream().map(i -> i.id() + " — " + i.title() + " — "
					+ formatPrice(price(data, i.easyPrice()))).toList();
		}
		if ("rockstar_freddy".equals(data.getSelectedShop())) {
			return FREDDY_UPGRADES.stream().map(i -> {
				String status = data.ownsStoryUpgrade(i.id()) ? " [КУПЛЕНО]"
						: (i.prerequisite() != null && !data.ownsStoryUpgrade(i.prerequisite()) ? " [НУЖНО: " + i.prerequisite() + "]" : "");
				return i.id() + " — " + i.title() + " — " + formatPrice(price(data, i.easyPrice())) + status + " — " + i.effect();
			}).toList();
		}
		throw new IllegalStateException("Каталог этого продавца ещё не подключён.");
	}

	private static String formatPrice(double value) {
		return String.format(java.util.Locale.ROOT, "%.1f ГМ", value);
	}

	private static double price(StoryModeData data, double easyPrice) {
		return switch (data.getDifficulty()) {
			case EASY -> easyPrice;
			case NORMAL -> easyPrice + 1.5;
			case HARD -> easyPrice + 3.0;
		};
	}

	/** Purchases a persistent Rockstar Chica item or Rockstar Freddy upgrade. */
	public static double buy(MinecraftServer server, String itemId) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.SHOP)
			throw new IllegalStateException("Покупки доступны только в межраундовом магазине.");
		if ("rockstar_bonnie".equals(data.getSelectedShop())) {
			BonnieMinigame item = BONNIE_MINIGAMES.stream().filter(i -> i.id().equals(itemId)).findFirst()
					.orElseThrow(() -> new IllegalStateException("Неизвестная мини-игра Rockstar Bonnie: " + itemId));
			if (data.isMinigameUnlocked(item.id()))
				throw new IllegalStateException("Эта мини-игра уже открыта и не требует повторной покупки.");
			double cost = price(data, item.easyPrice());
			charge(data, cost);
			data.unlockMinigame(item.id());
			data.countVisitPurchase();
			return cost;
		}
		if ("rockstar_chica".equals(data.getSelectedShop())) {
			ChicaItem item = CHICA_ITEMS.stream().filter(i -> i.id().equals(itemId)).findFirst()
					.orElseThrow(() -> new IllegalStateException("Неизвестный предмет: " + itemId));
			double cost = price(data, item.easyPrice());
			charge(data, cost);
			data.addStoryItem(itemId);
			data.countVisitPurchase();
			return cost;
		}
		if ("rockstar_freddy".equals(data.getSelectedShop())) {
			FreddyUpgrade item = FREDDY_UPGRADES.stream().filter(i -> i.id().equals(itemId)).findFirst()
					.orElseThrow(() -> new IllegalStateException("Неизвестное улучшение Rockstar Freddy: " + itemId));
			if (data.ownsStoryUpgrade(item.id()))
				throw new IllegalStateException("Это улучшение уже куплено.");
			if (item.prerequisite() != null && !data.ownsStoryUpgrade(item.prerequisite()))
				throw new IllegalStateException("Сначала требуется улучшение: " + item.prerequisite());
			double cost = price(data, item.easyPrice());
			charge(data, cost);
			if (item.prerequisite() != null) data.replaceStoryUpgrade(item.prerequisite(), item.id());
			else data.addStoryUpgrade(item.id());
			data.countVisitPurchase();
			return cost;
		}
		throw new IllegalStateException("Покупки пока подключены только для Rockstar Freddy, Rockstar Bonnie и Rockstar Chica.");
	}

	private static void charge(StoryModeData data, double cost) {
		if (data.getGlobalCoins() + 1.0e-6 < cost)
			throw new IllegalStateException("Недостаточно ГМ. Нужно: " + formatPrice(cost));
		data.setGlobalCoins(data.getGlobalCoins() - cost);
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
