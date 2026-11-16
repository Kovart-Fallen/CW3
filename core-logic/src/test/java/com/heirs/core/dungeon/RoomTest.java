package com.heirs.core.dungeon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Граничные значения для проверки пересечения комнат (зазор margin). */
class RoomTest {

    private final Room a = new Room(2, 2, 4, 4);          // занимает x:2..5, y:2..5

    @Test
    void touchingRooms_intersectWhenMarginIsOne() {
        Room touching = new Room(6, 2, 4, 4);            // сразу справа, зазор 0
        assertTrue(a.intersects(touching, 1));
    }

    @Test
    void roomsWithExactMargin_doNotIntersect() {
        Room gap1 = new Room(7, 2, 4, 4);                // зазор ровно 1 клетка
        assertFalse(a.intersects(gap1, 1));
    }

    @Test
    void overlappingRooms_intersect() {
        assertTrue(a.intersects(new Room(4, 4, 4, 4), 0));
    }

    @Test
    void center_isInsideRoom() {
        assertTrue(a.contains(a.center()));
        assertEquals(new Point(4, 4), a.center());
    }

    @Test
    void invalidSize_throws() {
        assertThrows(IllegalArgumentException.class, () -> new Room(0, 0, 0, 3));
    }
}
