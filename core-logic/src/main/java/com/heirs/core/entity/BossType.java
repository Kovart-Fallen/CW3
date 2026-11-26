package com.heirs.core.entity;

/**
 * Босс каждых пяти этажей. Тип циклически меняется: 5 — Костяной страж,
 * 10 — Чумной громила, 15 — Бездонный колдун, 20 — снова страж и т.д.
 */
public enum BossType {
    BONE_WARDEN("Костяной страж", 120, 12, 4, 60, 5.0f, 1.7f, 0.8f),
    PLAGUE_BRUTE("Чумной громила", 160, 16, 3, 70, 2.0f, 1.4f, 1.15f),
    ABYSS_SORCERER("Бездонный колдун", 110, 13, 2, 65, 6.5f, 1.5f, 0.7f);

    public static final int FLOOR_INTERVAL = 5;

    private final String displayName;
    private final int baseHp;
    private final int baseAtk;
    private final int baseDef;
    private final int baseXp;
    private final float attackRange;
    private final float attackCooldown;
    private final float speedFactor;

    BossType(
            String displayName,
            int baseHp,
            int baseAtk,
            int baseDef,
            int baseXp,
            float attackRange,
            float attackCooldown,
            float speedFactor) {
        this.displayName = displayName;
        this.baseHp = baseHp;
        this.baseAtk = baseAtk;
        this.baseDef = baseDef;
        this.baseXp = baseXp;
        this.attackRange = attackRange;
        this.attackCooldown = attackCooldown;
        this.speedFactor = speedFactor;
    }

    public String displayName() {
        return displayName;
    }

    public int baseDef() {
        return baseDef;
    }

    public float attackRange() {
        return attackRange;
    }

    public float attackCooldown() {
        return attackCooldown;
    }

    public float speedFactor() {
        return speedFactor;
    }

    public static boolean isBossDepth(int depth) {
        return depth > 0 && depth % FLOOR_INTERVAL == 0;
    }

    public static BossType forDepth(int depth) {
        if (!isBossDepth(depth)) {
            throw new IllegalArgumentException("boss depth must be a positive multiple of 5: " + depth);
        }
        int index = (depth / FLOOR_INTERVAL - 1) % values().length;
        return values()[index];
    }

    public int hpAtDepth(int depth) {
        return scale(baseHp, depth);
    }

    public int atkAtDepth(int depth) {
        return scale(baseAtk, depth);
    }

    public int xpAtDepth(int depth) {
        return scale(baseXp, depth);
    }

    private static int scale(int base, int depth) {
        if (!isBossDepth(depth)) {
            throw new IllegalArgumentException("boss depth must be a positive multiple of 5: " + depth);
        }
        return base * (100 + 20 * (depth - 1)) / 100;
    }
}
