package com.heirs.core.dungeon;

import java.util.Objects;

/** Прямоугольная комната: левый верхний угол (x, y), размер w×h клеток и форма внутри bbox. */
public record Room(int x, int y, int w, int h, RoomShape shape) {

    public Room {
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException("room size must be positive");
        }
        Objects.requireNonNull(shape, "shape");
    }

    /** Базовая прямоугольная комната. */
    public Room(int x, int y, int w, int h) {
        this(x, y, w, h, RoomShape.RECTANGLE);
    }

    public Point center() {
        return new Point(x + w / 2, y + h / 2);
    }

    /** Принадлежность клетки bbox (для размещения сущностей и проверки пересечений). */
    public boolean contains(Point p) {
        return p.x() >= x && p.x() < x + w && p.y() >= y && p.y() < y + h;
    }

    /** Проходима ли клетка по форме комнаты; вне bbox — false. */
    public boolean containsShapeCell(int worldX, int worldY) {
        if (worldX < x || worldY < y || worldX >= x + w || worldY >= y + h) {
            return false;
        }
        return shape.contains(worldX - x, worldY - y, w, h);
    }

    /** Пересекаются ли комнаты с учётом обязательного зазора {@code margin} клеток между ними. */
    public boolean intersects(Room o, int margin) {
        boolean separated = x + w + margin <= o.x
                || o.x + o.w + margin <= x
                || y + h + margin <= o.y
                || o.y + o.h + margin <= y;
        return !separated;
    }
}
