package com.heirs.core.engine;

/**
 * Загрузка следующего этажа при спуске. Отделяет {@link TurnProcessor} от генератора:
 * в рабочей игре используется {@link RunFactory}, в тестах — детерминированная заглушка.
 */
@FunctionalInterface
public interface FloorTransition {

    /**
     * Переносит героя на этаж {@code newDepth}, заменяя уровень, врагов и золото.
     * Золото забега, счётчик ходов и характеристики героя сохраняются.
     */
    void enterFloor(RunState state, int newDepth);
}
