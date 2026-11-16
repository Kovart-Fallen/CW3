package com.heirs.core.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GridPathsTest {

    /** 5x3: коридор по верхнему ряду и «колодец» (изолированная клетка) справа внизу. */
    private static Grid sample() {
        Grid g = new Grid(5, 3);
        for (int x = 0; x < 5; x++) {
            g.set(x, 0, Tile.FLOOR);
        }
        g.set(0, 1, Tile.FLOOR);
        g.set(0, 2, Tile.FLOOR);
        g.set(4, 2, Tile.FLOOR);      // изолирована
        return g;
    }

    @Test
    void distances_followCorridor() {
        int[][] d = GridPaths.bfsDistances(sample(), new Point(0, 2));
        assertEquals(0, d[2][0]);
        assertEquals(1, d[1][0]);
        assertEquals(2, d[0][0]);
        assertEquals(6, d[0][4]);
    }

    @Test
    void isolatedTile_isUnreachable() {
        Grid g = sample();
        assertFalse(GridPaths.isReachable(g, new Point(0, 0), new Point(4, 2)));
        assertTrue(GridPaths.isReachable(g, new Point(0, 0), new Point(4, 0)));
    }

    @Test
    void startOnWall_reachesNothing() {
        assertEquals(0, GridPaths.countReachable(sample(), new Point(2, 2)));
    }

    @Test
    void gridAccess_outOfBounds() {
        Grid g = new Grid(2, 2);
        assertFalse(g.isWalkable(-1, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> g.get(2, 0));
        assertThrows(IndexOutOfBoundsException.class, () -> g.set(0, 2, Tile.FLOOR));
    }
}
