package com.heirs.core.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class RunSummaryTest {

    @Test
    void storesAllSummaryFields() {
        RunSummary summary = new RunSummary(4, 7, 125, 90, 125, 500);

        assertThat(summary.depth()).isEqualTo(4);
        assertThat(summary.kills()).isEqualTo(7);
        assertThat(summary.gold()).isEqualTo(125);
        assertThat(summary.xp()).isEqualTo(90);
        assertThat(summary.inheritedGold()).isEqualTo(125);
        assertThat(summary.treasury()).isEqualTo(500);
    }

    @Test
    void rejectsInvalidValues() {
        assertThatThrownBy(() -> new RunSummary(0, 0, 0, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RunSummary(1, -1, 0, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RunSummary(1, 0, -1, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RunSummary(1, 0, 0, -1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RunSummary(1, 0, 0, 0, -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RunSummary(1, 0, 0, 0, 0, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
