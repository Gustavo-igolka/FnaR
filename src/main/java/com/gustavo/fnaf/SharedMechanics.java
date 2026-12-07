package com.gustavo.fnaf;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;
import java.util.UUID;

/**
 * Общие блокировки и таймеры, используемые разными аниматрониками.
 * Перемещение и конкретные реакции остаются ответственностью самих аниматроников.
 */
public final class SharedMechanics {
	public enum DoorSide { LEFT, RIGHT }

	private static UUID windowOccupant;
	private static final Queue<UUID> windowQueue = new ArrayDeque<>();

	private static final UUID[] ventOccupants = new UUID[15];
	private static final Map<UUID, Integer> ventCellsByEntity = new HashMap<>();
	@SuppressWarnings("unchecked")
	private static final Queue<UUID>[] ventQueues = new Queue[15];

	private static final Map<DoorSide, UUID> doorBlockers = new EnumMap<>(DoorSide.class);
	private static int guardProtectionTicks;
	private static int activeVentLureCell = -1;

	static {
		for (int i = 0; i < ventQueues.length; i++) ventQueues[i] = new ArrayDeque<>();
	}

	private SharedMechanics() {}

	// ---------- переднее окно: один общий слот и FIFO-очередь ----------

	/** true, если аниматроник уже занял окно или получил свободный слот. */
	public static boolean requestWindow(UUID entity) {
		if (entity == null) return false;
		if (entity.equals(windowOccupant)) return true;
		if (windowOccupant == null && windowQueue.isEmpty()) {
			windowOccupant = entity;
			return true;
		}
		if (!windowQueue.contains(entity)) windowQueue.add(entity);
		return false;
	}

	public static void releaseWindow(UUID entity) {
		if (entity == null) return;
		windowQueue.remove(entity);
		if (entity.equals(windowOccupant)) {
			windowOccupant = windowQueue.poll();
		}
	}

	public static boolean isWindowOccupant(UUID entity) {
		return entity != null && entity.equals(windowOccupant);
	}

	public static UUID getWindowOccupant() {
		return windowOccupant;
	}

	// ---------- вентиляция: 15 ячеек, один аниматроник на ячейку ----------

	public static int ventCellIndex(int column, int row) {
		if (column < 0 || column >= 5 || row < 0 || row >= 3) return -1;
		return row * 5 + column;
	}

	/**
	 * Запрашивает ячейку. При занятости ставит аниматроника в FIFO-очередь.
	 * Перед переходом в следующую ячейку владелец должен освободить текущую.
	 */
	public static boolean requestVentCell(UUID entity, int cell) {
		if (entity == null || cell < 0 || cell >= ventOccupants.length) return false;
		if (entity.equals(ventOccupants[cell])) return true;
		Integer current = ventCellsByEntity.get(entity);
		if (current != null && current != cell) return false;
		if (ventOccupants[cell] == null
				&& (ventQueues[cell].isEmpty() || entity.equals(ventQueues[cell].peek()))) {
			ventQueues[cell].remove(entity);
			ventOccupants[cell] = entity;
			ventCellsByEntity.put(entity, cell);
			return true;
		}
		if (!ventQueues[cell].contains(entity)) ventQueues[cell].add(entity);
		return false;
	}

	public static void releaseVentCell(UUID entity, int cell) {
		if (entity == null || cell < 0 || cell >= ventOccupants.length) return;
		ventQueues[cell].remove(entity);
		if (entity.equals(ventOccupants[cell])) {
			ventCellsByEntity.remove(entity);
			ventOccupants[cell] = null;
		}
	}

	public static void cancelVentWait(UUID entity) {
		if (entity == null) return;
		for (Queue<UUID> queue : ventQueues) queue.remove(entity);
	}

	public static boolean isWaitingForVentCell(UUID entity, int cell) {
		return entity != null && cell >= 0 && cell < ventQueues.length && ventQueues[cell].contains(entity);
	}

