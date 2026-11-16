package com.heirs.core.fov;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Поле зрения (FR-DNG-08): рекурсивный shadowcasting по 8 октантам. Стена видна, но
 * блокирует клетки за собой; за пределами радиуса клеток нет.
 */
public final class FieldOfView {

    private FieldOfView() {
    }

    /** Возвращает видимые клетки с учётом стен и круглого радиуса. */
    public static Set<Point> compute(Grid grid, Point origin, int radius) {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(origin, "origin");
        if (radius < 0) {
            throw new IllegalArgumentException("radius must be >= 0: " + radius);
        }
        Set<Point> visible = new HashSet<>();
        if (!grid.inBounds(origin)) {
            return Set.of();
        }
        visible.add(origin);
        if (radius == 0) {
            return Set.copyOf(visible);
        }
        int[][] octants = {
            {1, 0, 0, 1},
            {0, 1, 1, 0},
            {0, -1, 1, 0},
            {-1, 0, 0, 1},
            {-1, 0, 0, -1},
            {0, -1, -1, 0},
            {0, 1, -1, 0},
            {1, 0, 0, -1}
        };
        for (int[] octant : octants) {
            cast(grid, origin, radius, visible, 1, 1.0, 0.0,
                    octant[0], octant[1], octant[2], octant[3]);
        }
        return Set.copyOf(visible);
    }

    private static void cast(
            Grid grid,
            Point origin,
            int radius,
            Set<Point> visible,
            int row,
            double start,
            double end,
            int xx,
            int xy,
            int yx,
            int yy) {
        if (start < end) {
            return;
        }
        double newStart = 0.0;
        for (int distance = row; distance <= radius; distance++) {
            boolean blocked = false;
            for (int dx = -distance; dx <= 0; dx++) {
                int dy = -distance;
                int x = origin.x() + dx * xx + dy * xy;
                int y = origin.y() + dx * yx + dy * yy;
                double leftSlope = (dx - 0.5) / (dy + 0.5);
                double rightSlope = (dx + 0.5) / (dy - 0.5);
                if (start < rightSlope) {
                    continue;
                }
                if (end > leftSlope) {
                    break;
                }
                if (dx * dx + dy * dy <= radius * radius && grid.inBounds(x, y)) {
                    Point point = new Point(x, y);
                    visible.add(point);
                    boolean wall = !grid.isWalkable(point);
                    if (blocked) {
                        if (wall) {
                            newStart = rightSlope;
                            continue;
                        }
                        blocked = false;
                        start = newStart;
                    } else if (wall && distance < radius) {
                        blocked = true;
                        newStart = rightSlope;
                    }
                }
            }
            if (blocked) {
                break;
            }
        }
    }
}
