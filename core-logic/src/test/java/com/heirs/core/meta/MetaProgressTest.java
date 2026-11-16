package com.heirs.core.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Граничные значения для казны, наследования золота и покупок (ТЗ: FR-HRS-02, FR-MET-02). */
class MetaProgressTest {

    private static final BalanceConfig FULL = BalanceConfig.defaults();

    @Test
    void deposit_fullRate_addsAllGold() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(123, FULL);
        assertEquals(123, m.gold());
    }

    @Test
    void deposit_zeroRate_addsNothing() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(500, new BalanceConfig(0.0, 3));
        assertEquals(0, m.gold());
    }

    @Test
    void deposit_halfRate_roundsDown() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(5, new BalanceConfig(0.5, 3));
        assertEquals(2, m.gold());
    }

    @Test
    void deposit_saturatesInsteadOfOverflowing() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(Integer.MAX_VALUE, FULL);
        m.depositRunGold(1000, FULL);
        assertEquals(Integer.MAX_VALUE, m.gold());
    }

    @Test
    void deposit_negativeGold_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> new MetaProgress(1).depositRunGold(-1, FULL));
    }

    @Test
    void invalidInheritanceRate_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> new BalanceConfig(-0.01, 3));
        assertThrows(IllegalArgumentException.class, () -> new BalanceConfig(1.01, 3));
        assertThrows(IllegalArgumentException.class, () -> new BalanceConfig(Double.NaN, 3));
    }

    @Test
    void restore_roundTripsAllFields_andDefaultsMissingUpgradesToZero() {
        Heir heir = new Heir("Мирена", HeroClass.MAGE, Ability.FIREBALL);

        MetaProgress restored = MetaProgress.restore(
                99L,
                500,
                7,
                12,
                heir,
                Map.of(UpgradeType.ATK, 3, UpgradeType.HEIR_SLOTS, 1),
                Set.of("met_keeper"));

        assertEquals(99L, restored.masterSeed());
        assertEquals(500, restored.gold());
        assertEquals(7, restored.generation());
        assertEquals(12, restored.bestDepth());
        assertEquals(heir, restored.heir());
        assertEquals(3, restored.level(UpgradeType.ATK));
        assertEquals(0, restored.level(UpgradeType.DEF));
        assertEquals(0, restored.level(UpgradeType.HP));
        assertEquals(1, restored.level(UpgradeType.HEIR_SLOTS));
        assertEquals(Set.of("met_keeper"), restored.flags());
    }

    @Test
    void restore_rejectsInvalidValues() {
        Heir heir = new Heir("Мирена", HeroClass.MAGE, Ability.FIREBALL);

        assertThrows(IllegalArgumentException.class, () -> MetaProgress.restore(
                1L, -1, 1, 0, heir, Map.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> MetaProgress.restore(
                1L, 0, 0, 0, heir, Map.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> MetaProgress.restore(
                1L, 0, 1, -1, heir, Map.of(), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> MetaProgress.restore(
                1L, 0, 1, 0, heir, Map.of(UpgradeType.ATK, 6), Set.of()));
        assertThrows(IllegalArgumentException.class, () -> MetaProgress.restore(
                1L, 0, 1, 0, heir, Map.of(UpgradeType.ATK, -1), Set.of()));
        assertThrows(NullPointerException.class, () -> MetaProgress.restore(
                1L, 0, 1, 0, null, Map.of(), Set.of()));
        assertThrows(NullPointerException.class, () -> MetaProgress.restore(
                1L, 0, 1, 0, heir, null, Set.of()));
        assertThrows(NullPointerException.class, () -> MetaProgress.restore(
                1L, 0, 1, 0, heir, Map.of(), null));
    }

    @Test
    void purchase_exactPrice_succeedsAndLeavesZero() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(50, FULL);                           // цена ATK уровня 1 = 50
        assertEquals(PurchaseResult.OK, m.purchase(UpgradeType.ATK));
        assertEquals(0, m.gold());
        assertEquals(1, m.level(UpgradeType.ATK));
    }

    @Test
    void purchase_oneGoldShort_isRefused_andStateUnchanged() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(49, FULL);
        assertEquals(PurchaseResult.NOT_ENOUGH_GOLD, m.purchase(UpgradeType.ATK));
        assertEquals(49, m.gold());
        assertEquals(0, m.level(UpgradeType.ATK));
    }

    @Test
    void costs_growLinearlyWithLevel() {
        assertEquals(50, UpgradeType.ATK.costForLevel(0));
        assertEquals(100, UpgradeType.ATK.costForLevel(1));
        assertEquals(250, UpgradeType.ATK.costForLevel(4));
        assertEquals(40, UpgradeType.HP.costForLevel(0));
        assertEquals(300, UpgradeType.HEIR_SLOTS.costForLevel(1));
    }

    @Test
    void purchase_atMaxLevel_isRefused() {
        MetaProgress m = new MetaProgress(1);
        m.depositRunGold(1_000_000, FULL);
        for (int i = 0; i < UpgradeType.HEIR_SLOTS.maxLevel(); i++) {
            assertEquals(PurchaseResult.OK, m.purchase(UpgradeType.HEIR_SLOTS));
        }
        int goldBefore = m.gold();
        assertEquals(PurchaseResult.MAXED, m.purchase(UpgradeType.HEIR_SLOTS));
        assertEquals(goldBefore, m.gold());
        assertFalse(m.notMaxed(UpgradeType.HEIR_SLOTS));
        assertFalse(m.canAfford(UpgradeType.HEIR_SLOTS));
    }

    @Test
    void heirChoices_growWithHeirSlotsUpgrade() {
        MetaProgress m = new MetaProgress(1);
        assertEquals(3, m.heirChoices(FULL));
        m.depositRunGold(150, FULL);
        m.purchase(UpgradeType.HEIR_SLOTS);
        assertEquals(4, m.heirChoices(FULL));
    }

    @Test
    void bestDepth_keepsMaximum_andGenerationAdvances() {
        MetaProgress m = new MetaProgress(1);
        m.recordDepth(4);
        m.recordDepth(2);
        assertEquals(4, m.bestDepth());
        assertEquals(1, m.generation());
        m.advanceGeneration();
        assertEquals(2, m.generation());
    }

    @Test
    void flags_areRemembered() {
        MetaProgress m = new MetaProgress(1);
        assertFalse(m.hasFlag("met_keeper"));
        m.setFlag("met_keeper");
        assertTrue(m.hasFlag("met_keeper"));
    }
}
