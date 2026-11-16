package com.heirs.core.meta;

/**
 * Черты наследника (FR-HRS-05). Черта влияет на радиус обзора и/или золото забега.
 * {@link #NONE} означает отсутствие черты.
 */
public enum HeirTrait {
    NONE("Нет", 0, 1.0),
    MYOPIA("Близорукость", -2, 1.25),
    NIGHT_VISION("Ночное зрение", 2, 1.0),
    GREED("Алчность", 0, 1.5);

    private final String displayName;
    private final int visionBonus;
    private final double goldMultiplier;

    HeirTrait(String displayName, int visionBonus, double goldMultiplier) {
        this.displayName = displayName;
        this.visionBonus = visionBonus;
        this.goldMultiplier = goldMultiplier;
    }

    public String displayName() {
        return displayName;
    }

    public int visionBonus() {
        return visionBonus;
    }

    public double goldMultiplier() {
        return goldMultiplier;
    }

    /** Радиус обзора с учётом черты; никогда не меньше 1. */
    public int visionRadius(int baseRadius) {
        return Math.max(1, baseRadius + visionBonus);
    }

    /** Золото с учётом множителя черты, округление до ближайшего целого. */
    public int applyGold(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0: " + amount);
        }
        return (int) Math.round(amount * goldMultiplier);
    }
}
