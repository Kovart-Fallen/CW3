package com.heirs.game.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Tile;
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

    @Test
    void lineOfSight_blocksWalls_andAllowsWallTarget() {
        Grid grid = new Grid(5, 5);
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
        DungeonFog fog = new DungeonFog(5, 5);
        float heroX = 8f;
        float heroY = 72f;
        float targetX = 72f;
        float targetY = 72f;

        assertThat(fog.lineOfSight(grid, heroX, heroY, targetX, targetY)).isTrue();

        grid.set(2, 0, Tile.WALL);
        assertThat(fog.lineOfSight(grid, heroX, heroY, targetX, targetY)).isFalse();

        grid.set(2, 0, Tile.FLOOR);
        grid.set(4, 0, Tile.WALL);
        assertThat(fog.lineOfSight(grid, heroX, heroY, targetX, targetY)).isTrue();
    }
}
