package com.gustavo.fnaf;

import java.util.Locale;

/** Аниматроники: id, интервал рулетки, название и тип защитной механики. */
public enum Animatronic {
	BONNIE("bonnie", "Бонни", 5 * 20, true),
	CHICA("chica", "Чика", 5 * 20, true),
	FREDDY("freddy", "Фредди", 3 * 20, true),
	FOXY("foxy", "Фокси", 7 * 20, true);

	public static final int DEFAULT_AI = 10;

	public final String id;
	public final String title;
	public final int intervalTicks;
	/** true — аниматроник должен отступать при закрытой двери; false — использует другую защитную механику. */
	public final boolean doorBased;
	/** Может ли этот конкретный аниматроник занимать дверной проём и блокировать других. */
	public final boolean canBlockDoor;

	Animatronic(String id, String title, int intervalTicks, boolean doorBased) {
		this(id, title, intervalTicks, doorBased, false);
	}

	Animatronic(String id, String title, int intervalTicks, boolean doorBased, boolean canBlockDoor) {
		this.id = id;
		this.title = title;
		this.intervalTicks = intervalTicks;
		this.doorBased = doorBased;
		this.canBlockDoor = canBlockDoor;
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
