package com.heirs.core.dungeon;

/** Прямоугольная комната: левый верхний угол (x, y), размер w×h клеток. */
public record Room(int x, int y, int w, int h) {

    public Room {
        if (w <= 0 || h <= 0) {
            throw new IllegalArgumentException("room size must be positive");
        }
    }

    public Point center() {
        return new Point(x + w / 2, y + h / 2);
    }

    public boolean contains(Point p) {
        return p.x() >= x && p.x() < x + w && p.y() >= y && p.y() < y + h;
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
