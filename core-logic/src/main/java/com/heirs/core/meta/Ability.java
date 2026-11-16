package com.heirs.core.meta;

/** Активные способности наследников (ТЗ, раздел 6.3). */
public enum Ability {
    DASH(5),
    SHIELD(8),
    ARROW_VOLLEY(6),
    FIREBALL(6),
    HEAL(8);

    private final int cooldown;

    Ability(int cooldown) {
        this.cooldown = cooldown;
    }

    /** Перезарядка в ходах. */
    public int cooldown() {
        return cooldown;
    }
}
