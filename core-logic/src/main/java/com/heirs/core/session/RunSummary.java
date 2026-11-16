package com.heirs.core.session;

/**
 * Итоги завершённого забега (ТЗ, FR-HRS-01). Показываются на экране итогов до выбора наследника.
 *
 * @param depth достигнутая глубина
 * @param kills число убитых врагов
 * @param gold золото, подобранное и заработанное за забег
 * @param xp суммарный опыт за забег
 * @param inheritedGold сколько золота перешло в казну
 * @param treasury казна после наследования
 */
public record RunSummary(
        int depth, int kills, int gold, int xp, int inheritedGold, int treasury) {

    public RunSummary {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
        if (kills < 0) {
            throw new IllegalArgumentException("kills must be >= 0: " + kills);
        }
        if (gold < 0) {
            throw new IllegalArgumentException("gold must be >= 0: " + gold);
        }
        if (xp < 0) {
            throw new IllegalArgumentException("xp must be >= 0: " + xp);
        }
        if (inheritedGold < 0) {
            throw new IllegalArgumentException("inheritedGold must be >= 0: " + inheritedGold);
        }
        if (treasury < 0) {
            throw new IllegalArgumentException("treasury must be >= 0: " + treasury);
        }
    }
}
