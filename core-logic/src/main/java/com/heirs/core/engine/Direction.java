package com.heirs.core.engine;

import com.heirs.core.dungeon.Point;

/**
 * Четыре направления движения. Порядок объявления фиксирован (вверх, вправо, вниз, влево) и
 * совпадает с порядком соседей {@link Point#neighbors4()} — это важно для детерминизма ИИ.
 */
public enum Direction {
    NORTH(0, -1, "N"),
    EAST(1, 0, "E"),
    SOUTH(0, 1, "S"),
    WEST(-1, 0, "W");

    private final int dx;
    private final int dy;
    private final String code;

    Direction(int dx, int dy, String code) {
        this.dx = dx;
        this.dy = dy;
        this.code = code;
    }

    public int dx() {
        return dx;
    }

    public int dy() {
        return dy;
    }

    /** Короткий код для replay-файлов: N, E, S, W (ТЗ, раздел 7.4). */
    public String code() {
        return code;
    }

    /** Сдвигает точку на одну клетку в этом направлении. */
    public Point apply(Point from) {
        return from.plus(dx, dy);
    }

    /** Разбирает код направления без учёта регистра. */
    public static Direction fromCode(String code) {
        for (Direction direction : values()) {
            if (direction.code.equalsIgnoreCase(code)) {
                return direction;
            }
        }
        throw new IllegalArgumentException("unknown direction code: " + code);
    }
}
