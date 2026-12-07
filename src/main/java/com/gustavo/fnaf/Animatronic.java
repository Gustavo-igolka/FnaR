package com.gustavo.fnaf;

import java.util.Locale;

/** Аниматроники: идентификатор, параметры ИИ и тип поведения. */
public enum Animatronic {
	BONNIE("bonnie", "Бонни", 5 * 20, true),
	CHICA("chica", "Чика", 5 * 20, true),
	FREDDY("freddy", "Фредди", 3 * 20, true),
	FOXY("foxy", "Фокси", 7 * 20, true),
	GOLDEN_FREDDY("golden_freddy", "Golden Freddy", 0, false, false, 0, 40, true),
	ENDO_01("endo_01", "Endo-01", 0, false, false, 0, 30, true);

	public static final int DEFAULT_AI = 10;

	public final String id;
	public final String title;
	public final int intervalTicks;
	/** true — аниматроник использует обычную дверную защиту. */
	public final boolean doorBased;
	/** Может ли этот конкретный аниматроник занимать дверной проём и блокировать других. */
	public final boolean canBlockDoor;
	/** ИИ по умолчанию; специальные встречи по умолчанию выключены. */
	public final int defaultAi;
	/** Знаменатель вероятности для encounter-механик: AI / N. */
	public final int chanceDenominator;
	/** true — аниматроник не использует обычный маршрут и создаётся по событию. */
	public final boolean encounterBased;

	Animatronic(String id, String title, int intervalTicks, boolean doorBased) {
		this(id, title, intervalTicks, doorBased, false, DEFAULT_AI, 0, false);
	}

	Animatronic(String id, String title, int intervalTicks, boolean doorBased, boolean canBlockDoor) {
		this(id, title, intervalTicks, doorBased, canBlockDoor, DEFAULT_AI, 0, false);
	}

	Animatronic(String id, String title, int intervalTicks, boolean doorBased,
			boolean canBlockDoor, int defaultAi, int chanceDenominator, boolean encounterBased) {
		this.id = id;
		this.title = title;
		this.intervalTicks = intervalTicks;
		this.doorBased = doorBased;
		this.canBlockDoor = canBlockDoor;
		this.defaultAi = defaultAi;
		this.chanceDenominator = chanceDenominator;
		this.encounterBased = encounterBased;
	}

	public static Animatronic byId(String s) {
		String low = s.toLowerCase(Locale.ROOT);
		for (Animatronic a : values()) {
			if (a.id.equals(low)) return a;
		}
		return null;
	}

	/** Ключ маршрута. У Фредди можно несколько маршрутов (1..9), у остальных только 1. */
	public String routeKey(int n) {
		return id + "_" + (this == FREDDY ? n : 1);
	}
}
