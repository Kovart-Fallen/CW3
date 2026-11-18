package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoomTemplateTest {

    @Test
    void constructorCopiesWalkableMatrix() {
        boolean[][] source = new boolean[3][3];
        for (boolean[] row : source) {
            java.util.Arrays.fill(row, true);
        }
        RoomTemplate template = new RoomTemplate(
                "copy", 3, 3, source, List.of(new Point(0, 1)), List.of(), List.of());

        source[0][0] = false;

        assertThat(template.isWalkable(0, 0)).isTrue();
        assertThat(template.isWalkable(new Point(2, 2))).isTrue();
        assertThat(template.isWalkable(-1, 0)).isFalse();
        assertThat(template.isWalkable(3, 0)).isFalse();
    }

    @Test
    void boundaryDetection_handlesEdgesInsideAndOutside() {
        RoomTemplate template = new RoomTemplate(
                "boundary", 3, 3, open(3, 3),
                List.of(new Point(0, 1)), List.of(), List.of());

        assertThat(template.isBoundary(new Point(0, 0))).isTrue();
        assertThat(template.isBoundary(new Point(2, 0))).isTrue();
        assertThat(template.isBoundary(new Point(0, 2))).isTrue();
        assertThat(template.isBoundary(new Point(2, 2))).isTrue();
        assertThat(template.isBoundary(new Point(1, 0))).isTrue();
        assertThat(template.isBoundary(new Point(1, 1))).isFalse();
        assertThat(template.isBoundary(new Point(-1, 0))).isFalse();
        assertThat(template.isBoundary(new Point(3, 0))).isFalse();
    }

    @Test
    void zeroOrNegativeSize_isRejected() {
        assertThatThrownBy(() -> new RoomTemplate(
                "zero", 0, 3, new boolean[3][0], List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
        assertThatThrownBy(() -> new RoomTemplate(
                "negative", 3, -1, new boolean[0][3], List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("positive");
    }

    @Test
    void wrongRowCountOrWidth_isRejected() {
        assertThatThrownBy(() -> new RoomTemplate(
                "rows", 3, 3, new boolean[2][3], List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("rows");
        assertThatThrownBy(() -> new RoomTemplate(
                "width", 3, 2, new boolean[][] {{true, true, true}, {true, true}},
                List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("columns");
    }

    @Test
    void blankNameAndNullLists_areRejected() {
        assertThatThrownBy(() -> new RoomTemplate(
                " ", 3, 3, open(3, 3), List.of(), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
        assertThatThrownBy(() -> new RoomTemplate(
                "null", 3, 3, open(3, 3), null, List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
    }

    private static boolean[][] open(int width, int height) {
        boolean[][] walkable = new boolean[height][width];
        for (boolean[] row : walkable) {
            java.util.Arrays.fill(row, true);
        }
        return walkable;
    }
}
