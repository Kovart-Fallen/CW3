package com.heirs.core.meta;

/** Постоянные улучшения, покупаемые за золото в казне (ТЗ, раздел 6.5). */
public enum UpgradeType {
    ATK(5, 50, 1),
    DEF(5, 50, 1),
    HP(5, 40, 5),
    HEIR_SLOTS(2, 150, 1);

    private final int maxLevel;
    private final int baseCost;
    private final int effectPerLevel;

    UpgradeType(int maxLevel, int baseCost, int effectPerLevel) {
        this.maxLevel = maxLevel;
        this.baseCost = baseCost;
        this.effectPerLevel = effectPerLevel;
    }

    public int maxLevel() {
        return maxLevel;
    }

    public int effectPerLevel() {
        return effectPerLevel;
    }

    /** Цена следующего уровня при текущем уровне {@code currentLevel}: baseCost * (currentLevel + 1). */
    public int costForLevel(int currentLevel) {
        return baseCost * (currentLevel + 1);
    }
}
