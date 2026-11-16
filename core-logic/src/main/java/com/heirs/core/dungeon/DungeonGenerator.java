package com.heirs.core.dungeon;

import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.List;

/**
 * Генератор этажа: случайные непересекающиеся комнаты, соединённые Г-образными коридорами.
 *
 * <p>Гарантии (проверяются тестами): результат полностью определяется (seed, params); все комнаты
 * в границах карты и не пересекаются (зазор 1 клетка); все проходимые клетки связны; старт и
 * лестница — разные проходимые клетки; лестница ровно одна; внешняя рамка карты — стены.
 *
 * <p>Шаблоны комнат из Tiled в базовой версии НЕ используются (ТЗ, раздел 11).
 */
public final class DungeonGenerator {

    private static final int ROOM_MARGIN = 1;
    private static final int ATTEMPTS_PER_ROOM = 30;
    private static final int MAX_RESTARTS = 8;

    public DungeonLevel generate(long seed, DungeonParams params) {
        GameRandom rnd = new GameRandom(seed);
        for (int restart = 0; restart < MAX_RESTARTS; restart++) {
            DungeonLevel level = tryGenerate(seed, rnd, params);
            if (level != null) {
                return level;
            }
        }
        throw new IllegalStateException("could not place two rooms for seed " + seed + ", " + params);
    }

    private DungeonLevel tryGenerate(long seed, GameRandom rnd, DungeonParams p) {
        Grid grid = new Grid(p.width(), p.height());
        List<Room> rooms = new ArrayList<>();

        int attempts = p.maxRooms() * ATTEMPTS_PER_ROOM;
        for (int i = 0; i < attempts && rooms.size() < p.maxRooms(); i++) {
            int rw = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rh = rnd.nextInt(p.minRoomSize(), p.maxRoomSize());
            int rx = rnd.nextInt(1, p.width() - rw - 1);
            int ry = rnd.nextInt(1, p.height() - rh - 1);
            Room room = new Room(rx, ry, rw, rh);

            boolean overlaps = false;
            for (Room other : rooms) {
                if (room.intersects(other, ROOM_MARGIN)) {
                    overlaps = true;
                    break;
                }
            }
            if (overlaps) {
                continue;
            }

            carveRoom(grid, room);
            if (!rooms.isEmpty()) {
                carveCorridor(grid, rooms.get(rooms.size() - 1).center(), room.center(), rnd);
            }
            rooms.add(room);
        }

        if (rooms.size() < 2) {
            return null;
        }

        Point start = rooms.get(0).center();
        Point stairs = rooms.get(rooms.size() - 1).center();
        grid.set(stairs, Tile.STAIRS_DOWN);
        return new DungeonLevel(seed, grid, rooms, start, stairs);
    }

    private static void carveRoom(Grid grid, Room room) {
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
    }

    /** Г-образный коридор: порядок «горизонталь → вертикаль» или наоборот выбирается случайно. */
    private static void carveCorridor(Grid grid, Point from, Point to, GameRandom rnd) {
        if (rnd.nextBoolean()) {
            carveHorizontal(grid, from.x(), to.x(), from.y());
            carveVertical(grid, from.y(), to.y(), to.x());
        } else {
            carveVertical(grid, from.y(), to.y(), from.x());
            carveHorizontal(grid, from.x(), to.x(), to.y());
        }
    }

    private static void carveHorizontal(Grid grid, int x1, int x2, int y) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
            grid.set(x, y, Tile.FLOOR);
        }
    }

    private static void carveVertical(Grid grid, int y1, int y2, int x) {
        for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++) {
            grid.set(x, y, Tile.FLOOR);
        }
    }
}
