package com.heirs.core.flow;

/** Верхнеуровневые состояния игры (ТЗ, раздел 4.4; {@code INTERIOR} — расширение для лавок). */
public enum GamePhase {
    MAIN_MENU,
    HUB,
    INTERIOR,
    DIALOGUE,
    DUNGEON,
    RUN_SUMMARY,
    HEIR_SELECT
}
