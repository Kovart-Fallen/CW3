package com.heirs.core.dungeon;

/** Клетка сетки. Ось Y направлена вниз по индексам (0 — верхний ряд). */
public record Point(int x, int y) {

    public Point plus(int dx, int dy) {
        return new Point(x + dx, y + dy);
    }

    /** Четыре соседа (вверх, вправо, вниз, влево) — порядок фиксирован для детерминизма. */
    public Point[] neighbors4() {
        return new Point[] {
            new Point(x, y - 1), new Point(x + 1, y), new Point(x, y + 1), new Point(x - 1, y)
        };
    }

    public int manhattan(Point other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}
