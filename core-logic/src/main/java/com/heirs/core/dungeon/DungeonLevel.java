package com.heirs.core.dungeon;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Результат генерации этажа. Комната с индексом 0 — стартовая, последняя — с лестницей.
 * {@code templateRooms} содержит размещённые шаблоны Tiled (этап 13); для базовой генерации
 * список пуст.
 */
public record DungeonLevel(
        long seed,
        Grid grid,
        List<Room> rooms,
        Point start,
        Point stairs,
        List<RoomTemplatePlacement> templateRooms) {

    public DungeonLevel {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(rooms, "rooms");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(stairs, "stairs");
        Objects.requireNonNull(templateRooms, "templateRooms");
        rooms = List.copyOf(rooms);
        templateRooms = List.copyOf(templateRooms);
    }

    /** Совместимый конструктор для базовой генерации без шаблонов. */
    public DungeonLevel(
            long seed, Grid grid, List<Room> rooms, Point start, Point stairs) {
        this(seed, grid, rooms, start, stairs, List.of());
    }

    /** Размещение шаблона для указанной комнаты, если комната создана из шаблона. */
    public Optional<RoomTemplatePlacement> templateFor(Room room) {
        for (RoomTemplatePlacement placement : templateRooms) {
            if (placement.room().equals(room)) {
                return Optional.of(placement);
            }
        }
        return Optional.empty();
    }
}
