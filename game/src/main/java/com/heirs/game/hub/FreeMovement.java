package com.heirs.game.hub;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Свободное перемещение героя по хабу в непрерывных координатах (в клетках).
 * Тело героя — квадрат с радиусом {@link #RADIUS}; стены и NPC блокируют движение,
 * а при движении по диагонали вдоль препятствия применяется скольжение по оси.
 */
public final class FreeMovement {

    public static final float RADIUS = 0.30f;
    private static final float MAX_STEP = 0.20f;

    private final MapData map;
    private final Set<Point> blocked;
    private float x;
    private float y;

    public FreeMovement(MapData map, Set<Point> blocked, Point startCell) {
        this.map = Objects.requireNonNull(map, "map");
        this.blocked = new HashSet<>(Objects.requireNonNull(blocked, "blocked"));
        Objects.requireNonNull(startCell, "startCell");
        this.x = startCell.x() + 0.5f;
        this.y = startCell.y() + 0.5f;
        if (!canOccupy(x, y)) {
            throw new IllegalArgumentException("start cell is blocked: " + startCell);
        }
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public Point cell() {
        return new Point((int) Math.floor(x), (int) Math.floor(y));
    }

    /** Сдвигает героя на {@code distance} в направлении (dx, dy); диагональ нормализуется. */
    public void move(float dx, float dy, float distance) {
        if (distance <= 0f || (dx == 0f && dy == 0f)) {
            return;
        }
        double length = Math.hypot(dx, dy);
        float stepX = (float) (dx / length * distance);
        float stepY = (float) (dy / length * distance);
        int steps = Math.max(1, (int) Math.ceil(distance / MAX_STEP));
        float partX = stepX / steps;
        float partY = stepY / steps;
        for (int i = 0; i < steps; i++) {
            if (canOccupy(x + partX, y + partY)) {
                x += partX;
                y += partY;
            } else if (canOccupy(x + partX, y)) {
                x += partX;
            } else if (canOccupy(x, y + partY)) {
                y += partY;
            } else {
                break;
            }
        }
    }

    /** Можно ли разместить центр героя в точке (x, y), не задев стену или NPC. */
    public boolean canOccupy(float x, float y) {
        float left = x - RADIUS;
        float right = x + RADIUS;
        float top = y - RADIUS;
        float bottom = y + RADIUS;
        for (float px : new float[] {left, right}) {
            for (float py : new float[] {top, bottom}) {
                int tx = (int) Math.floor(px);
                int ty = (int) Math.floor(py);
                if (map.isSolid(tx, ty) || blocked.contains(new Point(tx, ty))) {
                    return false;
                }
            }
        }
        return true;
    }
}
