package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

/**
 * Property-тесты инвариантов генератора этажа (этап 1 плана, FR-DNG-01..05).
 *
 * <p>Каждое свойство выполняется не менее 1000 раз на разных seed и глубинах. В отличие от
 * seed sweep в {@link DungeonGeneratorTest}, здесь входные данные генерирует jqwik, включая
 * отрицательные seed и весь диапазон {@code long}. Существующие seed sweep-тесты не заменяются.
 */
class DungeonGeneratorPropertyTest {

    private static final int MIN_ROOM_SIZE = 4;
    private static final int MAX_ROOM_SIZE = 9;

    private final DungeonGenerator generator = new DungeonGenerator();

    @Property(tries = 1000)
    void sameSeedAndParams_giveIdenticalLevel(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 100) int depth) {
        DungeonParams params = DungeonParams.forDepth(depth);

        DungeonLevel first = generator.generate(seed, params);
        DungeonLevel second = generator.generate(seed, params);

        assertThat(second.seed()).isEqualTo(first.seed());
        assertThat(second.grid()).isEqualTo(first.grid());
        assertThat(second.rooms()).isEqualTo(first.rooms());
        assertThat(second.start()).isEqualTo(first.start());
        assertThat(second.stairs()).isEqualTo(first.stairs());
    }

    @Property(tries = 1000)
    void roomCount_isMinOfEightPlusDepthAndSixteen(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 100) int depth) {
        DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(depth));

        assertThat(level.rooms())
                .as("seed=%s, depth=%s", seed, depth)
                .hasSize(Math.min(8 + depth, 16));
    }

    @Property(tries = 1000)
    void rooms_areSizedWithinLimitsAndStayInsideBorderWithoutOverlap(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 100) int depth) {
        DungeonParams params = DungeonParams.forDepth(depth);
        DungeonLevel level = generator.generate(seed, params);
        List<Room> rooms = level.rooms();

        assertThat(level.grid().width()).isEqualTo(64);
        assertThat(level.grid().height()).isEqualTo(40);

        for (int i = 0; i < rooms.size(); i++) {
            Room room = rooms.get(i);
            assertThat(room.w())
                    .as("seed=%s, depth=%s, room=%s: ширина", seed, depth, i)
                    .isBetween(MIN_ROOM_SIZE, MAX_ROOM_SIZE);
            assertThat(room.h())
                    .as("seed=%s, depth=%s, room=%s: высота", seed, depth, i)
                    .isBetween(MIN_ROOM_SIZE, MAX_ROOM_SIZE);
            assertThat(room.x())
                    .as("seed=%s, depth=%s, room=%s: левая граница", seed, depth, i)
                    .isGreaterThanOrEqualTo(1);
            assertThat(room.y())
                    .as("seed=%s, depth=%s, room=%s: верхняя граница", seed, depth, i)
                    .isGreaterThanOrEqualTo(1);
            assertThat(room.x() + room.w())
                    .as("seed=%s, depth=%s, room=%s: правая граница", seed, depth, i)
                    .isLessThanOrEqualTo(params.width() - 1);
            assertThat(room.y() + room.h())
                    .as("seed=%s, depth=%s, room=%s: нижняя граница", seed, depth, i)
                    .isLessThanOrEqualTo(params.height() - 1);

            for (int j = i + 1; j < rooms.size(); j++) {
                assertThat(room.intersects(rooms.get(j), 1))
                        .as("seed=%s, depth=%s: комнаты %s и %s пересекаются или ближе 1 клетки",
                                seed, depth, i, j)
                        .isFalse();
            }
        }
    }

    @Property(tries = 1000)
    void everyWalkableTileIsReachable_andStairsIsSingleAndDistinctFromStart(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 100) int depth) {
        DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(depth));
        Grid grid = level.grid();

        assertThat(grid.isWalkable(level.start()))
                .as("seed=%s, depth=%s: старт проходим", seed, depth)
                .isTrue();
        assertThat(grid.isWalkable(level.stairs()))
                .as("seed=%s, depth=%s: лестница проходима", seed, depth)
                .isTrue();
        assertThat(level.start())
                .as("seed=%s, depth=%s: старт и лестница различны", seed, depth)
                .isNotEqualTo(level.stairs());
        assertThat(grid.get(level.stairs()))
                .as("seed=%s, depth=%s: клетка лестницы", seed, depth)
                .isEqualTo(Tile.STAIRS_DOWN);
        assertThat(countTiles(grid, Tile.STAIRS_DOWN))
                .as("seed=%s, depth=%s: лестница должна быть ровно одна", seed, depth)
                .isEqualTo(1);

        assertThat(GridPaths.countReachable(grid, level.start()))
                .as("seed=%s, depth=%s: не все проходимые клетки связаны со стартом", seed, depth)
                .isEqualTo(grid.countWalkable());
        assertThat(GridPaths.isReachable(grid, level.start(), level.stairs()))
                .as("seed=%s, depth=%s: лестница недостижима со старта", seed, depth)
                .isTrue();
    }

    @Property(tries = 1000)
    void outerBorder_isAlwaysWall(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 100) int depth) {
        Grid grid = generator.generate(seed, DungeonParams.forDepth(depth)).grid();

        for (int x = 0; x < grid.width(); x++) {
            assertThat(grid.get(x, 0))
                    .as("seed=%s, depth=%s: верхняя рамка, x=%s", seed, depth, x)
                    .isEqualTo(Tile.WALL);
            assertThat(grid.get(x, grid.height() - 1))
                    .as("seed=%s, depth=%s: нижняя рамка, x=%s", seed, depth, x)
                    .isEqualTo(Tile.WALL);
        }
        for (int y = 0; y < grid.height(); y++) {
            assertThat(grid.get(0, y))
                    .as("seed=%s, depth=%s: левая рамка, y=%s", seed, depth, y)
                    .isEqualTo(Tile.WALL);
            assertThat(grid.get(grid.width() - 1, y))
                    .as("seed=%s, depth=%s: правая рамка, y=%s", seed, depth, y)
                    .isEqualTo(Tile.WALL);
        }
    }

    @Test
    void depthBelowOne_isRejected() {
        assertThatThrownBy(() -> DungeonParams.forDepth(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("depth");
        assertThatThrownBy(() -> DungeonParams.forDepth(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("depth");
    }

    private static int countTiles(Grid grid, Tile tile) {
        int count = 0;
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                if (grid.get(x, y) == tile) {
                    count++;
                }
            }
        }
        return count;
    }
}
