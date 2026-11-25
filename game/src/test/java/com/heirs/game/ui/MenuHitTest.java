package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class MenuHitTest {

    @Test
    void rowAt_findsEveryMenuRow() {
        float firstTop = 360f;
        float spacing = 34f;

        assertThat(MenuHit.rowAt(100f, 350f, 200f, firstTop, spacing, spacing, 4)).isZero();
        assertThat(MenuHit.rowAt(100f, 320f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(1);
        assertThat(MenuHit.rowAt(100f, 286f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(2);
        assertThat(MenuHit.rowAt(100f, 252f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(3);
    }

    @Test
    void rowAt_rejectsPointsOutsideMenu() {
        float firstTop = 360f;
        float spacing = 34f;

        assertThat(MenuHit.rowAt(100f, 361f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(-1);
        assertThat(MenuHit.rowAt(100f, 217f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(-1);
        assertThat(MenuHit.rowAt(-1f, 340f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(-1);
        assertThat(MenuHit.rowAt(201f, 340f, 200f, firstTop, spacing, spacing, 4)).isEqualTo(-1);
        assertThat(MenuHit.rowAt(100f, 340f, 200f, firstTop, spacing, spacing, 0)).isEqualTo(-1);
    }

    @Test
    void inRow_includesBorders_andExcludesOutside() {
        assertThat(MenuHit.inRow(0f, 360f, 200f, 360f, 34f)).isTrue();
        assertThat(MenuHit.inRow(200f, 326f, 200f, 360f, 34f)).isTrue();
        assertThat(MenuHit.inRow(100f, 325.9f, 200f, 360f, 34f)).isFalse();
        assertThat(MenuHit.inRow(100f, 360.1f, 200f, 360f, 34f)).isFalse();
        assertThat(MenuHit.inRow(-0.1f, 340f, 200f, 360f, 34f)).isFalse();
    }

    @Test
    void rowAt_rejectsNonPositiveSpacing() {
        assertThatThrownBy(() -> MenuHit.rowAt(0f, 0f, 100f, 100f, 0f, 20f, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> MenuHit.rowAt(0f, 0f, 100f, 100f, 20f, -1f, 3))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
