package com.heirs.core.dungeon;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Размещение золота на этаже (ТЗ, FR-DNG-07): 2–4 кучки по {@code 5 × глубина} золота
 * в комнатах. Кучки не появляются на стартовой клетке, лестнице, клетках врагов и друг
 * на друге; клетка обязана быть проходимой.
 */
public final class GoldPlacer {

    private GoldPlacer() {
    }

    public static List<GoldPile> place(
            DungeonLevel level, int depth, GameRandom random, List<Enemy> enemies) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(enemies, "enemies");
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
        int count = 2 + random.nextInt(3);
        int amount = 5 * depth;
        Set<Point> occupied = new HashSet<>();
        occupied.add(level.start());
        occupied.add(level.stairs());
        for (Enemy enemy : enemies) {
            occupied.add(enemy.position());
        }

        List<GoldPile> piles = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            List<Room> rooms = new ArrayList<>();
            for (Room room : level.rooms()) {
                if (!freeCells(level, room, occupied).isEmpty()) {
                    rooms.add(room);
                }
            }
            if (rooms.isEmpty()) {
                break;
            }
            Room room = random.pick(rooms);
            Point cell = random.pick(freeCells(level, room, occupied));
            piles.add(new GoldPile(cell, amount));
            occupied.add(cell);
        }
        return List.copyOf(piles);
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
