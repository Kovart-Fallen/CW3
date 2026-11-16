package com.heirs.core.pathfinding;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.DungeonGenerator;
import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.DungeonParams;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.GridPaths;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class PathfinderTest {

    private static Grid openGrid(int width, int height) {
        Grid grid = new Grid(width, height);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
        return grid;
    }

    @Test
    void findsShortestPath_andReturnsStepsWithoutStart() {
        Grid grid = openGrid(5, 5);

        Optional<List<Point>> path = Pathfinder.findPath(grid, new Point(0, 0), new Point(4, 4));

        assertThat(path).isPresent();
        assertThat(path.get()).hasSize(8);
        assertThat(path.get()).doesNotContain(new Point(0, 0));
        assertThat(path.get().get(path.get().size() - 1)).isEqualTo(new Point(4, 4));
        for (int i = 0; i < path.get().size(); i++) {
            Point previous = i == 0 ? new Point(0, 0) : path.get().get(i - 1);
            assertThat(previous.manhattan(path.get().get(i))).isEqualTo(1);
            assertThat(grid.isWalkable(path.get().get(i))).isTrue();
        }
    }

    @Test
    void samePoint_givesEmptyPath() {
        Grid grid = openGrid(3, 3);

        assertThat(Pathfinder.findPath(grid, new Point(1, 1), new Point(1, 1)))
                .contains(List.of());
    }

    @Test
    void unreachablePoint_givesEmptyOptional() {
        Grid grid = openGrid(5, 5);
        for (int y = 0; y < 5; y++) {
            grid.set(2, y, Tile.WALL);
        }

        assertThat(Pathfinder.findPath(grid, new Point(1, 1), new Point(3, 1))).isEmpty();
    }

    @Test
    void wallOrOutOfBoundsStartOrGoal_givesEmptyOptional() {
        Grid grid = openGrid(3, 3);
        grid.set(1, 1, Tile.WALL);

        assertThat(Pathfinder.findPath(grid, new Point(0, 0), new Point(1, 1))).isEmpty();
        assertThat(Pathfinder.findPath(grid, new Point(1, 1), new Point(0, 0))).isEmpty();
        assertThat(Pathfinder.findPath(grid, new Point(-1, 0), new Point(0, 0))).isEmpty();
        assertThat(Pathfinder.findPath(grid, new Point(0, 0), new Point(3, 0))).isEmpty();
    }

    @Test
    void pathIsDeterministic() {
        Grid grid = openGrid(7, 6);
        grid.set(3, 1, Tile.WALL);
        grid.set(3, 2, Tile.WALL);
        grid.set(1, 4, Tile.WALL);

        List<Point> first = Pathfinder.findPath(grid, new Point(0, 0), new Point(6, 5)).orElseThrow();
        List<Point> second = Pathfinder.findPath(grid, new Point(0, 0), new Point(6, 5)).orElseThrow();

        assertThat(first).isEqualTo(second);
    }

    static LongStream seeds() {
        return LongStream.range(0, 1000);
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void pathLengthEqualsBfsDistance_onGeneratedFloors(long seed) {
        int depth = 1 + (int) (seed % 20);
        DungeonLevel level = new DungeonGenerator()
                .generate(seed * 31 + depth, DungeonParams.forDepth(depth));
        Grid grid = level.grid();
        int bfs = GridPaths.bfsDistances(grid, level.start())[level.stairs().y()][level.stairs().x()];

        Optional<List<Point>> path = Pathfinder.findPath(grid, level.start(), level.stairs());

        assertThat(path).isPresent();
        assertThat(path.get()).hasSize(bfs);
        assertThat(path.get()).last().isEqualTo(level.stairs());
        Point previous = level.start();
        for (Point step : path.get()) {
            assertThat(previous.manhattan(step)).isEqualTo(1);
            assertThat(grid.isWalkable(step)).isTrue();
            previous = step;
        }
    }

    @Test
    void nullArguments_areRejected() {
        Grid grid = openGrid(3, 3);

        assertThatThrownBy(() -> Pathfinder.findPath(null, new Point(0, 0), new Point(1, 1)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Pathfinder.findPath(grid, null, new Point(1, 1)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Pathfinder.findPath(grid, new Point(0, 0), null))
                .isInstanceOf(NullPointerException.class);
    }
}
