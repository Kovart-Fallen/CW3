package com.heirs.core.combat;

/**
 * Результат одного броска урона (ТЗ, раздел 6.1).
 *
 * @param variance разброс, добавленный к ATK − DEF (обычно −1, 0 или +1)
 * @param critical был ли удар критическим
 * @param damage итоговый урон после минимума 1 и множителя крита
 */
public record DamageRoll(int variance, boolean critical, int damage) {

    public DamageRoll {
        if (damage < 1) {
            throw new IllegalArgumentException("damage must be >= 1: " + damage);
        }
    }
}
