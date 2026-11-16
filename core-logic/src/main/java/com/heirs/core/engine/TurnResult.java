package com.heirs.core.engine;

import java.util.List;

/**
 * Результат обработки одной команды.
 *
 * @param events события в порядке возникновения; список неизменяемый
 * @param turnConsumed засчитан ли ход: при недопустимой команде {@code false},
 *                     и состояние (включая ходы врагов) не меняется
 */
public record TurnResult(List<GameEvent> events, boolean turnConsumed) {

    public TurnResult {
        events = List.copyOf(events);
    }

    /** Недопустимая команда: событий нет, ход не потрачен. */
    public static TurnResult rejected() {
        return new TurnResult(List.of(), false);
    }
}
