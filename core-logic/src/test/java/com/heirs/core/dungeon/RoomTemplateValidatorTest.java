package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoomTemplateValidatorTest {

    @Test
    void validTemplate_passes() {
        assertThatCode(() -> RoomTemplateValidator.validate(template(), 5))
                .doesNotThrowAnyException();
    }

    @Test
    void templateSizeEqualToMax_passes() {
        assertThatCode(() -> RoomTemplateValidator.validate(template(), 5))
                .as("размер ровно maxRoomSize допустим")
                .doesNotThrowAnyException();
    }

    @Test
    void nonPositiveMaxRoomSize_isRejected() {
        assertThatThrownBy(() -> RoomTemplateValidator.validate(template(), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxRoomSize");
        assertThatThrownBy(() -> RoomTemplateValidator.validate(null, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("null");
    }

    @Test
    void templateLargerThanMax_isRejected() {
        assertThatThrownBy(() -> RoomTemplateValidator.validate(template(), 4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxRoomSize");
    }

    @Test
    void templateWithoutDoors_isRejected() {
        RoomTemplate template = new RoomTemplate(
                "no-doors", 5, 5, openRoom(), List.of(), List.of(), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("door");
    }

    @Test
    void doorInsideRoom_isRejected() {
        RoomTemplate template = new RoomTemplate(
                "inner-door", 5, 5, openRoom(), List.of(new Point(2, 2)), List.of(), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("boundary");
    }

    @Test
    void doorOnWall_isRejected() {
        boolean[][] walkable = openRoom();
        walkable[0][0] = false;
        RoomTemplate template = new RoomTemplate(
                "wall-door", 5, 5, walkable, List.of(new Point(0, 0)), List.of(), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("walkable");
    }

    @Test
    void disconnectedFloor_isRejected() {
        boolean[][] walkable = openRoom();
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x < 5; x++) {
                walkable[y][x] = false;
            }
        }
        walkable[2][0] = true;   // дверь
        walkable[2][2] = true;   // изолированная клетка
        RoomTemplate template = new RoomTemplate(
                "disconnected", 5, 5, walkable,
                List.of(new Point(0, 2)), List.of(), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("connected");
    }

    @Test
    void enemySlotOnWall_isRejected() {
        boolean[][] walkable = openRoom();
        walkable[0][0] = false;
        RoomTemplate template = new RoomTemplate(
                "bad-slot", 5, 5, walkable, List.of(new Point(0, 2)),
                List.of(new Point(0, 0)), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("enemy_slot");
    }

    @Test
    void chestSlotOnWall_isRejected() {
        boolean[][] walkable = openRoom();
        walkable[0][0] = false;
        RoomTemplate template = new RoomTemplate(
                "bad-chest", 5, 5, walkable, List.of(new Point(0, 2)),
                List.of(), List.of(new Point(0, 0)));

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chest");
    }

    @Test
    void duplicateDoor_isRejected() {
        RoomTemplate template = new RoomTemplate(
                "duplicate", 5, 5, openRoom(),
                List.of(new Point(0, 2), new Point(0, 2)), List.of(), List.of());

        assertThatThrownBy(() -> RoomTemplateValidator.validate(template, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("duplicate");
    }

    private static RoomTemplate template() {
        return new RoomTemplate(
                "valid", 5, 5, openRoom(), List.of(new Point(0, 2)),
                List.of(new Point(2, 2)), List.of(new Point(3, 2)));
    }

    /** 5×5, вся комната проходима; это допустимо для шаблона без внутренних стен. */
    private static boolean[][] openRoom() {
        boolean[][] walkable = new boolean[5][5];
        for (boolean[] row : walkable) {
            java.util.Arrays.fill(row, true);
        }
        return walkable;
    }
}
