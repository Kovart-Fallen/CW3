package com.heirs.core.dungeon;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Проверяет шаблон комнаты перед использованием генератором (этап 13).
 *
 * <p>Правила: размер не больше {@code maxRoomSize}, есть хотя бы одна дверь, каждая дверь
 * стоит на границе и на проходимой клетке, все проходимые клетки связаны с дверью, а слоты
 * врагов и сундуков находятся на проходимых клетках. Нарушение — {@link IllegalArgumentException}
 * с понятным сообщением.
 */
public final class RoomTemplateValidator {

    private RoomTemplateValidator() {
    }

    public static void validate(RoomTemplate template, int maxRoomSize) {
        if (template == null) {
            throw new IllegalArgumentException("template must not be null");
        }
        if (maxRoomSize <= 0) {
            throw new IllegalArgumentException("maxRoomSize must be positive: " + maxRoomSize);
        }
        if (template.width() > maxRoomSize || template.height() > maxRoomSize) {
            throw new IllegalArgumentException("template '" + template.name() + "' size "
                    + template.width() + "x" + template.height()
                    + " exceeds maxRoomSize " + maxRoomSize);
        }
        if (template.doors().isEmpty()) {
            throw new IllegalArgumentException("template '" + template.name()
                    + "' must have at least one door");
        }
        checkDoors(template);
        checkSlots(template, template.enemySlots(), "enemy_slot");
        checkSlots(template, template.chestSlots(), "chest");
        checkConnectivity(template);
    }

    private static void checkDoors(RoomTemplate template) {
        Set<Point> unique = new HashSet<>();
        for (Point door : template.doors()) {
            if (!unique.add(door)) {
                throw new IllegalArgumentException("template '" + template.name()
                        + "' has duplicate door " + door);
            }
            if (!template.inBounds(door.x(), door.y())) {
                throw new IllegalArgumentException("door " + door + " is outside the template");
            }
            if (!template.isBoundary(door)) {
                throw new IllegalArgumentException("door " + door
                        + " must be on the boundary of template '" + template.name() + "'");
            }
            if (!template.isWalkable(door)) {
                throw new IllegalArgumentException("door " + door
                        + " must be walkable in template '" + template.name() + "'");
            }
        }
    }

    private static void checkSlots(RoomTemplate template, List<Point> slots, String label) {
        Set<Point> unique = new HashSet<>();
        for (Point slot : slots) {
            if (!unique.add(slot)) {
                throw new IllegalArgumentException("template '" + template.name()
                        + "' has duplicate " + label + " " + slot);
            }
            if (!template.inBounds(slot.x(), slot.y())) {
                throw new IllegalArgumentException(label + " " + slot + " is outside the template");
            }
            if (!template.isWalkable(slot)) {
                throw new IllegalArgumentException(label + " " + slot
                        + " must be walkable in template '" + template.name() + "'");
            }
        }
    }

    private static void checkConnectivity(RoomTemplate template) {
        Point start = template.doors().get(0);
        Set<Point> visited = new HashSet<>();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : current.neighbors4()) {
                if (template.isWalkable(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        int walkable = 0;
        for (int y = 0; y < template.height(); y++) {
            for (int x = 0; x < template.width(); x++) {
                if (template.isWalkable(x, y)) {
                    walkable++;
                }
            }
        }
        if (visited.size() != walkable) {
            throw new IllegalArgumentException("not all walkable cells of template '"
                    + template.name() + "' are connected to a door");
        }
    }
}
