package com.heirs.core.entity;

/**
 * Тип врага и его базовые характеристики (ТЗ, раздел 6.4).
 *
 * <p>Масштабирование по глубине целочисленное, без плавающей точки:
 * {@code floor(base × (100 + 15 × (depth − 1)) / 100)} для HP и ATK. Так результат
 * одинаков на всех платформах и не зависит от округления double.
 */
public enum EnemyType {
    RAT(1, 6, 3, 0, 8, 3, 4, 1),
    SKELETON(2, 12, 4, 1, 6, 6, 8, 2),
    GOBLIN(3, 9, 5, 0, 7, 10, 12, 3);

    private final int threatCost;
    private final int baseHp;
    private final int baseAtk;
    private final int baseDef;
    private final int aggroRange;
    private final int baseGold;
    private final int baseXp;
    private final int minDepth;

    EnemyType(
            int threatCost,
            int baseHp,
            int baseAtk,
            int baseDef,
            int aggroRange,
            int baseGold,
            int baseXp,
            int minDepth) {
        this.threatCost = threatCost;
        this.baseHp = baseHp;
        this.baseAtk = baseAtk;
        this.baseDef = baseDef;
        this.aggroRange = aggroRange;
        this.baseGold = baseGold;
        this.baseXp = baseXp;
        this.minDepth = minDepth;
    }

    /** Стоимость в бюджете угрозы этажа. */
    public int threatCost() {
        return threatCost;
    }

    public int baseHp() {
        return baseHp;
    }

    public int baseAtk() {
        return baseAtk;
    }

    public int baseDef() {
        return baseDef;
    }

    /** Радиус агрессии в клетках пути (этап 4). */
    public int aggroRange() {
        return aggroRange;
    }

    public int baseGold() {
        return baseGold;
    }

    /** Опыт за убийство: {@code 4 × стоимость} (ТЗ, раздел 6.4). */
    public int baseXp() {
        return baseXp;
    }

    /** Минимальная глубина, на которой тип разрешён. */
    public int minDepth() {
        return minDepth;
    }

    public boolean isAvailableAt(int depth) {
        return depth >= minDepth;
    }

    /** HP с масштабированием по глубине. */
    public int hpAtDepth(int depth) {
        return scale(baseHp, 15, depth);
    }

    /** ATK с масштабированием по глубине. */
    public int atkAtDepth(int depth) {
        return scale(baseAtk, 15, depth);
    }

    /** Золото за убийство с округлением до ближайшего целого (ТЗ, раздел 6.4). */
    public int goldAtDepth(int depth) {
        checkDepth(depth);
        int scaled = baseGold * (100 + 10 * (depth - 1));
        return (scaled + 50) / 100;
    }

    /** Бюджет угрозы этажа: {@code 4 + 2 × глубина}. */
    public static int threatBudget(int depth) {
        checkDepth(depth);
        return 4 + 2 * depth;
    }

    private static int scale(int base, int percentPerDepth, int depth) {
        checkDepth(depth);
        return base * (100 + percentPerDepth * (depth - 1)) / 100;
    }

    private static void checkDepth(int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
    }
}
