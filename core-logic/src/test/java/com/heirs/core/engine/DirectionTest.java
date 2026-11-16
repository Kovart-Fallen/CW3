package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DirectionTest {

    @ParameterizedTest
    @CsvSource({
        "NORTH, 0, -1, N",
        "EAST, 1, 0, E",
        "SOUTH, 0, 1, S",
        "WEST, -1, 0, W"
    })
    void deltaAndCode_matchDirection(String name, int dx, int dy, String code) {
        Direction direction = Direction.valueOf(name);

        assertThat(direction.dx()).isEqualTo(dx);
        assertThat(direction.dy()).isEqualTo(dy);
        assertThat(direction.code()).isEqualTo(code);
        assertThat(direction.apply(new Point(5, 5))).isEqualTo(new Point(5 + dx, 5 + dy));
    }

    @Test
    void order_isUpRightDownLeft_forDeterministicAi() {
        assertThat(Arrays.asList(Direction.values()))
                .containsExactly(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    }

    @Test
    void fromCode_isCaseInsensitive_andRejectsUnknown() {
        assertThat(Direction.fromCode("N")).isEqualTo(Direction.NORTH);
        assertThat(Direction.fromCode("e")).isEqualTo(Direction.EAST);

        assertThatThrownBy(() -> Direction.fromCode("X"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> Direction.fromCode(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
