package com.heirs.core.hub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.Direction;
import com.heirs.core.map.MapData;
import com.heirs.core.map.MapObject;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HubWorldTest {

    private static MapObject object(int id, String type, int tileX, int tileY, Map<String, String> props) {
        return new MapObject(id, "o" + id, type, tileX * 16 + 8, tileY * 16 + 8, 0, 0, props);
    }

    private static MapData map(int width, int height, int[] collision, List<MapObject> objects) {
        int[] ground = new int[width * height];
        return new MapData(width, height, 16, 16, Map.of("ground", ground, "collision", collision), objects);
    }

    private static MapData simpleMap(int[] collision) {
        return map(5, 5, collision, List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "npc", 3, 1, Map.of("npcId", "blacksmith")),
                object(3, "portal", 1, 3, Map.of("target", "dungeon")),
                object(4, "shop", 3, 3, Map.of("interior", "blacksmith"))));
    }

    @Test
    void startsAtSpawn_andCollectsNpcsAndPortal() {
        HubWorld hub = new HubWorld(simpleMap(new int[25]));

        assertThat(hub.spawn()).isEqualTo(new Point(1, 1));
        assertThat(hub.heroPosition()).isEqualTo(new Point(1, 1));
        assertThat(hub.npcs()).containsEntry(new Point(3, 1), "blacksmith");
        assertThat(hub.portalPosition()).isEqualTo(new Point(1, 3));
        assertThat(hub.portalDestination()).isEqualTo("dungeon");
        assertThat(hub.portalTarget()).isEmpty();
        assertThat(hub.shops()).containsEntry(new Point(3, 3), "blacksmith");
        assertThat(hub.shopAt(new Point(3, 3))).contains("blacksmith");
        assertThat(hub.shopAt(new Point(2, 3))).isEmpty();
        assertThat(hub.shopNearby(new Point(3, 3))).contains("blacksmith");
        assertThat(hub.shopNearby(new Point(2, 3))).contains("blacksmith");
        assertThat(hub.shopNearby(new Point(0, 0))).isEmpty();
    }

    @Test
    void twoShopTriggersOnSameCell_areRejected() {
        MapData map = map(5, 5, new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "portal", 1, 3, Map.of("target", "dungeon")),
                object(3, "shop", 3, 3, Map.of("interior", "blacksmith")),
                object(4, "shop", 3, 3, Map.of("interior", "alchemist"))));

        assertThatThrownBy(() -> new HubWorld(map))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("two shop triggers");
    }

    @Test
    void movesInFourDirections_butNotThroughWallsOrNpcs() {
        int[] collision = new int[25];
        collision[0 * 5 + 2] = 1;                       // (2,0) стена
        HubWorld hub = new HubWorld(simpleMap(collision));

        assertThat(hub.move(Direction.NORTH)).isTrue();
        assertThat(hub.heroPosition()).isEqualTo(new Point(1, 0));
        assertThat(hub.move(Direction.NORTH)).isFalse(); // за картой
        assertThat(hub.move(Direction.EAST)).isFalse();  // стена (2,0)
        assertThat(hub.move(Direction.SOUTH)).isTrue();
        assertThat(hub.move(Direction.SOUTH)).isTrue();
        assertThat(hub.heroPosition()).isEqualTo(new Point(1, 2));
        assertThat(hub.move(Direction.EAST)).isTrue();
        assertThat(hub.move(Direction.EAST)).isTrue();
        assertThat(hub.move(Direction.NORTH)).isFalse(); // NPC (3,1)
        assertThat(hub.heroPosition()).isEqualTo(new Point(3, 2));
    }

    @Test
    void npcNearby_returnsFirstNeighbourInOrder_upRightDownLeft() {
        int[] collision = new int[25];
        List<MapObject> objects = List.of(
                object(1, "spawn", 2, 2, Map.of()),
                object(2, "npc", 2, 1, Map.of("npcId", "north")),
                object(3, "npc", 3, 2, Map.of("npcId", "east")),
                object(4, "portal", 0, 4, Map.of("target", "dungeon")));
        HubWorld hub = new HubWorld(map(5, 5, collision, objects));

        assertThat(hub.npcNearby()).contains("north");
        assertThat(hub.npcAt(new Point(3, 2))).contains("east");
    }

    @Test
    void portalTarget_appearsOnlyOnPortalCell() {
        HubWorld hub = new HubWorld(simpleMap(new int[25]));

        assertThat(hub.portalTargetAt(new Point(1, 3))).contains("dungeon");
        assertThat(hub.portalTargetAt(new Point(1, 2))).isEmpty();
        assertThat(hub.portalTarget()).isEmpty();

        assertThat(hub.move(Direction.SOUTH)).isTrue();
        assertThat(hub.move(Direction.SOUTH)).isTrue();
        assertThat(hub.heroPosition()).isEqualTo(new Point(1, 3));
        assertThat(hub.portalTarget()).contains("dungeon");
    }

    @Test
    void invalidMap_isRejectedWithValidatorErrors() {
        MapData noSpawn = map(5, 5, new int[25], List.of(
                object(1, "portal", 1, 1, Map.of("target", "dungeon"))));

        assertThatThrownBy(() -> new HubWorld(noSpawn))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("spawn");
    }

    @Test
    void twoNpcsOnSameCell_areRejected() {
        MapData duplicate = map(5, 5, new int[25], List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "npc", 3, 1, Map.of("npcId", "a")),
                object(3, "npc", 3, 1, Map.of("npcId", "b")),
                object(4, "portal", 1, 3, Map.of("target", "dungeon"))));

        assertThatThrownBy(() -> new HubWorld(duplicate))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("two NPCs");
    }

    @Test
    void zones_areParsed_andSmallestZoneWins() {
        List<MapObject> objects = List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "portal", 4, 4, Map.of("target", "dungeon")),
                new MapObject(3, "hall", "zone", 0, 0, 64, 64, Map.of("name", "Hall")),
                new MapObject(4, "forge", "zone", 0, 0, 32, 32, Map.of("name", "Forge")));
        HubWorld hub = new HubWorld(map(5, 5, new int[25], objects));

        assertThat(hub.zones()).hasSize(2);
        assertThat(hub.zoneAt(new Point(0, 0))).map(HubZone::name).contains("Forge");
        assertThat(hub.zoneAt(new Point(1, 1))).map(HubZone::name).contains("Forge");
        assertThat(hub.zoneAt(new Point(2, 0))).map(HubZone::name).contains("Hall");
        assertThat(hub.zoneAt(new Point(0, 2))).map(HubZone::name).contains("Hall");
        assertThat(hub.zoneAt(new Point(3, 3))).map(HubZone::name).contains("Hall");
        assertThat(hub.zoneAt(new Point(4, 4))).isEmpty();
    }

    @Test
    void zoneWithoutName_isRejected() {
        List<MapObject> objects = List.of(
                object(1, "spawn", 1, 1, Map.of()),
                object(2, "portal", 4, 4, Map.of("target", "dungeon")),
                new MapObject(3, "zone", "zone", 0, 0, 32, 32, Map.of()));

        assertThatThrownBy(() -> new HubWorld(map(5, 5, new int[25], objects)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
    }

    @Test
    void invalidArguments_areRejected() {
        HubWorld hub = new HubWorld(simpleMap(new int[25]));

        assertThatThrownBy(() -> hub.move(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> hub.npcAt(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> hub.zoneAt(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new HubWorld(null)).isInstanceOf(NullPointerException.class);
    }
}
