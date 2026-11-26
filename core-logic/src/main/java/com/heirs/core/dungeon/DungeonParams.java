package com.heirs.core.dungeon;

/** Параметры генерации этажа. */
public record DungeonParams(
        int width,
        int height,
        int maxRooms,
        int minRoomSize,
        int maxRoomSize,
        boolean bossRoom) {

    public DungeonParams {
        if (minRoomSize < 3) {
            throw new IllegalArgumentException("minRoomSize must be >= 3");
        }
        if (maxRoomSize < minRoomSize) {
            throw new IllegalArgumentException("maxRoomSize < minRoomSize");
        }
        if (maxRooms < 2) {
            throw new IllegalArgumentException("maxRooms must be >= 2");
        }
        // комната + рамка из стен по периметру карты
        if (width < maxRoomSize + 2 || height < maxRoomSize + 2) {
            throw new IllegalArgumentException("map is too small for the room size");
        }
    }

    /** Обычный этаж без босс-комнаты. */
    public DungeonParams(int width, int height, int maxRooms, int minRoomSize, int maxRoomSize) {
        this(width, height, maxRooms, minRoomSize, maxRoomSize, false);
    }

    /** Параметры по умолчанию для заданной глубины (ТЗ, FR-DNG-01, FR-DNG-05). */
    public static DungeonParams forDepth(int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1");
        }
        return new DungeonParams(64, 40, Math.min(8 + depth, 16), 4, 9, false);
    }

    /** Параметры босс-этажа: большая комната и лестница внутри неё. */
    public static DungeonParams bossFloorForDepth(int depth) {
        DungeonParams normal = forDepth(depth);
        return new DungeonParams(
                normal.width(), normal.height(), normal.maxRooms(),
                normal.minRoomSize(), normal.maxRoomSize(), true);
    }
}
