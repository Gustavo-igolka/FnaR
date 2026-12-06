package com.gustavo.fnaf;

import java.util.Locale;

/** Четыре аниматроника: id, интервал рулетки (в тиках, 20 тиков = 1 сек), название. */
public enum Animatronic {
	BONNIE("bonnie", "Бонни", 5 * 20),
	CHICA("chica", "Чика", 5 * 20),
	FREDDY("freddy", "Фредди", 3 * 20),
	FOXY("foxy", "Фокси", 7 * 20);

	public static final int DEFAULT_AI = 10;

	public final String id;
	public final String title;
	public final int intervalTicks;

	Animatronic(String id, String title, int intervalTicks) {
		this.id = id;
		this.title = title;
		this.intervalTicks = intervalTicks;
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
