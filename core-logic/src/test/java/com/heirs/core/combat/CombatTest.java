package com.heirs.core.combat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.rng.GameRandom;
import org.junit.jupiter.api.Test;

class CombatTest {

    private static BalanceConfig config(double critChance, int critMultiplier, int variance) {
        return new BalanceConfig(1.0, 3, critChance, critMultiplier, variance);
    }

    private static BalanceConfig fixed() {
        return config(0.0, 2, 0);
    }

    @Test
    void attackEqualsDefence_dealsMinimumOne() {
        assertThat(Combat.damageFor(5, 5, 0, false, config(0.0, 2, 1))).isEqualTo(1);
        assertThat(Combat.damageFor(5, 5, 1, false, config(0.0, 2, 1))).isEqualTo(1);
    }

    @Test
    void attackBelowDefence_dealsMinimumOne() {
        assertThat(Combat.damageFor(3, 10, 0, false, config(0.0, 2, 1))).isEqualTo(1);
        assertThat(Combat.damageFor(0, 100, -1, false, config(0.0, 2, 1))).isEqualTo(1);
    }

    @Test
    void varianceBoundaries_changeDamageByExactlyOne() {
        BalanceConfig config = config(0.0, 2, 1);

        assertThat(Combat.damageFor(10, 5, -1, false, config)).isEqualTo(4);
        assertThat(Combat.damageFor(10, 5, 0, false, config)).isEqualTo(5);
        assertThat(Combat.damageFor(10, 5, 1, false, config)).isEqualTo(6);
    }

    @Test
    void criticalHit_doublesDamage_afterMinimumIsApplied() {
        BalanceConfig config = config(0.0, 2, 1);

        assertThat(Combat.damageFor(10, 5, 0, true, config)).isEqualTo(10);
        assertThat(Combat.damageFor(0, 100, 0, true, config)).isEqualTo(2);
    }

    @Test
    void criticalMultiplier_isConfigurable() {
        BalanceConfig triple = config(0.0, 3, 1);

        assertThat(Combat.damageFor(10, 5, 0, true, triple)).isEqualTo(15);
    }

    @Test
    void varianceOutsideConfiguredRange_isRejected() {
        assertThatThrownBy(() -> Combat.damageFor(10, 5, -2, false, config(0.0, 2, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Combat.damageFor(10, 5, 2, false, config(0.0, 2, 1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Combat.damageFor(10, 5, 1, false, config(0.0, 2, 0)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativeStats_areRejected() {
        assertThatThrownBy(() -> Combat.damageFor(-1, 5, 0, false, fixed()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Combat.damageFor(10, -1, 0, false, fixed()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void roll_consumesVarianceThenCrit_inThatOrder() {
        BalanceConfig config = config(0.5, 2, 1);
        GameRandom actual = new GameRandom(12345L);

        DamageRoll roll = Combat.roll(7, 2, actual, config);

        GameRandom expected = new GameRandom(12345L);
        int variance = expected.nextInt(-1, 1);
        boolean critical = expected.chance(0.5);
        int damage = Combat.damageFor(7, 2, variance, critical, config);

        assertThat(roll.variance()).isEqualTo(variance);
        assertThat(roll.critical()).isEqualTo(critical);
        assertThat(roll.damage()).isEqualTo(damage);
        assertThat(actual.state()).isEqualTo(expected.state());
    }

    @Test
    void roll_withZeroCritChance_neverCrits_andWithOne_alwaysCrits() {
        for (long seed = 0; seed < 100; seed++) {
            DamageRoll never = Combat.roll(10, 5, new GameRandom(seed), config(0.0, 2, 1));
            DamageRoll always = Combat.roll(10, 5, new GameRandom(seed), config(1.0, 2, 1));

            assertThat(never.critical()).isFalse();
            assertThat(never.damage()).isBetween(4, 6);
            assertThat(always.critical()).isTrue();
            assertThat(always.damage()).isBetween(8, 12);
        }
    }

    @Test
    void roll_withZeroVariance_alwaysUsesBaseStats() {
        BalanceConfig config = config(0.0, 2, 0);

        for (long seed = 0; seed < 50; seed++) {
            DamageRoll roll = Combat.roll(10, 5, new GameRandom(seed), config);

            assertThat(roll.variance()).isZero();
            assertThat(roll.damage()).isEqualTo(5);
        }
    }

    @Test
    void roll_rejectsNullArguments() {
        assertThatThrownBy(() -> Combat.roll(5, 2, null, fixed()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Combat.roll(5, 2, new GameRandom(1), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void damageRoll_rejectsNonPositiveDamage() {
        assertThatThrownBy(() -> new DamageRoll(0, false, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
