package com.heirs.core.flow;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Конечный автомат верхнего уровня: переходы из таблицы ТЗ (раздел 4.4) плюс
 * {@code HUB ↔ INTERIOR} для входа в интерьеры лавок.
 */
public final class GameFlow {

    private static final Map<GamePhase, Set<GamePhase>> ALLOWED = new EnumMap<>(GamePhase.class);

    static {
        ALLOWED.put(GamePhase.MAIN_MENU, EnumSet.of(GamePhase.HUB));
        ALLOWED.put(GamePhase.HUB, EnumSet.of(
                GamePhase.DIALOGUE, GamePhase.DUNGEON, GamePhase.INTERIOR, GamePhase.MAIN_MENU));
        ALLOWED.put(GamePhase.INTERIOR, EnumSet.of(GamePhase.HUB));
        ALLOWED.put(GamePhase.DIALOGUE, EnumSet.of(GamePhase.HUB));
        ALLOWED.put(GamePhase.DUNGEON, EnumSet.of(GamePhase.RUN_SUMMARY));
        ALLOWED.put(GamePhase.RUN_SUMMARY, EnumSet.of(GamePhase.HEIR_SELECT));
        ALLOWED.put(GamePhase.HEIR_SELECT, EnumSet.of(GamePhase.HUB));
    }

    private GamePhase current = GamePhase.MAIN_MENU;

    public GamePhase current() {
        return current;
    }

    public static Set<GamePhase> allowedFrom(GamePhase phase) {
        return EnumSet.copyOf(ALLOWED.get(phase));
    }

    public boolean canTransition(GamePhase to) {
        return ALLOWED.get(current).contains(to);
    }

    /** @throws IllegalTransitionException если переход недопустим */
    public void transition(GamePhase to) {
        if (!canTransition(to)) {
            throw new IllegalTransitionException(current, to);
        }
        current = to;
    }
}
