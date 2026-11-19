package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class RoomShapeTest {

    private static final int SIZE = 9;

    @Test
    void everyShapeContainsCenter() {
        for (RoomShape shape : RoomShape.values()) {
            Room room = new Room(0, 0, SIZE, SIZE, shape);
            assertThat(shape.contains(4, 4, SIZE, SIZE))
                    .as(shape.name())
                    .isTrue();
            assertThat(room.containsShapeCell(4, 4)).as(shape.name()).isTrue();
        }
    }

    @Test
    void nonRectangularShapesRemoveCellsButStayConnected() {
        for (RoomShape shape : RoomShape.values()) {
            Set<Point> cells = cellsOf(shape);
            if (shape == RoomShape.RECTANGLE) {
                assertThat(cells).hasSize(SIZE * SIZE);
            } else {
                assertThat(cells.size()).as(shape.name()).isLessThan(SIZE * SIZE);
            }
            assertThat(reachableFromCenter(cells)).as(shape.name()).isEqualTo(cells.size());
        }
    }

    @Test
    void roundShapeRemovesCorners() {
        Room room = new Room(0, 0, SIZE, SIZE, RoomShape.ROUND);

        assertThat(room.containsShapeCell(0, 0)).isFalse();
        assertThat(room.containsShapeCell(8, 8)).isFalse();
        assertThat(room.containsShapeCell(4, 4)).isTrue();
    }

    @Test
    void lShapeRemovesTopRightQuadrant() {
        Room room = new Room(0, 0, SIZE, SIZE, RoomShape.L_SHAPE);

        assertThat(room.containsShapeCell(8, 0)).isFalse();
        assertThat(room.containsShapeCell(0, 0)).isTrue();
        assertThat(room.containsShapeCell(8, 8)).isTrue();
        assertThat(room.containsShapeCell(4, 4)).isTrue();
    }

    @Test
    void pillaredShapeKeepsPillarsOnlyForLargeRooms() {
        Room large = new Room(0, 0, SIZE, SIZE, RoomShape.PILLARED);
        Room small = new Room(0, 0, 5, 5, RoomShape.PILLARED);

        assertThat(large.containsShapeCell(2, 2)).isFalse();
        assertThat(large.containsShapeCell(4, 4)).isTrue();
        assertThat(small.containsShapeCell(2, 2)).isTrue();
    }

    @Test
    void nullShapeIsRejected() {
        assertThatThrownBy(() -> new Room(0, 0, 5, 5, null))
                .isInstanceOf(NullPointerException.class);
    }

    private static Set<Point> cellsOf(RoomShape shape) {
        Set<Point> cells = new HashSet<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (shape.contains(x, y, SIZE, SIZE)) {
                    cells.add(new Point(x, y));
                }
            }
        }
        return cells;
    }

    private static int reachableFromCenter(Set<Point> cells) {
        Point center = new Point(SIZE / 2, SIZE / 2);
        Set<Point> visited = new HashSet<>();
        ArrayDeque<Point> queue = new ArrayDeque<>();
        visited.add(center);
        queue.add(center);
        while (!queue.isEmpty()) {
            Point current = queue.poll();
            for (Point next : current.neighbors4()) {
                if (cells.contains(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited.size();
    }
}
