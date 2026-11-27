package com.heirs.core.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import com.heirs.core.map.MapObject;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class InteriorMapTest {

    private static MapObject object(int id, String type, int tileX, int tileY,
                                    Map<String, String> props) {
        return new MapObject(id, type, type,
                tileX * 16 + 8, tileY * 16 + 8, 0, 0, props);
    }

    private static MapData map(int width, int height, int[] collision, List<MapObject> objects) {
        return new MapData(width, height, 16, 16,
                Map.of("ground", new int[width * height], "collision", collision), objects);
    }

    private static MapData simpleMap(int[] collision, List<MapObject> objects) {
        return map(5, 5, collision, objects);
    }

    private static List<MapObject> markers() {
        return List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of("npcId", "blacksmith")));
    }

    @Test
    void validMap_collectsSpawnExitNpcAndProps() {
        List<MapObject> objects = List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of("npcId", "blacksmith")),
                object(4, "prop", 3, 3, Map.of("kind", "anvil")));
        InteriorMap interior = new InteriorMap(simpleMap(new int[25], objects));

        assertThat(InteriorMap.validate(simpleMap(new int[25], objects))).isEmpty();
        assertThat(interior.spawn()).isEqualTo(new Point(1, 1));
        assertThat(interior.exit()).isEqualTo(new Point(3, 1));
        assertThat(interior.npcCell()).isEqualTo(new Point(1, 3));
        assertThat(interior.npcId()).isEqualTo("blacksmith");
        assertThat(interior.props()).extracting(prop -> prop.property("kind"))
                .containsExactly("anvil");
        assertThat(interior.isExit(new Point(3, 1))).isTrue();
        assertThat(interior.isExit(new Point(2, 1))).isFalse();
    }

    @Test
    void missingLayers_areReported() {
        MapData map = new MapData(5, 5, 16, 16, Map.of(), markers());
        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("ground"))
                .anyMatch(error -> error.contains("collision"));
    }

    @Test
    void requiresExactlyOneSpawnExitAndNpc() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "spawn", 2, 1, Map.of()),
                object(3, "exit", 3, 1, Map.of()),
                object(4, "exit", 3, 2, Map.of()),
                object(5, "prop", 2, 2, Map.of("kind", "counter"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("exactly one object of class 'spawn'"))
                .anyMatch(error -> error.contains("exactly one object of class 'exit'"))
                .anyMatch(error -> error.contains("exactly one object of class 'npc'"));
    }

    @Test
    void rejectsNpcWithoutIdAndPropWithoutKind() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of()),
                object(4, "prop", 3, 3, Map.of())));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("has no property npcId"))
                .anyMatch(error -> error.contains("has no property kind"));
    }

    @Test
    void rejectsSolidSpawnAndExit() {
        int[] collision = new int[25];
        collision[1 * 5 + 1] = 1;
        collision[1 * 5 + 3] = 1;

        assertThat(InteriorMap.validate(simpleMap(collision, markers())))
                .anyMatch(error -> error.contains("spawn point is placed on a solid tile"))
                .anyMatch(error -> error.contains("exit point is placed on a solid tile"));
    }

    @Test
    void rejectsSpawnOnNpc() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 1, Map.of("npcId", "keeper"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("spawn and npc are on the same cell"));
    }

    @Test
    void rejectsSpawnBlockedByProp() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of("npcId", "keeper")),
                object(4, "prop", 1, 1, Map.of("kind", "counter"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("spawn point is blocked by a prop"));
    }

    @Test
    void rejectsUnreachableExit() {
        int[] collision = new int[25];
        for (int y = 0; y < 5; y++) {
            collision[y * 5 + 2] = 1;
        }

        assertThat(InteriorMap.validate(simpleMap(collision, markers())))
                .anyMatch(error -> error.contains("exit (3,1) is unreachable"));
    }

    @Test
    void rejectsNpcWithoutWalkableNeighbour() {
        int[] collision = new int[25];
        collision[2 * 5 + 1] = 1;
        collision[2 * 5 + 3] = 1;
        collision[1 * 5 + 2] = 1;
        collision[3 * 5 + 2] = 1;
        MapData map = simpleMap(collision, List.of(
                object(1, "spawn", 0, 0, Map.of()),
                object(2, "exit", 4, 4, Map.of()),
                object(3, "npc", 2, 2, Map.of("npcId", "alchemist"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("npc (2,2) cannot be approached"));
    }

    @Test
    void rejectsTwoPropsOnSameCell_andOutsideObject() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 3, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of("npcId", "blacksmith")),
                object(4, "prop", 3, 3, Map.of("kind", "anvil")),
                object(5, "prop", 3, 3, Map.of("kind", "counter")),
                object(6, "prop", 9, 9, Map.of("kind", "cabinet"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("two props on cell (3,3)"))
                .anyMatch(error -> error.contains("object id=6 is outside the map"));
    }

    @Test
    void rejectsSpawnAndExitOnSameCell() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "exit", 1, 1, Map.of()),
                object(3, "npc", 1, 3, Map.of("npcId", "blacksmith"))));

        assertThat(InteriorMap.validate(map))
                .anyMatch(error -> error.contains("spawn and exit are on the same cell"));
    }

    @Test
    void invalidMap_throwsWithAllMessages() {
        MapData map = simpleMap(new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "npc", 1, 3, Map.of())));

        assertThatThrownBy(() -> new InteriorMap(map))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid interior map")
                .hasMessageContaining("exit")
                .hasMessageContaining("npcId");
    }
}
