package com.heirs.core.meta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class BalanceConfigTest {

    @Test
    void defaults_matchSpecification() {
        BalanceConfig config = BalanceConfig.defaults();

        assertThat(config.inheritanceRate()).isEqualTo(1.0);
        assertThat(config.baseHeirChoices()).isEqualTo(3);
        assertThat(config.critChance()).isEqualTo(0.10);
        assertThat(config.critMultiplier()).isEqualTo(2);
        assertThat(config.damageVariance()).isEqualTo(1);
    }

    @Test
    void twoArgumentConstructor_keepsStageOneBehaviour_andUsesCombatDefaults() {
        BalanceConfig config = new BalanceConfig(0.5, 4);

        assertThat(config.inheritanceRate()).isEqualTo(0.5);
        assertThat(config.baseHeirChoices()).isEqualTo(4);
        assertThat(config.critChance()).isEqualTo(0.10);
        assertThat(config.critMultiplier()).isEqualTo(2);
        assertThat(config.damageVariance()).isEqualTo(1);
    }

    @Test
    void critChance_acceptsBothBounds() {
        assertThat(new BalanceConfig(1.0, 3, 0.0, 2, 1).critChance()).isZero();
        assertThat(new BalanceConfig(1.0, 3, 1.0, 2, 1).critChance()).isEqualTo(1.0);
    }

    @Test
    void critChance_outsideBoundsOrNaN_isRejected() {
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, -0.01, 2, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, 1.01, 2, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, Double.NaN, 2, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void critMultiplier_acceptsOne_andRejectsBelowOne() {
        assertThat(new BalanceConfig(1.0, 3, 0.1, 1, 1).critMultiplier()).isEqualTo(1);
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, 0.1, 0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, 0.1, -1, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void damageVariance_acceptsZero_andRejectsNegative() {
        assertThat(new BalanceConfig(1.0, 3, 0.1, 2, 0).damageVariance()).isZero();
        assertThatThrownBy(() -> new BalanceConfig(1.0, 3, 0.1, 2, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void baseHeirChoices_rejectsZero() {
        assertThatThrownBy(() -> new BalanceConfig(1.0, 0, 0.1, 2, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
