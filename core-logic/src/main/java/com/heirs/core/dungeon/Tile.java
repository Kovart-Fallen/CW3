package com.heirs.core.dungeon;

/** Тип клетки подземелья. */
public enum Tile {
    WALL(false),
    FLOOR(true),
    STAIRS_DOWN(true);

    private final boolean walkable;

    Tile(boolean walkable) {
        this.walkable = walkable;
    }

    public boolean walkable() {
        return walkable;
    }
}
