package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Property-тесты генератора с шаблонами Tiled (этап 13). Проверяются те же инварианты, что и
 * у базового генератора, плюс корректность размещения шаблонов и их дверей.
 */
class TemplatedDungeonPropertyTest {

    private static final List<RoomTemplate> TEMPLATES = RoomTemplateLoader.loadBundled();

    private final DungeonGenerator generator = new DungeonGenerator(TEMPLATES, 1.0);

    @Property(tries = 1000)
    void templatedFloors_preserveConnectivityAndPlacementRules(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 20) int depth) {
        DungeonParams params = new DungeonParams(
                64, 40, Math.min(8 + depth, 16), 4, 11);
        DungeonLevel level = generator.generate(seed, params);
        Grid grid = level.grid();

        assertThat(level.rooms()).as("seed=%s, depth=%s", seed, depth).hasSize(params.maxRooms());
        assertThat(level.templateRooms()).isNotEmpty();
        assertThat(GridPaths.countReachable(grid, level.start()))
                .as("seed=%s, depth=%s", seed, depth)
                .isEqualTo(grid.countWalkable());
        assertThat(grid.isWalkable(level.start())).isTrue();
        assertThat(grid.isWalkable(level.stairs())).isTrue();
        assertThat(level.start()).isNotEqualTo(level.stairs());
        assertThat(grid.get(level.stairs())).isEqualTo(Tile.STAIRS_DOWN);

        for (int i = 0; i < level.rooms().size(); i++) {
            Room room = level.rooms().get(i);
            assertThat(room.w()).isBetween(params.minRoomSize(), params.maxRoomSize());
            assertThat(room.h()).isBetween(params.minRoomSize(), params.maxRoomSize());
            assertThat(room.x()).isGreaterThanOrEqualTo(1);
            assertThat(room.y()).isGreaterThanOrEqualTo(1);
            assertThat(room.x() + room.w()).isLessThanOrEqualTo(params.width() - 1);
            assertThat(room.y() + room.h()).isLessThanOrEqualTo(params.height() - 1);
            for (int j = i + 1; j < level.rooms().size(); j++) {
                assertThat(room.intersects(level.rooms().get(j), 1)).isFalse();
            }
        }

        for (RoomTemplatePlacement placement : level.templateRooms()) {
            assertThat(placement.doorsWorld()).isNotEmpty();
            assertThat(placement.doorsWorld()).allMatch(grid::isWalkable);
            assertThat(placement.enemySlotsWorld()).allMatch(grid::isWalkable);
            assertThat(placement.chestSlotsWorld()).allMatch(grid::isWalkable);
        }
    }

    @Property(tries = 300)
    void sameSeedAndTemplates_giveIdenticalLevel(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 10) int depth) {
        DungeonParams params = new DungeonParams(
                64, 40, Math.min(8 + depth, 16), 4, 11);

        DungeonLevel first = generator.generate(seed, params);
        DungeonLevel second = generator.generate(seed, params);

        assertThat(second.grid()).isEqualTo(first.grid());
        assertThat(second.rooms()).isEqualTo(first.rooms());
        assertThat(second.start()).isEqualTo(first.start());
        assertThat(second.stairs()).isEqualTo(first.stairs());
        assertThat(second.templateRooms()).extracting(RoomTemplatePlacement::room)
                .containsExactlyElementsOf(first.templateRooms().stream()
                        .map(RoomTemplatePlacement::room).toList());
    }
}
