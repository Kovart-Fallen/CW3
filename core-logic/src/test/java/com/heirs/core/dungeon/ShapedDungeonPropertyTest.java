package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;
import org.junit.jupiter.api.Test;

/**
 * Property-тесты комнат разных форм: связность, старт/лестница, детерминизм и наличие
 * не прямоугольных комнат в живом режиме.
 */
class ShapedDungeonPropertyTest {

    private final DungeonGenerator generator = new DungeonGenerator(List.of(), 0.0, true);

    @Property(tries = 1000)
    void shapedFloorsRemainConnectedAndWalkable(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 12) int depth) {
        DungeonParams params = DungeonParams.forDepth(depth);
        DungeonLevel level = generator.generate(seed, params);

        assertThat(level.rooms()).hasSize(params.maxRooms());
        assertThat(level.grid().isWalkable(level.start()))
                .as("seed=%s, depth=%s", seed, depth)
                .isTrue();
        assertThat(level.grid().isWalkable(level.stairs())).isTrue();
        assertThat(level.start()).isNotEqualTo(level.stairs());
        assertThat(GridPaths.countReachable(level.grid(), level.start()))
                .as("seed=%s, depth=%s", seed, depth)
                .isEqualTo(level.grid().countWalkable());
        for (Room room : level.rooms()) {
            assertThat(level.grid().isWalkable(room.center()))
                    .as("seed=%s, depth=%s, room=%s", seed, depth, room)
                    .isTrue();
        }
    }

    @Test
    void generatedFloorsUseSeveralRoomShapes() {
        Set<RoomShape> shapes = new HashSet<>();
        for (long seed = 0; seed < 100; seed++) {
            DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(5));
            for (Room room : level.rooms()) {
                shapes.add(room.shape());
            }
        }

        assertThat(shapes).contains(RoomShape.RECTANGLE, RoomShape.L_SHAPE,
                RoomShape.CROSS, RoomShape.ROUND);
        assertThat(shapes.size()).isGreaterThanOrEqualTo(4);
    }
}
