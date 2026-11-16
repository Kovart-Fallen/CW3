package com.heirs.core.flow;

/** Попытка перейти между состояниями, которые не связаны допустимым переходом. */
public final class IllegalTransitionException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    public IllegalTransitionException(GamePhase from, GamePhase to) {
        super("Illegal transition: " + from + " -> " + to);
    }
}
