package com.heirs.core.dungeon;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.BossType;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Размещение врагов на этаже по бюджету угрозы (ТЗ, FR-DNG-06 и раздел 6.4).
 *
 * <p>Пока бюджет не исчерпан: выбирается случайный разрешённый по глубине тип со стоимостью
 * не больше остатка, затем случайная комната кроме стартовой, где врагов меньше трёх, и
 * свободная проходимая клетка. Если подходящего типа или комнаты нет, размещение
 * останавливается. Стартовая клетка, лестница и занятые клетки исключены.
 * На босс-этаже последняя комната — арена: обычные враги туда не ставятся,
 * а {@link #spawnBoss} добавляет одного босса.
 */
public final class EnemySpawner {

    /** Больше трёх врагов в одной комнате не появляется (ТЗ, 6.4). */
    public static final int MAX_ENEMIES_PER_ROOM = 3;

    private EnemySpawner() {
    }

    /**
     * Создаёт врагов этажа. Идентификаторы начинаются с 1 и идут по возрастанию порядка
     * размещения; характеристики масштабируются по глубине.
     */
    public static List<Enemy> spawn(DungeonLevel level, int depth, GameRandom random) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(random, "random");
        int budget = EnemyType.threatBudget(depth);
        List<Enemy> enemies = new ArrayList<>();
        Set<Point> occupied = new HashSet<>();
        occupied.add(level.start());
        occupied.add(level.stairs());
        int spent = 0;
        int nextId = 1;

        while (spent < budget) {
            int remaining = budget - spent;
            List<EnemyType> allowed = Arrays.stream(EnemyType.values())
                    .filter(type -> type.isAvailableAt(depth))
                    .filter(type -> type.threatCost() <= remaining)
                    .toList();
            if (allowed.isEmpty()) {
                break;
            }
            EnemyType type = random.pick(allowed);
            List<Room> rooms = new ArrayList<>();
            int lastRoom = isBossFloor(depth) ? level.rooms().size() - 1 : level.rooms().size();
            for (int i = 1; i < lastRoom; i++) {
                Room room = level.rooms().get(i);
                if (enemiesInRoom(enemies, room) < MAX_ENEMIES_PER_ROOM
                        && !freeCells(level, room, occupied).isEmpty()) {
                    rooms.add(room);
                }
            }
            if (rooms.isEmpty()) {
                break;
            }
            Room room = random.pick(rooms);
            Point cell = chooseCell(level, room, occupied, random);
            enemies.add(Enemy.atDepth(nextId++, type, cell, depth));
            occupied.add(cell);
            spent += type.threatCost();
        }
        return List.copyOf(enemies);
    }

    /** Босс-этаж: обычные враги не занимают арену. */
    public static boolean isBossFloor(int depth) {
        return depth > 0 && depth % BossType.FLOOR_INTERVAL == 0;
    }

    /**
     * Ставит босса в большую комнату. Предпочтительна верхняя часть арены, чтобы герой
     * входил снизу; при занятой клетке выбирается самая дальняя от лестницы.
     */
    public static Enemy spawnBoss(DungeonLevel level, int depth, int id) {
        Objects.requireNonNull(level, "level");
        if (!isBossFloor(depth)) {
            throw new IllegalArgumentException("boss spawn requires depth % 5 == 0: " + depth);
        }
        if (level.rooms().isEmpty()) {
            throw new IllegalArgumentException("level has no rooms for boss");
        }
        Room room = level.rooms().get(level.rooms().size() - 1);
        Point cell = bossCell(level, room);
        return Enemy.boss(id, BossType.forDepth(depth), cell, depth);
    }

    private static Point bossCell(DungeonLevel level, Room room) {
        Point stairs = level.stairs();
        Point preferred = new Point(room.center().x(), room.y() + 3);
        if (isFreeBossCell(level, preferred, stairs)) {
            return preferred;
        }
        Point best = null;
        int bestDistance = -1;
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                Point point = new Point(x, y);
                if (!isFreeBossCell(level, point, stairs)) {
                    continue;
                }
                int distance = point.manhattan(stairs);
                if (distance > bestDistance) {
                    bestDistance = distance;
                    best = point;
                }
            }
        }
        if (best == null) {
            throw new IllegalStateException("boss room has no free cell: " + room);
        }
        return best;
    }

    private static boolean isFreeBossCell(DungeonLevel level, Point cell, Point stairs) {
        return level.grid().isWalkable(cell)
                && !cell.equals(stairs)
                && !cell.equals(level.start());
    }

    private static int enemiesInRoom(List<Enemy> enemies, Room room) {        int count = 0;
        for (Enemy enemy : enemies) {
            if (room.contains(enemy.position())) {
                count++;
            }
        }
        return count;
    }

    private static Point chooseCell(
            DungeonLevel level, Room room, Set<Point> occupied, GameRandom random) {
        List<Point> slots = new ArrayList<>();
        level.templateFor(room).ifPresent(placement -> {
            for (Point slot : placement.enemySlotsWorld()) {
                if (level.grid().isWalkable(slot) && !occupied.contains(slot)) {
                    slots.add(slot);
                }
            }
        });
        if (!slots.isEmpty()) {
            return random.pick(slots);
        }
        return random.pick(freeCells(level, room, occupied));
    }

    private static List<Point> freeCells(DungeonLevel level, Room room, Set<Point> occupied) {
        List<Point> cells = new ArrayList<>();
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                Point point = new Point(x, y);
                if (level.grid().isWalkable(point) && !occupied.contains(point)) {
                    cells.add(point);
                }
            }
        }
        return cells;
    }
}
