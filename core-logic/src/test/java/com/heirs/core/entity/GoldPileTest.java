package com.heirs.core.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import org.junit.jupiter.api.Test;

class GoldPileTest {

    @Test
    void storesPositionAndAmount() {
        GoldPile pile = new GoldPile(new Point(2, 3), 15);

        assertThat(pile.position()).isEqualTo(new Point(2, 3));
        assertThat(pile.amount()).isEqualTo(15);
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> new GoldPile(new Point(1, 1), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GoldPile(new Point(1, 1), -5))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullPosition() {
        assertThatThrownBy(() -> new GoldPile(null, 5)).isInstanceOf(NullPointerException.class);
    }
}
