package com.heirs.core.meta;

/**
 * Настраиваемые параметры баланса. Новые числа из ТЗ (раздел 6) добавляются сюда,
 * а не «зашиваются» в логику, чтобы их можно было проверять на граничных значениях.
 *
 * @param inheritanceRate доля золота забега, переходящая в казну (0..1)
 * @param baseHeirChoices базовое число вариантов наследника
 * @param critChance вероятность критического удара (0..1)
 * @param critMultiplier множитель критического удара (>= 1)
 * @param damageVariance разброс урона: v равномерно в [-damageVariance, damageVariance]
 */
public record BalanceConfig(
        double inheritanceRate,
        int baseHeirChoices,
        double critChance,
        int critMultiplier,
        int damageVariance) {

    /** Параметры боя по умолчанию (ТЗ, разделы 6.1): крит 10%, множитель 2, разброс ±1. */
    public static final double DEFAULT_CRIT_CHANCE = 0.10;
    public static final int DEFAULT_CRIT_MULTIPLIER = 2;
    public static final int DEFAULT_DAMAGE_VARIANCE = 1;

    public BalanceConfig {
        if (Double.isNaN(inheritanceRate) || inheritanceRate < 0.0 || inheritanceRate > 1.0) {
            throw new IllegalArgumentException("inheritanceRate must be in [0,1]: " + inheritanceRate);
        }
        if (baseHeirChoices < 1) {
            throw new IllegalArgumentException("baseHeirChoices must be >= 1: " + baseHeirChoices);
        }
        if (Double.isNaN(critChance) || critChance < 0.0 || critChance > 1.0) {
            throw new IllegalArgumentException("critChance must be in [0,1]: " + critChance);
        }
        if (critMultiplier < 1) {
            throw new IllegalArgumentException("critMultiplier must be >= 1: " + critMultiplier);
        }
        if (damageVariance < 0) {
            throw new IllegalArgumentException("damageVariance must be >= 0: " + damageVariance);
        }
    }

    /** Совместимый конструктор этапа 1: боевые параметры берутся по умолчанию. */
    public BalanceConfig(double inheritanceRate, int baseHeirChoices) {
        this(
                inheritanceRate,
                baseHeirChoices,
                DEFAULT_CRIT_CHANCE,
                DEFAULT_CRIT_MULTIPLIER,
                DEFAULT_DAMAGE_VARIANCE);
    }

    public static BalanceConfig defaults() {
        return new BalanceConfig(1.0, 3);
    }
}
