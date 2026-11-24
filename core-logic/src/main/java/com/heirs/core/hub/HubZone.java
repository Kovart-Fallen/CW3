package com.heirs.core.hub;

import com.heirs.core.dungeon.Point;
import java.util.Objects;

/**
 * Именованная прямоугольная зона хаба: кузница, алхимическая лаборатория, зал наследников,
 * главный зал или портал. Координаты — в клетках карты, ось Y направлена вниз.
 */
public record HubZone(String name, int x, int y, int width, int height) {

    public HubZone {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("zone name is blank");
        }
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("zone must have positive size: " + width + "x" + height);
        }
    }

    /** Попадает ли клетка в зону; правая и нижняя границы не включаются. */
    public boolean contains(Point cell) {
        Objects.requireNonNull(cell, "cell");
        return cell.x() >= x && cell.x() < x + width
                && cell.y() >= y && cell.y() < y + height;
    }

    public int area() {
        return width * height;
    }
}
