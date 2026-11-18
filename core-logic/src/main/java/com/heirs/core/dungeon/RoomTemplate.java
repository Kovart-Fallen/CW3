package com.heirs.core.dungeon;

import java.util.List;
import java.util.Objects;

/**
 * Комната, нарисованная в Tiled и используемая генератором как шаблон (этап 13, FR-DNG-13).
 *
 * <p>Координаты дверей, слотов врагов и сундуков заданы в клетках шаблона: {@code (0, 0)} —
 * левый верхний угол. Слой {@code floor} отмечает проходимые клетки, слой {@code collision} —
 * стены. Шаблон обязан иметь хотя бы одну дверь на границе; остальные требования проверяет
 * {@link RoomTemplateValidator}.
 */
public final class RoomTemplate {

    private final String name;
    private final int width;
    private final int height;
    private final boolean[][] walkable;
    private final List<Point> doors;
    private final List<Point> enemySlots;
    private final List<Point> chestSlots;

    public RoomTemplate(
            String name,
            int width,
            int height,
            boolean[][] walkable,
            List<Point> doors,
            List<Point> enemySlots,
            List<Point> chestSlots) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("template name must not be blank");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("template size must be positive: " + width + "x" + height);
        }
        if (walkable.length != height) {
            throw new IllegalArgumentException(
                    "walkable must have " + height + " rows, found " + walkable.length);
        }
        this.name = name;
        this.width = width;
        this.height = height;
        this.walkable = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            if (walkable[y] == null || walkable[y].length != width) {
                throw new IllegalArgumentException(
                        "walkable row " + y + " must have " + width + " columns");
            }
            System.arraycopy(walkable[y], 0, this.walkable[y], 0, width);
        }
        this.doors = copyPoints(doors, "doors");
        this.enemySlots = copyPoints(enemySlots, "enemySlots");
        this.chestSlots = copyPoints(chestSlots, "chestSlots");
    }

    public String name() {
        return name;
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public List<Point> doors() {
        return doors;
    }

    public List<Point> enemySlots() {
        return enemySlots;
    }

    public List<Point> chestSlots() {
        return chestSlots;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public boolean isWalkable(int x, int y) {
        return inBounds(x, y) && walkable[y][x];
    }

    public boolean isWalkable(Point point) {
        Objects.requireNonNull(point, "point");
        return isWalkable(point.x(), point.y());
    }

    /** Клетка лежит на внешней границе прямоугольника шаблона. */
    public boolean isBoundary(Point point) {
        Objects.requireNonNull(point, "point");
        if (!inBounds(point.x(), point.y())) {
            return false;
        }
        return point.x() == 0 || point.y() == 0
                || point.x() == width - 1 || point.y() == height - 1;
    }

    /** Копия матрицы проходимости; строки соответствуют координате Y (сверху вниз). */
    public boolean[][] walkableCopy() {
        boolean[][] copy = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            System.arraycopy(walkable[y], 0, copy[y], 0, width);
        }
        return copy;
    }

    private static List<Point> copyPoints(List<Point> points, String field) {
        Objects.requireNonNull(points, field);
        for (Point point : points) {
            Objects.requireNonNull(point, field + " contains null");
        }
        return List.copyOf(points);
    }
}
