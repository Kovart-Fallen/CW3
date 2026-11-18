package com.heirs.core.dungeon;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Размещение шаблона Tiled на этаже: прямоугольник комнаты и использованный шаблон.
 * Локальные координаты шаблона переводятся в мировые прибавлением левого верхнего угла.
 */
public record RoomTemplatePlacement(Room room, RoomTemplate template) {

    public RoomTemplatePlacement {
        Objects.requireNonNull(room, "room");
        Objects.requireNonNull(template, "template");
        if (room.w() != template.width() || room.h() != template.height()) {
            throw new IllegalArgumentException("room size " + room.w() + "x" + room.h()
                    + " does not match template '" + template.name() + "' size "
                    + template.width() + "x" + template.height());
        }
    }

    /** Мировая клетка для локальной координаты шаблона. */
    public Point world(Point local) {
        Objects.requireNonNull(local, "local");
        return new Point(room.x() + local.x(), room.y() + local.y());
    }

    public List<Point> doorsWorld() {
        return world(template.doors());
    }

    public List<Point> enemySlotsWorld() {
        return world(template.enemySlots());
    }

    public List<Point> chestSlotsWorld() {
        return world(template.chestSlots());
    }

    private List<Point> world(List<Point> localPoints) {
        List<Point> result = new ArrayList<>(localPoints.size());
        for (Point point : localPoints) {
            result.add(world(point));
        }
        return List.copyOf(result);
    }
}
