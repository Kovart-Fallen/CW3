package com.heirs.game.input;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ScrollInputTest {

    @Test
    void accumulatesWheelAndConsumesOnce() {
        ScrollInput input = new ScrollInput();

        input.scrolled(0f, 1.25f);
        input.scrolled(0f, 0.75f);

        assertThat(input.consumeY()).isEqualTo(2.0f);
        assertThat(input.consumeY()).isZero();
    }

    @Test
    void resetClearsAccumulatedWheel() {
        ScrollInput input = new ScrollInput();
        input.scrolled(0f, 3f);

        input.reset();

        assertThat(input.consumeY()).isZero();
    }
}
