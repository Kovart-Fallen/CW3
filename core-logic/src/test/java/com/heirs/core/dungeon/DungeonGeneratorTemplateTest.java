package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DungeonGeneratorTemplateTest {

    private static final List<RoomTemplate> TEMPLATES = RoomTemplateLoader.loadBundled();

    private final DungeonGenerator templated = new DungeonGenerator(TEMPLATES, 1.0);
    private final DungeonGenerator classic = new DungeonGenerator();

    @Test
    void chanceOne_usesTemplates() {
        DungeonLevel level = templated.generate(42L, DungeonParams.forDepth(1));

        assertThat(level.templateRooms()).isNotEmpty();
        assertThat(level.rooms()).hasSize(DungeonParams.forDepth(1).maxRooms());
        assertThat(level.templateRooms()).allMatch(placement ->
                level.rooms().contains(placement.room()));
    }

    @Test
    void chanceZero_keepsClassicGeneration() {
        DungeonGenerator disabled = new DungeonGenerator(TEMPLATES, 0.0);

        DungeonLevel expected = classic.generate(42L, DungeonParams.forDepth(3));
        DungeonLevel actual = disabled.generate(42L, DungeonParams.forDepth(3));

        assertThat(actual.templateRooms()).isEmpty();
        assertThat(actual.grid()).isEqualTo(expected.grid());
        assertThat(actual.rooms()).isEqualTo(expected.rooms());
        assertThat(actual.start()).isEqualTo(expected.start());
        assertThat(actual.stairs()).isEqualTo(expected.stairs());
    }

    @Test
    void sameSeedAndParams_giveIdenticalTemplatedLevel() {
        DungeonParams params = DungeonParams.forDepth(2);

        DungeonLevel first = templated.generate(2026L, params);
        DungeonLevel second = templated.generate(2026L, params);

        assertThat(second.grid()).isEqualTo(first.grid());
        assertThat(second.rooms()).isEqualTo(first.rooms());
        assertThat(second.start()).isEqualTo(first.start());
        assertThat(second.stairs()).isEqualTo(first.stairs());
        assertThat(second.templateRooms()).extracting(RoomTemplatePlacement::template)
                .containsExactlyElementsOf(first.templateRooms().stream()
                        .map(RoomTemplatePlacement::template).toList());
        assertThat(second.templateRooms()).extracting(RoomTemplatePlacement::room)
                .containsExactlyElementsOf(first.templateRooms().stream()
                        .map(RoomTemplatePlacement::room).toList());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, 1L, 2L, 7L, 42L, 99L, 12345L, 2026L, 99991L})
    void templatedLevels_preserveGeneratorInvariants(long seed) {
        DungeonParams params = DungeonParams.forDepth(3);
        DungeonLevel level = templated.generate(seed, params);
        Grid grid = level.grid();

        assertThat(level.rooms()).hasSize(params.maxRooms());
        assertThat(grid.isWalkable(level.start())).isTrue();
        assertThat(grid.isWalkable(level.stairs())).isTrue();
        assertThat(level.start()).isNotEqualTo(level.stairs());
        assertThat(grid.get(level.stairs())).isEqualTo(Tile.STAIRS_DOWN);
        assertThat(GridPaths.countReachable(grid, level.start()))
                .as("seed=%s", seed)
                .isEqualTo(grid.countWalkable());
        assertThat(GridPaths.isReachable(grid, level.start(), level.stairs())).isTrue();

        for (int x = 0; x < grid.width(); x++) {
            assertThat(grid.get(x, 0)).isEqualTo(Tile.WALL);
            assertThat(grid.get(x, grid.height() - 1)).isEqualTo(Tile.WALL);
        }
        for (int y = 0; y < grid.height(); y++) {
            assertThat(grid.get(0, y)).isEqualTo(Tile.WALL);
            assertThat(grid.get(grid.width() - 1, y)).isEqualTo(Tile.WALL);
        }

        for (RoomTemplatePlacement placement : level.templateRooms()) {
            assertThat(placement.room().w()).isEqualTo(placement.template().width());
            assertThat(placement.room().h()).isEqualTo(placement.template().height());
            assertThat(placement.doorsWorld()).allMatch(grid::isWalkable);
            assertThat(placement.doorsWorld()).allMatch(door ->
                    isBoundary(placement.room(), door));
            assertThat(placement.enemySlotsWorld()).allMatch(grid::isWalkable);
            assertThat(placement.chestSlotsWorld()).allMatch(grid::isWalkable);
            assertThat(hasCorridorDoor(level, placement))
                    .as("seed=%s: у шаблона %s должен быть проход из двери", seed,
                            placement.template().name())
                    .isTrue();
        }
    }

    @Test
    void templateLargerThanMaxRoomSize_isNeverUsed() {
        DungeonParams params = DungeonParams.forDepth(5);

        for (long seed = 0; seed < 100; seed++) {
            DungeonLevel level = templated.generate(seed, params);
            assertThat(level.templateRooms())
                    .allMatch(placement -> placement.template().width() <= params.maxRoomSize());
            assertThat(level.templateRooms())
                    .allMatch(placement -> placement.template().height() <= params.maxRoomSize());
        }
    }

    @Test
    void elevenBySevenTemplate_isUsedWhenItFits() {
        DungeonParams params = new DungeonParams(64, 40, 6, 4, 11);

        boolean used = false;
        for (long seed = 0; seed < 200 && !used; seed++) {
            DungeonLevel level = templated.generate(seed, params);
            used = level.templateRooms().stream()
                    .anyMatch(placement -> placement.template().width() == 11);
        }

        assertThat(used).as("шаблон 11×7 должен использоваться при maxRoomSize=11").isTrue();
    }

    @Test
    void fractionalChance_eventuallyUsesTemplatesButNotAlways() {
        DungeonGenerator half = new DungeonGenerator(TEMPLATES, 0.5);
        DungeonParams params = new DungeonParams(64, 40, 2, 4, 9);

        boolean sawTemplate = false;
        boolean sawPlainOnly = false;
        for (long seed = 0; seed < 100; seed++) {
            DungeonLevel level = half.generate(seed, params);
            sawTemplate |= !level.templateRooms().isEmpty();
            sawPlainOnly |= level.templateRooms().isEmpty();
        }

        assertThat(sawTemplate).isTrue();
        assertThat(sawPlainOnly).isTrue();
    }

    @Test
    void withBundledTemplates_loadsClasspathAssets() {
        DungeonGenerator bundled = DungeonGenerator.withBundledTemplates(1.0);
        DungeonLevel level = bundled.generate(7L, DungeonParams.forDepth(1));

        assertThat(level.templateRooms()).isNotEmpty();
    }

    @Test
    void invalidTemplate_isRejectedAtConstruction() {
        RoomTemplate broken = new RoomTemplate(
                "broken", 5, 5, new boolean[5][5], List.of(), List.of(), List.of());

        assertThatThrownBy(() -> new DungeonGenerator(List.of(broken), 0.5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("door");
    }

    @Test
    void templatePattern_isPreservedInsideRooms() {
        DungeonGenerator generator = templated;

        for (long seed = 0; seed < 20; seed++) {
            DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(3));
            for (RoomTemplatePlacement placement : level.templateRooms()) {
                for (int y = 0; y < placement.template().height(); y++) {
                    for (int x = 0; x < placement.template().width(); x++) {
                        Point world = placement.world(new Point(x, y));
                        if (world.equals(level.stairs())) {
                            continue;
                        }
                        Tile expected = placement.template().isWalkable(x, y)
                                ? Tile.FLOOR : Tile.WALL;
                        assertThat(level.grid().get(world))
                                .as("seed=%s, template=%s, cell=(%s,%s)", seed,
                                        placement.template().name(), x, y)
                                .isEqualTo(expected);
                    }
                }
            }
        }
    }

    @Test
    void exactMinAndMaxRoomSize_usesTemplates() {
        DungeonParams params = new DungeonParams(10, 17, 2, 7, 7);
        DungeonLevel level = templated.generate(0L, params);

        assertThat(level.rooms()).hasSize(2);
        assertThat(level.templateRooms()).isNotEmpty();
        assertThat(level.templateRooms()).allMatch(placement ->
                placement.template().width() == 7 && placement.template().height() == 7);
    }

    @Test
    void mixedPlainAndTemplateRooms_areConnected() {
        DungeonGenerator mixed = new DungeonGenerator(TEMPLATES, 0.5);
        DungeonParams params = new DungeonParams(64, 40, 3, 4, 9);

        boolean found = false;
        for (long seed = 0; seed < 300 && !found; seed++) {
            DungeonLevel level = mixed.generate(seed, params);
            if (level.templateRooms().isEmpty()
                    || level.templateRooms().size() == level.rooms().size()) {
                continue;
            }
            found = true;
            assertThat(GridPaths.countReachable(level.grid(), level.start()))
                    .as("seed=%s", seed)
                    .isEqualTo(level.grid().countWalkable());
            assertThat(GridPaths.isReachable(level.grid(), level.start(), level.stairs()))
                    .isTrue();
            for (Room room : level.rooms()) {
                if (level.templateFor(room).isPresent()) {
                    continue;
                }
                for (int y = room.y(); y < room.y() + room.h(); y++) {
                    for (int x = room.x(); x < room.x() + room.w(); x++) {
                        assertThat(level.grid().get(x, y)).isNotEqualTo(Tile.WALL);
                    }
                }
            }
        }
        assertThat(found).as("нужен этаж со смесью обычных комнат и шаблонов").isTrue();
    }

    @Test
    void chanceOutsideZeroOne_isRejected() {
        assertThatThrownBy(() -> new DungeonGenerator(TEMPLATES, -0.01))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new DungeonGenerator(TEMPLATES, 1.01))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullTemplateList_isRejected() {
        assertThatThrownBy(() -> new DungeonGenerator(null, 0.5))
                .isInstanceOf(NullPointerException.class);
    }

    private static boolean hasCorridorDoor(DungeonLevel level, RoomTemplatePlacement placement) {
        Set<Point> otherRooms = new HashSet<>();
        for (Room room : level.rooms()) {
            if (!room.equals(placement.room())) {
                for (int y = room.y(); y < room.y() + room.h(); y++) {
                    for (int x = room.x(); x < room.x() + room.w(); x++) {
                        otherRooms.add(new Point(x, y));
                    }
                }
            }
        }
        for (Point door : placement.doorsWorld()) {
            for (Point neighbour : door.neighbors4()) {
                if (!placement.room().contains(neighbour)
                        && !otherRooms.contains(neighbour)
                        && level.grid().isWalkable(neighbour)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isBoundary(Room room, Point point) {
        return point.x() == room.x() || point.x() == room.x() + room.w() - 1
                || point.y() == room.y() || point.y() == room.y() + room.h() - 1;
    }
}
