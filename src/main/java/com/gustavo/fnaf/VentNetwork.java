package com.gustavo.fnaf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Полностью виртуальная вентиляционная сеть 5×3.
 * Координаты в документации и интерфейсе записываются как строка-столбец (1-based).
 * Старт — 1-3; выходы — 3-1 и 3-5.
 * Сетка не использует мир Minecraft, BlockPos или навигацию сущностей.
 */
public final class VentNetwork {
	public static final int COLUMNS = 5;
	public static final int ROWS = 3;
	public static final int CELL_COUNT = COLUMNS * ROWS;
	public static final int START_CELL = cell(2, 0);
	public static final int LEFT_EXIT = cell(0, ROWS - 1);
	public static final int RIGHT_EXIT = cell(COLUMNS - 1, ROWS - 1);
	public static final int ALL_CELLS_MASK = (1 << CELL_COUNT) - 1;

	private VentNetwork() {}

	/** Внутренний индекс по столбцу и строке (оба аргумента 0-based). */
	public static int cell(int column, int row) {
		return column < 0 || column >= COLUMNS || row < 0 || row >= ROWS ? -1 : row * COLUMNS + column;
	}

	public static int column(int cell) {
		return cell < 0 || cell >= CELL_COUNT ? -1 : cell % COLUMNS;
	}

	public static int row(int cell) {
		return cell < 0 || cell >= CELL_COUNT ? -1 : cell / COLUMNS;
	}

	/** 1-based координаты клетки для сообщений и отладки. */
	public static String label(int cell) {
		return cell < 0 || cell >= CELL_COUNT ? "?" : (row(cell) + 1) + "-" + (column(cell) + 1);
	}

	public static boolean isStart(int cell) {
		return cell == START_CELL;
	}

	public static boolean isExit(int cell) {
		return cell == LEFT_EXIT || cell == RIGHT_EXIT;
	}

	/**
	 * Строит кратчайший ортогональный путь из 1-3 в выбранный выход.
	 * Выбор выхода остаётся за индивидуальной логикой аниматроника.
	 */
	public static List<Integer> findPathToExit(boolean leftExit) {
		int goal = leftExit ? LEFT_EXIT : RIGHT_EXIT;
		int[] previous = new int[CELL_COUNT];
		java.util.Arrays.fill(previous, -1);
		boolean[] visited = new boolean[CELL_COUNT];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add(START_CELL);
		visited[START_CELL] = true;

		while (!queue.isEmpty()) {
			int current = queue.removeFirst();
			if (current == goal) break;
			int col = column(current), row = row(current);
			int[] neighbors = {
				row + 1 < ROWS ? cell(col, row + 1) : -1,
				col > 0 ? cell(col - 1, row) : -1,
				col + 1 < COLUMNS ? cell(col + 1, row) : -1,
				row > 0 ? cell(col, row - 1) : -1
			};
			for (int next : neighbors) {
				if (next < 0 || visited[next]) continue;
				visited[next] = true;
				previous[next] = current;
				queue.addLast(next);
			}
		}

		if (!visited[goal]) return List.of();
		List<Integer> path = new ArrayList<>();
		for (int at = goal; at != -1; at = previous[at]) path.add(at);
		Collections.reverse(path);
		return List.copyOf(path);
	}
}
