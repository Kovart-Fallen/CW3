package com.heirs.core.flow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GameFlowTest {

    private static final Map<GamePhase, Set<GamePhase>> EXPECTED = Map.of(
            GamePhase.MAIN_MENU, Set.of(GamePhase.HUB),
            GamePhase.HUB, Set.of(
                    GamePhase.DIALOGUE, GamePhase.DUNGEON, GamePhase.INTERIOR, GamePhase.MAIN_MENU),
            GamePhase.INTERIOR, Set.of(GamePhase.HUB),
            GamePhase.DIALOGUE, Set.of(GamePhase.HUB),
            GamePhase.DUNGEON, Set.of(GamePhase.RUN_SUMMARY),
            GamePhase.RUN_SUMMARY, Set.of(GamePhase.HEIR_SELECT),
            GamePhase.HEIR_SELECT, Set.of(GamePhase.HUB));

    static Stream<GamePhase> phases() {
        return Stream.of(GamePhase.values());
    }

    @Test
    void startsInMainMenu() {
        assertEquals(GamePhase.MAIN_MENU, new GameFlow().current());
    }

    @Test
    void fullRunLoop_isAllowed() {
        GameFlow f = new GameFlow();
        f.transition(GamePhase.HUB);
        f.transition(GamePhase.DIALOGUE);
        f.transition(GamePhase.HUB);
        f.transition(GamePhase.INTERIOR);
        f.transition(GamePhase.HUB);
        f.transition(GamePhase.DUNGEON);
        f.transition(GamePhase.RUN_SUMMARY);
        f.transition(GamePhase.HEIR_SELECT);
        f.transition(GamePhase.HUB);
        assertEquals(GamePhase.HUB, f.current());
    }

    @Test
    void cannotSkipSummaryOrHeirSelection() {
        GameFlow f = new GameFlow();
        f.transition(GamePhase.HUB);
        f.transition(GamePhase.DUNGEON);
        assertThrows(IllegalTransitionException.class, () -> f.transition(GamePhase.HUB));
        assertThrows(IllegalTransitionException.class, () -> f.transition(GamePhase.HEIR_SELECT));
        assertEquals(GamePhase.DUNGEON, f.current(), "failed transition must not change the state");
    }

    @ParameterizedTest
    @MethodSource("phases")
    void allowedFrom_matchesSpecificationTable(GamePhase from) {
        assertEquals(EXPECTED.get(from), GameFlow.allowedFrom(from));
    }

    @ParameterizedTest
    @MethodSource("phases")
    void everyPair_isAcceptedOrRejectedAccordingToTable(GamePhase target) {
        for (GamePhase from : GamePhase.values()) {
            GameFlow f = navigateTo(from);
            boolean expected = EXPECTED.get(from).contains(target);
            assertEquals(expected, f.canTransition(target), from + " -> " + target);
            if (!expected) {
                assertThrows(IllegalTransitionException.class, () -> f.transition(target));
                assertFalse(f.current() != from);
            }
        }
    }

    /** Строит автомат, находящийся в заданном состоянии, только допустимыми переходами. */
    private static GameFlow navigateTo(GamePhase phase) {
        GameFlow f = new GameFlow();
        switch (phase) {
            case MAIN_MENU -> { }
            case HUB -> f.transition(GamePhase.HUB);
            case INTERIOR -> {
                f.transition(GamePhase.HUB);
                f.transition(GamePhase.INTERIOR);
            }
            case DIALOGUE -> {
                f.transition(GamePhase.HUB);
                f.transition(GamePhase.DIALOGUE);
            }
            case DUNGEON -> {
                f.transition(GamePhase.HUB);
                f.transition(GamePhase.DUNGEON);
            }
            case RUN_SUMMARY -> {
                f.transition(GamePhase.HUB);
                f.transition(GamePhase.DUNGEON);
                f.transition(GamePhase.RUN_SUMMARY);
            }
            case HEIR_SELECT -> {
                f.transition(GamePhase.HUB);
                f.transition(GamePhase.DUNGEON);
                f.transition(GamePhase.RUN_SUMMARY);
                f.transition(GamePhase.HEIR_SELECT);
            }
            default -> throw new IllegalStateException();
        }
        assertEquals(phase, f.current());
        return f;
    }
}
