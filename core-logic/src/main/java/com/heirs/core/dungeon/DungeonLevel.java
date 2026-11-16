package com.heirs.core.dungeon;

import java.util.List;

/** Результат генерации этажа. Комната с индексом 0 — стартовая, последняя — с лестницей. */
public record DungeonLevel(long seed, Grid grid, List<Room> rooms, Point start, Point stairs) {

    public DungeonLevel {
        rooms = List.copyOf(rooms);
    }
}