	/**
	 * Атомарно переносит резервацию из текущей ячейки в следующую.
	 * Если следующая ячейка занята, сохраняет место в очереди и не освобождает текущую.
	 */
	public static boolean tryAdvanceVentCell(UUID entity, int currentCell, int nextCell) {
		if (entity == null || currentCell < 0 || currentCell >= 15 || nextCell < 0 || nextCell >= 15) return false;
		if (!entity.equals(ventOccupants[currentCell])) return false;

		UUID nextOwner = ventOccupants[nextCell];
		if (nextOwner != null && !nextOwner.equals(entity)) {
			if (!ventQueues[nextCell].contains(entity)) ventQueues[nextCell].add(entity);
			return false;
		}
		if (nextOwner == null && !ventQueues[nextCell].isEmpty()) {
			if (!entity.equals(ventQueues[nextCell].peek())) {
				if (!ventQueues[nextCell].contains(entity)) ventQueues[nextCell].add(entity);
				return false;
			}
			ventQueues[nextCell].poll();
		}

		ventQueues[nextCell].remove(entity);
		ventOccupants[nextCell] = entity;
		ventOccupants[currentCell] = null;
		ventCellsByEntity.put(entity, nextCell);
		return true;
	}

	public static UUID getVentCellOccupant(int cell) {
		return cell >= 0 && cell < ventOccupants.length ? ventOccupants[cell] : null;
	}

	public static int getVentCell(UUID entity) {
		return entity == null ? -1 : ventCellsByEntity.getOrDefault(entity, -1);
	}

	// ---------- выборочная блокировка дверных проёмов ----------

	/** Только аниматроники с canBlock=true могут занимать дверной проём. */
	public static boolean tryBlockDoor(UUID entity, DoorSide side, boolean canBlock) {
		if (!canBlock || entity == null || side == null) return false;
		UUID owner = doorBlockers.get(side);
		if (owner != null && !owner.equals(entity)) return false;
		doorBlockers.put(side, entity);
		return true;
	}

	public static boolean isDoorBlocked(DoorSide side, UUID exceptEntity) {
		UUID owner = doorBlockers.get(side);
		return owner != null && !owner.equals(exceptEntity);
	}

	public static void releaseDoor(UUID entity) {
		if (entity == null) return;
		doorBlockers.values().removeIf(entity::equals);
	}

	// ---------- короткая защита охранника после опасной атаки ----------

	public static void beginGuardProtection() {
		guardProtectionTicks = 60;
	}

	public static boolean isGuardProtected() {
		return guardProtectionTicks > 0;
	}

	public static int getGuardProtectionTicks() {
		return guardProtectionTicks;
	}

	/**
	 * Устанавливает единственную аудиоловушку вентиляции.
	 * Новая установка заменяет предыдущую; ловушка сохраняется до новой установки
	 * или завершения ночи.
	 */
	public static boolean placeVentLure(int cell) {
		if (cell < 0 || cell >= ventOccupants.length) return false;
		activeVentLureCell = cell;
		return true;
	}

	public static int getActiveVentLureCell() {
		return activeVentLureCell;
	}

	/**
	 * Возвращает силу воздействия звука для указанной клетки:
	 * 2 — центральная клетка, 1 — одна из восьми соседних клеток, 0 — вне 3×3.
	 */
	public static int getVentLureStrength(int cell) {
		if (activeVentLureCell < 0 || cell < 0 || cell >= ventOccupants.length) return 0;
		int dx = Math.abs((activeVentLureCell % 5) - (cell % 5));
		int dy = Math.abs((activeVentLureCell / 5) - (cell / 5));
		if (dx > 1 || dy > 1) return 0;
		return dx == 0 && dy == 0 ? 2 : 1;
	}

	public static void tick() {
		if (guardProtectionTicks > 0) guardProtectionTicks--;
	}

	/** Освобождает все общие резервации при завершении ночи. */
	public static void reset() {
		windowOccupant = null;
		windowQueue.clear();
		Arrays.fill(ventOccupants, null);
		ventCellsByEntity.clear();
		for (Queue<UUID> queue : ventQueues) queue.clear();
		doorBlockers.clear();
		guardProtectionTicks = 0;
		activeVentLureCell = -1;
	}

	/** Удаляет все резервации конкретного аниматроника при его исчезновении. */
	public static void releaseAll(UUID entity) {
		if (entity == null) return;
		releaseWindow(entity);
		Integer cell = ventCellsByEntity.get(entity);
		if (cell != null) releaseVentCell(entity, cell);
		cancelVentWait(entity);
		releaseDoor(entity);
	}
}
