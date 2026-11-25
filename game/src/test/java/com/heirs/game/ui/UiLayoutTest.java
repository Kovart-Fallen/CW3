package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;

class UiLayoutTest {

    @Test
    void fraction_clampsAndHandlesZeroMax() {
        assertThat(UiLayout.fraction(0, 30)).isZero();
        assertThat(UiLayout.fraction(15, 30)).isCloseTo(0.5f, within(1e-6f));
        assertThat(UiLayout.fraction(30, 30)).isEqualTo(1f);
        assertThat(UiLayout.fraction(45, 30)).isEqualTo(1f);
        assertThat(UiLayout.fraction(-5, 30)).isZero();
        assertThat(UiLayout.fraction(10, 0)).isZero();
        assertThat(UiLayout.fraction(10, -1)).isZero();
    }

    @Test
    void clamp01_keepsRange() {
        assertThat(UiLayout.clamp01(-0.2f)).isZero();
        assertThat(UiLayout.clamp01(0.4f)).isEqualTo(0.4f);
        assertThat(UiLayout.clamp01(1.7f)).isEqualTo(1f);
    }

    @Test
    void contains_includesBorders() {
        assertThat(UiLayout.contains(10f, 20f, 10f, 20f, 100f, 40f)).isTrue();
        assertThat(UiLayout.contains(110f, 60f, 10f, 20f, 100f, 40f)).isTrue();
        assertThat(UiLayout.contains(9.9f, 40f, 10f, 20f, 100f, 40f)).isFalse();
        assertThat(UiLayout.contains(50f, 60.1f, 10f, 20f, 100f, 40f)).isFalse();
    }
}
