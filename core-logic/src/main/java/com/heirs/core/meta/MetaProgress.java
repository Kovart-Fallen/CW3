package com.heirs.core.meta;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Мета-прогресс между забегами: казна, уровни улучшений, текущий наследник, поколение, флаги
 * диалогов. Именно это состояние сохраняется в meta.json (ТЗ, раздел 7.3).
 */
public final class MetaProgress {

    private final long masterSeed;
    private int gold;
    private int generation = 1;
    private int bestDepth;
    private Heir heir;
    private final Map<UpgradeType, Integer> levels = new EnumMap<>(UpgradeType.class);
    private final Set<String> flags = new TreeSet<>();

    public MetaProgress(long masterSeed) {
        this.masterSeed = masterSeed;
        for (UpgradeType t : UpgradeType.values()) {
            levels.put(t, 0);
        }
    }

    public long masterSeed() {
        return masterSeed;
    }

    public int gold() {
        return gold;
    }

    public int generation() {
        return generation;
    }

    public int bestDepth() {
        return bestDepth;
    }

    public Heir heir() {
        return heir;
    }

    public void setHeir(Heir heir) {
        this.heir = heir;
    }

    public int level(UpgradeType type) {
        return levels.get(type);
    }

    /**
     * Переводит золото забега в казну: floor(runGold * inheritanceRate), с насыщением на
     * {@link Integer#MAX_VALUE} (без переполнения).
     */
    public void depositRunGold(int runGold, BalanceConfig config) {
        if (runGold < 0) {
            throw new IllegalArgumentException("runGold must be >= 0: " + runGold);
        }
        long deposit = (long) Math.floor(runGold * config.inheritanceRate());
        gold = (int) Math.min((long) Integer.MAX_VALUE, (long) gold + deposit);
    }

    public boolean notMaxed(UpgradeType type) {
        return level(type) < type.maxLevel();
    }

    public int nextCost(UpgradeType type) {
        return type.costForLevel(level(type));
    }

    public boolean canAfford(UpgradeType type) {
        return notMaxed(type) && gold >= nextCost(type);
    }

    /** Покупка атомарна: при отказе состояние не меняется. */
    public PurchaseResult purchase(UpgradeType type) {
        if (!notMaxed(type)) {
            return PurchaseResult.MAXED;
        }
        int cost = nextCost(type);
        if (gold < cost) {
            return PurchaseResult.NOT_ENOUGH_GOLD;
        }
        gold -= cost;
        levels.put(type, level(type) + 1);
        return PurchaseResult.OK;
    }

    /** Сколько вариантов наследника предлагать сейчас. */
    public int heirChoices(BalanceConfig config) {
        return config.baseHeirChoices() + level(UpgradeType.HEIR_SLOTS);
    }

    public void recordDepth(int depth) {
        bestDepth = Math.max(bestDepth, depth);
    }

    public void advanceGeneration() {
        generation++;
    }

    public void setFlag(String flag) {
        flags.add(flag);
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public Set<String> flags() {
        return Set.copyOf(flags);
    }
}
