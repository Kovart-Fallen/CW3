package com.heirs.core.rng;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GameRandomTest {

    @Test
    void sameSeed_producesSameSequence() {
        GameRandom a = new GameRandom(42);
        GameRandom b = new GameRandom(42);
        for (int i = 0; i < 1000; i++) {
            assertEquals(a.nextLong(), b.nextLong());
        }
    }

    @Test
    void differentSeeds_produceDifferentSequences() {
        assertNotEquals(new GameRandom(1).nextLong(), new GameRandom(2).nextLong());
    }

    @Test
    void nextIntBound_staysInRange() {
        GameRandom r = new GameRandom(7);
        for (int i = 0; i < 10_000; i++) {
            int v = r.nextInt(6);
            assertTrue(v >= 0 && v < 6, "value out of range: " + v);
        }
    }

    @Test
    void nextIntRange_reachesBothInclusiveEnds() {
        GameRandom r = new GameRandom(11);
        boolean sawMin = false;
        boolean sawMax = false;
        for (int i = 0; i < 5_000; i++) {
            int v = r.nextInt(-1, 1);
            assertTrue(v >= -1 && v <= 1);
            sawMin |= v == -1;
            sawMax |= v == 1;
        }
        assertTrue(sawMin && sawMax);
    }

    @Test
    void nextIntRange_singleValue_returnsIt() {
        assertEquals(5, new GameRandom(3).nextInt(5, 5));
    }

    @Test
    void invalidBounds_throw() {
        GameRandom r = new GameRandom(1);
        assertThrows(IllegalArgumentException.class, () -> r.nextInt(0));
        assertThrows(IllegalArgumentException.class, () -> r.nextInt(-3));
        assertThrows(IllegalArgumentException.class, () -> r.nextInt(5, 4));
    }

    @Test
    void nextDouble_isInUnitInterval() {
        GameRandom r = new GameRandom(5);
        for (int i = 0; i < 10_000; i++) {
            double d = r.nextDouble();
            assertTrue(d >= 0.0 && d < 1.0);
        }
    }

    @Test
    void chance_extremes() {
        GameRandom r = new GameRandom(9);
        for (int i = 0; i < 1000; i++) {
            assertTrue(!r.chance(0.0));
            assertTrue(r.chance(1.0));
        }
    }

    @Test
    void pick_emptyList_throws() {
        assertThrows(IllegalArgumentException.class, () -> new GameRandom(1).pick(List.of()));
    }

    @Test
    void stateRoundTrip_continuesTheSameSequence() {
        GameRandom a = new GameRandom(100);
        a.nextLong();
        a.nextLong();
        GameRandom b = GameRandom.fromState(a.state());
        assertEquals(a.nextLong(), b.nextLong());
    }

    @Test
    void derive_isDeterministic_andStreamsDiffer() {
        assertEquals(GameRandom.derive(1, "heirs", 3).nextLong(), GameRandom.derive(1, "heirs", 3).nextLong());
        assertNotEquals(GameRandom.derive(1, "heirs", 3).nextLong(), GameRandom.derive(1, "floor", 3).nextLong());
        assertNotEquals(GameRandom.derive(1, "heirs", 3).nextLong(), GameRandom.derive(1, "heirs", 4).nextLong());
    }

    @Test
    void fork_isIndependentOfParentAfterCreation() {
        GameRandom parent = new GameRandom(77);
        GameRandom child = parent.fork();
        long childFirst = child.nextLong();
        GameRandom parent2 = new GameRandom(77);
        GameRandom child2 = parent2.fork();
        assertEquals(childFirst, child2.nextLong());
    }
}
