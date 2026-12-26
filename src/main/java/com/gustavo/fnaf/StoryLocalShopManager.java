package com.gustavo.fnaf;

import java.util.List;
import java.util.Locale;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Purchases and round-scoped stock for the Story Mode tablet shop. */
public final class StoryLocalShopManager {
	private record Item(String id, String title, int price, int limit, boolean slot, boolean instant) {}

	private static final List<Item> ITEMS = List.of(
			new Item("mimic_ball", "Мимик бол", 0, 1, false, true),
			new Item("rewind", "Перемотка", 3, 2, false, true),
			new Item("battery", "Батарея", 5, 3, false, true),
			new Item("golden_cupcake", "Золотой кекс", 8, 2, true, false),
			new Item("vanny_mask", "Маска V.A.N.N.Y", 12, 2, true, false),
			new Item("laser_doors", "Лазерные двери", 12, 2, true, false),
			new Item("trap", "Капкан", 15, 1, true, false),
			new Item("deadcoin", "Дедкоин", 18, 1, true, false),
			new Item("warped_clock", "Искажённые часы", 20, 1, false, true),
			new Item("dry_shrub_jar", "Банка с сухим кустиком", 150, 1, false, false));

	private StoryLocalShopManager() {}

	public static List<String> catalog(MinecraftServer server) {
		StoryModeData data = requireNight(server);
		int slots = slotLimit(data);
		long used = data.getLocalItemInventory().stream().filter(StoryLocalShopManager::usesSlot).count();
		return ITEMS.stream().map(item -> {
			int price = item.id().equals("mimic_ball") ? mimicPrice(data) : discountedPrice(data, item.price());
			int limit = purchaseLimit(data, item);
			String status = item.id().equals("dry_shrub_jar") && data.hasPurchasedDryShrubJar()
					? " [УЖЕ КУПЛЕНО ЗА ЖИЗНЬ]"
					: " [" + data.getLocalItemPurchaseCount(item.id()) + "/" + limit + "]";
			if (item.slot()) status += " [СЛОТ]";
			if (item.id().equals("mimic_ball") && data.getLocalItemPurchaseHistory().isEmpty()) status += " [СНАЧАЛА КУПИ ДРУГОЙ ТОВАР]";
			return item.id() + " — " + item.title() + " — " + price + " ЛМ" + status;
		}).toList();
	}

	public static List<String> inventory(MinecraftServer server) {
		StoryModeData data = requireNight(server);
		List<String> items = data.getLocalItemInventory();
		if (items.isEmpty()) return List.of("Инвентарь активных предметов пуст.");
		List<String> result = new java.util.ArrayList<>();
		for (int i = 0; i < items.size(); i++) {
			String id = items.get(i);
			String title = ITEMS.stream().filter(item -> item.id().equals(id)).map(Item::title).findFirst().orElse(id);
			String detail = id.equals("golden_cupcake") ? " — накоплено " + data.getLocalItemValue(i) + " ЛМ"
					: id.equals("trap") ? " — сработает автоматически при скримере" : "";
			result.add((i + 1) + ". " + title + detail);
		}
		return result;
	}

	public static String use(MinecraftServer server, ServerPlayer player, int slot, String targetId) {
		StoryModeData data = requireNight(server);
		List<String> items = data.getLocalItemInventory();
		int index = slot - 1;
		if (index < 0 || index >= items.size()) throw new IllegalStateException("В этом слоте нет предмета.");
		String id = items.get(index);
		switch (id) {
			case "golden_cupcake" -> {
				int value = data.getLocalItemValue(index);
				data.removeLocalItem(index);
				data.addLocalCoins(value);
				return "Золотой кекс обменян на " + value + " ЛМ.";
			}
			case "vanny_mask" -> {
				if (!NightManager.activateVannyMask(player)) throw new IllegalStateException("Маска V.A.N.N.Y уже действует.");
				data.removeLocalItem(index);
				return "Маска V.A.N.N.Y активирована на 15 секунд.";
			}
			case "laser_doors" -> {
				if (!NightManager.activateLaserDoors(player)) throw new IllegalStateException("Лазерные двери уже заблокированы.");
				data.removeLocalItem(index);
				return "Лазерные двери активированы на 15 секунд.";
			}
			case "trap" -> throw new IllegalStateException("Капкан срабатывает автоматически при скримере; вручную активировать его не нужно.");
			case "deadcoin" -> {
				if (targetId == null || targetId.isBlank()) throw new IllegalStateException("Укажи цель: /fnaf story tablet use " + slot + " <animatronic_id>.");
				if (!NightManager.useDeadcoin(player, targetId)) throw new IllegalStateException("Этого аниматроника нельзя выбрать: он не активен, уже покинул игровую зону или указан неверный ID.");
				data.removeLocalItem(index);
				return "Дедкоин использован.";
			}
			default -> throw new IllegalStateException("Этот предмет не требует ручной активации.");
		}
	}

