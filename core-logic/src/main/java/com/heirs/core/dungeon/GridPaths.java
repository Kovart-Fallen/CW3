package com.heirs.core.dungeon;

import java.util.ArrayDeque;
import java.util.Arrays;

/** Простые обходы сетки. BFS служит эталоном (оракулом) для проверки A* (этап 4). */
public final class GridPaths {

    private GridPaths() {
    }

    /**
     * Длины кратчайших путей (по 4 соседям) от {@code from} до каждой клетки.
     * Значение -1 — клетка недостижима или непроходима. Индексация: {@code dist[y][x]}.
     */
    public static int[][] bfsDistances(Grid grid, Point from) {
        int[][] dist = new int[grid.height()][grid.width()];
        for (int[] row : dist) {
            Arrays.fill(row, -1);
        }
        if (!grid.isWalkable(from)) {
            return dist;
        }
        ArrayDeque<Point> queue = new ArrayDeque<>();
        dist[from.y()][from.x()] = 0;
        queue.add(from);
        while (!queue.isEmpty()) {
            Point cur = queue.poll();
            for (Point n : cur.neighbors4()) {
                if (grid.isWalkable(n) && dist[n.y()][n.x()] < 0) {
                    dist[n.y()][n.x()] = dist[cur.y()][cur.x()] + 1;
                    queue.add(n);
                }
            }
        }
        return dist;
    }

    public static boolean isReachable(Grid grid, Point from, Point to) {
        return grid.inBounds(to) && bfsDistances(grid, from)[to.y()][to.x()] >= 0;
    }

    /** Количество клеток, достижимых из {@code from} (включая саму клетку). */
    public static int countReachable(Grid grid, Point from) {
        int n = 0;
        for (int[] row : bfsDistances(grid, from)) {
            for (int d : row) {
                if (d >= 0) {
                    n++;
                }
            }
        }
        return n;
    }
}
