package com.heirs.game.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DungeonFogTest {

    @Test
    void light_isBrightAtCenter_andDarkAtRadius() {
        assertThat(DungeonFog.lightAlpha(0f, 32f, 128f)).isZero();
        assertThat(DungeonFog.lightAlpha(32f, 32f, 128f)).isZero();
        assertThat(DungeonFog.lightAlpha(128f, 32f, 128f))
                .isEqualTo(DungeonFog.LIGHT_EDGE_ALPHA);
        assertThat(DungeonFog.lightAlpha(500f, 32f, 128f))
                .isEqualTo(DungeonFog.LIGHT_EDGE_ALPHA);
    }

    @Test
    void light_darkensMonotonicallyToTheEdge() {
        int previous = 0;
        for (int distance = 0; distance <= 128; distance += 8) {
            int alpha = DungeonFog.lightAlpha(distance, 32f, 128f);
            assertThat(alpha).isGreaterThanOrEqualTo(previous);
            assertThat(alpha).isLessThanOrEqualTo(DungeonFog.LIGHT_EDGE_ALPHA);
            previous = alpha;
        }
    }
}