	public static int buy(MinecraftServer server, String itemId) {
		StoryModeData data = requireNight(server);
		Item item = ITEMS.stream().filter(value -> value.id().equals(itemId)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Неизвестный товар локального магазина: " + itemId));

		if (item.id().equals("mimic_ball")) return buyMimic(data);
		if (item.id().equals("dry_shrub_jar") && data.hasPurchasedDryShrubJar())
			throw new IllegalStateException("Банку с сухим кустиком можно купить только один раз за жизнь игрока.");

		int limit = purchaseLimit(data, item);
		if (data.getLocalItemPurchaseCount(item.id()) >= limit)
			throw new IllegalStateException("Лимит покупок этого товара на текущую ночь исчерпан.");

		int price = discountedPrice(data, item.price());
		if (data.getLocalCoins() < price && !hasLoan(data, data.getLocalCoins() - price))
			throw new IllegalStateException("Недостаточно ЛМ. Нужно: " + price);

		if (item.slot() && data.getLocalItemInventory().stream().filter(StoryLocalShopManager::usesSlot).count() >= slotLimit(data))
			throw new IllegalStateException("Нет свободных слотов предметов.");

		data.setLocalCoins(data.getLocalCoins() - price);
		applyPurchase(data, item);
		if (item.id().equals("dry_shrub_jar")) data.markDryShrubJarPurchased();
		return price;
	}

	private static int buyMimic(StoryModeData data) {
		List<String> history = data.getLocalItemPurchaseHistory();
		String sourceId = null;
		for (int i = history.size() - 1; i >= 0; i--) {
			String candidate = history.get(i);
			if (!candidate.equals("mimic_ball")) {
				sourceId = candidate;
				break;
			}
		}
		if (sourceId == null) throw new IllegalStateException("Мимик бол нельзя купить первым товаром.");
		final String selectedSourceId = sourceId;
		Item source = ITEMS.stream().filter(value -> value.id().equals(selectedSourceId)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Последний товар нельзя скопировать."));
		if (data.getLocalItemPurchaseCount("mimic_ball") >= purchaseLimit(data,
				ITEMS.stream().filter(value -> value.id().equals("mimic_ball")).findFirst().orElseThrow()))
			throw new IllegalStateException("Лимит Мимик бола на эту ночь исчерпан.");
		int sourcePrice = discountedPrice(data, source.price());
		int price = (int) Math.round(sourcePrice * 1.5);
		if (data.getLocalCoins() < price && !hasLoan(data, data.getLocalCoins() - price))
			throw new IllegalStateException("Недостаточно ЛМ. Нужно: " + price);
		if (source.slot() && data.getLocalItemInventory().stream().filter(StoryLocalShopManager::usesSlot).count() >= slotLimit(data))
			throw new IllegalStateException("Для копии нет свободного слота.");
		data.setLocalCoins(data.getLocalCoins() - price);
		applyPurchase(data, source);
		data.recordLocalItemPurchase("mimic_ball");
		return price;
	}

	private static void applyPurchase(StoryModeData data, Item item) {
		switch (item.id()) {
			case "rewind" -> NightManager.rewindOneHour();
			case "battery" -> NightManager.restoreBatteryTenPercent();
			case "warped_clock" -> { data.recordLocalItemPurchase(item.id()); NightManager.skipOneHour(); }
			case "dry_shrub_jar" -> data.recordLocalItemPurchase(item.id());
			default -> data.addLocalItem(item.id());
		}
		if (item.instant() && !item.id().equals("dry_shrub_jar") && !item.id().equals("warped_clock")) data.recordLocalItemPurchase(item.id());
	}

	private static boolean usesSlot(String id) {
		return id.equals("golden_cupcake") || id.equals("vanny_mask") || id.equals("laser_doors")
				|| id.equals("trap") || id.equals("deadcoin");
	}

	private static int slotLimit(StoryModeData data) {
		if (data.ownsStoryUpgrade("storage_1")) return 10;
		if (data.ownsStoryUpgrade("storage")) return 7;
		return 5;
	}

	private static int purchaseLimit(StoryModeData data, Item item) {
		int bonus = data.ownsStoryUpgrade("extra_gift_1") ? 2 : data.ownsStoryUpgrade("extra_gift") ? 1 : 0;
		return item.id().equals("dry_shrub_jar") ? item.limit() : item.limit() + bonus;
	}

	private static int discountedPrice(StoryModeData data, int base) {
		double multiplier = data.ownsStoryUpgrade("discount_1") ? 0.75
				: data.ownsStoryUpgrade("discount") ? 0.90 : 1.0;
		return (int) Math.round(base * multiplier);
	}

	private static int mimicPrice(StoryModeData data) {
		List<String> history = data.getLocalItemPurchaseHistory();
		for (int i = history.size() - 1; i >= 0; i--) {
			String id = history.get(i);
			if (id.equals("mimic_ball")) continue;
			Item item = ITEMS.stream().filter(value -> value.id().equals(id)).findFirst().orElse(null);
			if (item != null) return (int) Math.round(discountedPrice(data, item.price()) * 1.5);
		}
		return 0;
	}

	private static boolean hasLoan(StoryModeData data, int resultingBalance) {
		if (data.ownsStoryUpgrade("felix_loan_2")) return true;
		if (data.ownsStoryUpgrade("felix_loan_1")) return resultingBalance >= -14;
		if (data.ownsStoryUpgrade("felix_loan")) return resultingBalance >= -8;
		return false;
	}

	private static StoryModeData requireNight(MinecraftServer server) {
		StoryModeData data = StoryModeData.get(server);
		if (!data.isRunActive() || data.getStage() != StoryModeData.Stage.NIGHT || !NightManager.isRunning())
			throw new IllegalStateException("Локальный магазин доступен только во время активной сюжетной ночи.");
		return data;
	}
}
