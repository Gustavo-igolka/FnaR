package com.gustavo.fnaf;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Геометрия вентиляционной карты 5×3 и поиск кратчайшего пути от верхнего входа к выходу. */
public final class VentNetwork {
	public static final int COLUMNS = 5;
	public static final int ROWS = 3;
	public static final int CELL_COUNT = COLUMNS * ROWS;
	public static final int LEFT_EXIT = 0;
	public static final int RIGHT_EXIT = COLUMNS - 1;

	private VentNetwork() {}

	public static int cell(int column, int row) {
		return SharedMechanics.ventCellIndex(column, row);
	}

	public static int column(int cell) {
		return cell < 0 || cell >= CELL_COUNT ? -1 : cell % COLUMNS;
	}

	public static int row(int cell) {
		return cell < 0 || cell >= CELL_COUNT ? -1 : cell / COLUMNS;
	}

	/** Возвращает список индексов ячеек от верхнего входа до левого/правого нижнего выхода. */
	public static List<Integer> findPathFromTop(int entryColumn, boolean leftExit) {
		if (entryColumn < 0 || entryColumn >= COLUMNS) return List.of();
		int start = cell(entryColumn, 0);
		int goal = cell(leftExit ? LEFT_EXIT : RIGHT_EXIT, ROWS - 1);

		int[] previous = new int[CELL_COUNT];
		java.util.Arrays.fill(previous, -1);
		boolean[] visited = new boolean[CELL_COUNT];
		ArrayDeque<Integer> queue = new ArrayDeque<>();
		queue.add(start);
		visited[start] = true;

		while (!queue.isEmpty()) {
			int current = queue.removeFirst();
			if (current == goal) break;
			int col = column(current);
			int row = row(current);
			int[] neighbors = {
				col > 0 ? cell(col - 1, row) : -1,
				col + 1 < COLUMNS ? cell(col + 1, row) : -1,
				row > 0 ? cell(col, row - 1) : -1,
				row + 1 < ROWS ? cell(col, row + 1) : -1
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
