package com.heirs.core.dungeon;

import java.util.Arrays;

/** Прямоугольная сетка клеток. Изначально целиком состоит из стен. */
public final class Grid {

    private final int width;
    private final int height;
    private final Tile[] cells;

    public Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("grid size must be positive: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.cells = new Tile[width * height];
        Arrays.fill(cells, Tile.WALL);
    }

    public int width() {
        return width;
    }

    public int height() {
        return height;
    }

    public boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    public boolean inBounds(Point p) {
        return inBounds(p.x(), p.y());
    }

    public Tile get(int x, int y) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("(" + x + "," + y + ") outside " + width + "x" + height);
        }
        return cells[y * width + x];
    }

    public Tile get(Point p) {
        return get(p.x(), p.y());
    }

    public void set(int x, int y, Tile tile) {
        if (!inBounds(x, y)) {
            throw new IndexOutOfBoundsException("(" + x + "," + y + ") outside " + width + "x" + height);
        }
        cells[y * width + x] = tile;
    }

    public void set(Point p, Tile tile) {
        set(p.x(), p.y(), tile);
    }

    /** Проходима ли клетка. За пределами сетки — всегда false. */
    public boolean isWalkable(int x, int y) {
        return inBounds(x, y) && cells[y * width + x].walkable();
    }

    public boolean isWalkable(Point p) {
        return isWalkable(p.x(), p.y());
    }

    public int countWalkable() {
        int n = 0;
        for (Tile t : cells) {
            if (t.walkable()) {
                n++;
            }
        }
        return n;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Grid g && width == g.width && height == g.height
                && Arrays.equals(cells, g.cells);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * width + height) + Arrays.hashCode(cells);
    }
}
