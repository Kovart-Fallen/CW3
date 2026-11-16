package com.heirs.core.combat;

import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.rng.GameRandom;
import java.util.Objects;

/**
 * Боевая формула ТЗ, раздел 6.1 (FR-CMB-01).
 *
 * <p>Порядок обращений к ГСЧ фиксирован и не зависит от промежуточных результатов:
 * сначала разброс {@code rng.nextInt(-variance, variance)}, затем крит
 * {@code rng.chance(critChance)}. Оба числа расходуются всегда, поэтому replay и
 * {@code stateHash} не зависят от того, попал ли удар.
 */
public final class Combat {

    private Combat() {
    }

    /**
     * Бросает урон и возвращает все составляющие броска.
     *
     * @param attack атака атакующего (>= 0)
     * @param defence защита цели (>= 0)
     * @param random источник случайности текущего забега
     * @param config параметры разброса и крита
     */
    public static DamageRoll roll(
            int attack, int defence, GameRandom random, BalanceConfig config) {
        Objects.requireNonNull(random, "random");
        Objects.requireNonNull(config, "config");
        int variance = random.nextInt(-config.damageVariance(), config.damageVariance());
        int base = baseDamage(attack, defence, variance);
        boolean critical = random.chance(config.critChance());
        int damage = critical ? base * config.critMultiplier() : base;
        return new DamageRoll(variance, critical, damage);
    }

    /**
     * Чистый расчёт урона по заранее известному разбросу и признаку крита.
     * Удобен для проверки граничных значений без подбора seed.
     */
    public static int damageFor(
            int attack, int defence, int variance, boolean critical, BalanceConfig config) {
        Objects.requireNonNull(config, "config");
        if (variance < -config.damageVariance() || variance > config.damageVariance()) {
            throw new IllegalArgumentException(
                    "variance " + variance + " is outside ±" + config.damageVariance());
        }
        int damage = baseDamage(attack, defence, variance);
        return critical ? damage * config.critMultiplier() : damage;
    }

    private static int baseDamage(int attack, int defence, int variance) {
        if (attack < 0) {
            throw new IllegalArgumentException("attack must be >= 0: " + attack);
        }
        if (defence < 0) {
            throw new IllegalArgumentException("defence must be >= 0: " + defence);
        }
        return Math.max(1, attack - defence + variance);
    }
}
