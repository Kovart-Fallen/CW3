package com.heirs.core.fov;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FieldOfViewTest {

    private static Grid openGrid(int size) {
        Grid grid = new Grid(size, size);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
        return grid;
    }

    @Test
    void originIsAlwaysVisible_andRadiusIsRespected() {
        Grid grid = openGrid(20);
        Point origin = new Point(10, 10);

        Set<Point> visible = FieldOfView.compute(grid, origin, 4);

        assertThat(visible).contains(origin);
        assertThat(visible).contains(new Point(14, 10));
        assertThat(visible).doesNotContain(new Point(15, 10));
        assertThat(visible).allMatch(p -> p.manhattan(origin) <= 8);
    }

    @Test
    void wallIsVisible_butBlocksCellsBehindIt() {
        Grid grid = openGrid(20);
        grid.set(11, 10, Tile.WALL);
        grid.set(12, 10, Tile.WALL);

        Set<Point> visible = FieldOfView.compute(grid, new Point(10, 10), 8);

        assertThat(visible).contains(new Point(11, 10));
        assertThat(visible).doesNotContain(new Point(12, 10));
        assertThat(visible).doesNotContain(new Point(13, 10));
    }

    @Test
    void fovStateRemembersExploredCells() {
        Grid grid = openGrid(20);
        FovState state = new FovState();

        state.update(grid, new Point(2, 2), 2);
        Point old = new Point(3, 2);
        assertThat(state.isVisible(old)).isTrue();
        assertThat(state.isExplored(old)).isTrue();

        state.update(grid, new Point(10, 10), 2);

        assertThat(state.isVisible(old)).isFalse();
        assertThat(state.isExplored(old)).isTrue();
        assertThat(state.isExplored(new Point(10, 10))).isTrue();
    }

    @Test
    void fovStateReset_forgetsPreviousFloor() {
        FovState state = new FovState();
        state.update(openGrid(10), new Point(2, 2), 2);

        state.reset();

        assertThat(state.visible()).isEmpty();
        assertThat(state.explored()).isEmpty();
    }

    @Test
    void radiusZero_containsOnlyOrigin() {
        Grid grid = openGrid(5);

        assertThat(FieldOfView.compute(grid, new Point(2, 2), 0))
                .containsExactly(new Point(2, 2));
    }

    @Test
    void invalidArguments_areRejected() {
        Grid grid = openGrid(5);

        assertThatThrownBy(() -> FieldOfView.compute(grid, new Point(2, 2), -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FieldOfView.compute(null, new Point(2, 2), 1))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> FieldOfView.compute(grid, null, 1))
                .isInstanceOf(NullPointerException.class);
        assertThat(FieldOfView.compute(grid, new Point(-1, 0), 1)).isEmpty();
    }
}
