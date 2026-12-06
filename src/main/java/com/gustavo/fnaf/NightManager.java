package com.gustavo.fnaf;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

/** Управляет ночью: спавн аниматроников и рулетка. */
public final class NightManager {
	public record Selection(Animatronic animatronic, int route) {}

	private static boolean running = false;
	private static boolean debug = false;
	private static ServerLevel level;
	private static final Map<Animatronic, AnimatronicEntity> entities = new EnumMap<>(Animatronic.class);
	private static final Map<Animatronic, Integer> timers = new EnumMap<>(Animatronic.class);
	private static final Map<UUID, Selection> selections = new HashMap<>();

	private NightManager() {}

	public static boolean isRunning() {
		return running;
	}

	public static boolean toggleDebug() {
		debug = !debug;
		return debug;
	}

	public static void select(UUID player, Selection s) {
		selections.put(player, s);
	}

	public static Selection getSelection(UUID player) {
		return selections.get(player);
	}

	public static void reset() {
		running = false;
		entities.clear();
		timers.clear();
		level = null;
	}

	/** Запуск ночи. Возвращает список аниматроников, которые не появились (нет маршрута). */
	public static List<Animatronic> start(ServerLevel lvl) {
		stop();
		level = lvl;
		FnafData data = FnafData.get(lvl.getServer());

		// убираем возможные остатки
		List<Entity> old = new ArrayList<>();
		lvl.getAllEntities().forEach(old::add);
		for (Entity e : old) {
			if (e instanceof AnimatronicEntity) e.discard();
		}

		List<Animatronic> missing = new ArrayList<>();
		for (Animatronic a : Animatronic.values()) {
			List<BlockPos> route = pickRoute(data, a, lvl);
			if (route == null) {
				missing.add(a);
				continue;
			}
			AnimatronicEntity e = ModRegistry.ENTITIES.get(a).create(lvl);
			if (e == null) continue;
			BlockPos p = route.get(0);
			e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0.0F, 0.0F);
			e.setRoute(route);
			lvl.addFreshEntity(e);
			entities.put(a, e);
			timers.put(a, 0);
		}
		running = true;
		return missing;
	}

	public static void stop() {
		for (AnimatronicEntity e : entities.values()) e.discard();
		entities.clear();
		timers.clear();
		running = false;
	}

	/** Для Фредди выбирается случайный из заданных маршрутов. */
	private static List<BlockPos> pickRoute(FnafData data, Animatronic a, ServerLevel lvl) {
		List<List<BlockPos>> options = new ArrayList<>();
		int max = a == Animatronic.FREDDY ? 9 : 1;
		for (int n = 1; n <= max; n++) {
			List<BlockPos> r = data.route(a.routeKey(n));
			if (r.size() >= 2) options.add(r);
		}
		if (options.isEmpty()) return null;
		return options.get(lvl.random.nextInt(options.size()));
	}

	public static void tick(MinecraftServer server) {
		if (!running || level == null) return;
		FnafData data = FnafData.get(server);

		for (Animatronic a : Animatronic.values()) {
			AnimatronicEntity e = entities.get(a);
			if (e == null || !e.isAlive()) continue;

			int t = timers.merge(a, 1, Integer::sum);
			if (t < a.intervalTicks) continue;
			timers.put(a, 0);

			int ai = data.getAi(a);
			int roll = level.random.nextInt(20) + 1;
			boolean hit = roll <= ai;
			if (debug) {
				server.getPlayerList().broadcastSystemMessage(Component.literal(
						"§7[FNAF] " + a.title + ": выпало " + roll + " (ИИ " + ai + ") — "
								+ (hit ? "§aшаг" : "§cстоит")), false);
			}
			if (hit) e.onRouletteHit();
		}
	}
}
