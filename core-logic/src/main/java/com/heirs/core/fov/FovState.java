package com.heirs.core.fov;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Видимость и туман войны (FR-DNG-08): хранит клетки, которые герой уже видел.
 * Новый этаж создаёт новый объект; исследованные клетки накапливаются.
 */
public final class FovState {

    private final Set<Point> explored = new HashSet<>();
    private Set<Point> visible = Set.of();

    public void update(Grid grid, Point origin, int radius) {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(origin, "origin");
        visible = FieldOfView.compute(grid, origin, radius);
        explored.addAll(visible);
    }

    /** Забыть карту при переходе на новый этаж. */
    public void reset() {
        explored.clear();
        visible = Set.of();
    }

    public Set<Point> visible() {
        return Collections.unmodifiableSet(visible);
    }

    public Set<Point> explored() {
        return Collections.unmodifiableSet(explored);
    }

    public boolean isExplored(Point point) {
        return explored.contains(point);
    }

    public boolean isVisible(Point point) {
        return visible.contains(point);
    }
}
