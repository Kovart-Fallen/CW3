package com.heirs.core.meta;

/**
 * Настраиваемые параметры баланса. Новые числа из ТЗ (раздел 6) добавляются сюда,
 * а не «зашиваются» в логику, чтобы их можно было проверять на граничных значениях.
 *
 * @param inheritanceRate доля золота забега, переходящая в казну (0..1)
 * @param baseHeirChoices базовое число вариантов наследника
 */
public record BalanceConfig(double inheritanceRate, int baseHeirChoices) {

    public BalanceConfig {
        if (Double.isNaN(inheritanceRate) || inheritanceRate < 0.0 || inheritanceRate > 1.0) {
            throw new IllegalArgumentException("inheritanceRate must be in [0,1]: " + inheritanceRate);
        }
        if (baseHeirChoices < 1) {
            throw new IllegalArgumentException("baseHeirChoices must be >= 1");
        }
    }

    public static BalanceConfig defaults() {
        return new BalanceConfig(1.0, 3);
    }
}
