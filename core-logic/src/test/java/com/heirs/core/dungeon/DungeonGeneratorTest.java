package com.heirs.core.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * «Свойства» генератора проверяются прогоном по множеству seed (seed sweep).
 * На этапе 1 плана эти же свойства дублируются jqwik-тестами (@Property).
 */
class DungeonGeneratorTest {

    private final DungeonGenerator generator = new DungeonGenerator();

    static LongStream seeds() {
        return LongStream.range(0, 300);
    }

    static LongStream depths() {
        return LongStream.rangeClosed(1, 20);
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void roomsAreInsideBorderAndDoNotOverlap(long seed) {
        DungeonParams p = DungeonParams.forDepth(1);
        DungeonLevel level = generator.generate(seed, p);
        List<Room> rooms = level.rooms();
        assertTrue(rooms.size() >= 2, "need at least 2 rooms");
        assertTrue(rooms.size() <= p.maxRooms());
        for (int i = 0; i < rooms.size(); i++) {
            Room r = rooms.get(i);
            assertTrue(r.x() >= 1 && r.y() >= 1, "room touches the border");
            assertTrue(r.x() + r.w() <= p.width() - 1 && r.y() + r.h() <= p.height() - 1,
                    "room touches the border");
            for (int j = i + 1; j < rooms.size(); j++) {
                assertTrue(!r.intersects(rooms.get(j), 1), "rooms " + i + " and " + j + " overlap");
            }
        }
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void allWalkableTilesAreConnectedToStart(long seed) {
        DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(3));
        Grid g = level.grid();
        assertEquals(g.countWalkable(), GridPaths.countReachable(g, level.start()),
                "some walkable tiles are unreachable");
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void startAndStairsAreDistinctWalkableTiles_andStairsIsUnique(long seed) {
        DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(1));
        Grid g = level.grid();
        assertTrue(g.isWalkable(level.start()));
        assertTrue(g.isWalkable(level.stairs()));
        assertNotEquals(level.start(), level.stairs());
        assertEquals(Tile.STAIRS_DOWN, g.get(level.stairs()));
        int stairs = 0;
        for (int y = 0; y < g.height(); y++) {
            for (int x = 0; x < g.width(); x++) {
                if (g.get(x, y) == Tile.STAIRS_DOWN) {
                    stairs++;
                }
            }
        }
        assertEquals(1, stairs);
        assertTrue(GridPaths.isReachable(g, level.start(), level.stairs()));
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void outerBorderIsAlwaysWall(long seed) {
        Grid g = generator.generate(seed, DungeonParams.forDepth(5)).grid();
        for (int x = 0; x < g.width(); x++) {
            assertEquals(Tile.WALL, g.get(x, 0));
            assertEquals(Tile.WALL, g.get(x, g.height() - 1));
        }
        for (int y = 0; y < g.height(); y++) {
            assertEquals(Tile.WALL, g.get(0, y));
            assertEquals(Tile.WALL, g.get(g.width() - 1, y));
        }
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void sameSeed_givesIdenticalLevel(long seed) {
        DungeonParams p = DungeonParams.forDepth(2);
        DungeonLevel a = generator.generate(seed, p);
        DungeonLevel b = generator.generate(seed, p);
        assertEquals(a.grid(), b.grid());
        assertEquals(a.rooms(), b.rooms());
        assertEquals(a.start(), b.start());
        assertEquals(a.stairs(), b.stairs());
    }

    @ParameterizedTest
    @MethodSource("depths")
    void roomCountGrowsWithDepth_butIsCapped(long depth) {
        DungeonParams p = DungeonParams.forDepth((int) depth);
        assertEquals(Math.min(8 + depth, 16), p.maxRooms());
    }

    @Test
    void differentSeeds_giveDifferentLevels() {
        DungeonParams p = DungeonParams.forDepth(1);
        assertNotEquals(generator.generate(1, p).grid(), generator.generate(2, p).grid());
    }
}
