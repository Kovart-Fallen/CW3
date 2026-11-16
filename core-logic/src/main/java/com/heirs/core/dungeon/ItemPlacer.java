package com.heirs.core.dungeon;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Размещение предметов на этаже (FR-DNG-09): 0–2 зелья лечения в комнатах, не на старте,
 * лестнице, врагах, золоте или другом предмете.
 */
public final class ItemPlacer {

    private ItemPlacer() {
    }

    public static List<FloorItem> place(
            DungeonLevel level,
            int depth,
            GameRandom random,
            List<Enemy> enemies,
            List<GoldPile> gold) {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(enemies, "enemies");
        Objects.requireNonNull(gold, "gold");
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
        int count = random.nextInt(3);
        Set<Point> occupied = new HashSet<>();
        occupied.add(level.start());
        occupied.add(level.stairs());
        for (Enemy enemy : enemies) {
            occupied.add(enemy.position());
        }
        for (GoldPile pile : gold) {
            occupied.add(pile.position());
        }

        List<FloorItem> items = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            List<Room> rooms = new ArrayList<>();
            for (int r = 1; r < level.rooms().size(); r++) {
                Room room = level.rooms().get(r);
                if (!freeCells(level, room, occupied).isEmpty()) {
                    rooms.add(room);
                }
            }
            if (rooms.isEmpty()) {
                break;
            }
            Room room = random.pick(rooms);
            Point cell = random.pick(freeCells(level, room, occupied));
            items.add(new FloorItem(cell, ItemType.HEALING_POTION));
            occupied.add(cell);
        }
        return List.copyOf(items);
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
