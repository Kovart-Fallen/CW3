package com.heirs.game.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FreeMovementTest {

    private static MapData map(int width, int height, int[] collision) {
        return new MapData(
                width, height, 16, 16,
                Map.of("ground", new int[width * height], "collision", collision),
                List.of());
    }

    @Test
    void startsAtCellCenter_andMovesAnyDistance() {
        FreeMovement movement = new FreeMovement(map(10, 10, new int[100]), Set.of(), new Point(1, 1));

        assertThat(movement.x()).isEqualTo(1.5f);
        assertThat(movement.y()).isEqualTo(1.5f);
        movement.move(1f, 0f, 1.25f);

        assertThat(movement.x()).isCloseTo(2.75f, within(1e-4f));
        assertThat(movement.y()).isCloseTo(1.5f, within(1e-4f));
        assertThat(movement.cell()).isEqualTo(new Point(2, 1));
    }

    @Test
    void wallStopsAtBodyRadius() {
        int[] collision = new int[100];
        collision[1 * 10 + 2] = 1;
        FreeMovement movement = new FreeMovement(map(10, 10, collision), Set.of(), new Point(1, 1));

        movement.move(1f, 0f, 5f);

        assertThat(movement.x()).isLessThanOrEqualTo(2f - FreeMovement.RADIUS + 1e-4f);
        assertThat(movement.cell()).isEqualTo(new Point(1, 1));
    }

    @Test
    void npcCellBlocksMovement() {
        FreeMovement movement = new FreeMovement(
                map(10, 10, new int[100]), Set.of(new Point(2, 1)), new Point(1, 1));

        movement.move(1f, 0f, 5f);

        assertThat(movement.x()).isLessThan(2f);
        assertThat(movement.cell()).isEqualTo(new Point(1, 1));
    }

    @Test
    void diagonalMovement_slidesAlongWall() {
        int[] collision = new int[100];
        for (int y = 0; y < 10; y++) {
            collision[y * 10 + 2] = 1;
        }
        FreeMovement movement = new FreeMovement(map(10, 10, collision), Set.of(), new Point(1, 1));

        movement.move(1f, -1f, 1f);

        assertThat(movement.x()).isLessThan(2f);
        assertThat(movement.y()).isLessThan(1.5f);
        assertThat(movement.cell().y()).isEqualTo(0);
    }

    @Test
    void blockedStart_isRejected() {
        int[] collision = new int[100];
        collision[1 * 10 + 1] = 1;

        assertThatThrownBy(() -> new FreeMovement(
                map(10, 10, collision), Set.of(), new Point(1, 1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void zeroDistanceAndZeroDirection_doNothing() {
        FreeMovement movement = new FreeMovement(map(5, 5, new int[25]), Set.of(), new Point(2, 2));

        movement.move(1f, 0f, 0f);
        movement.move(0f, 0f, 1f);

        assertThat(movement.x()).isEqualTo(2.5f);
        assertThat(movement.y()).isEqualTo(2.5f);
    }
}
