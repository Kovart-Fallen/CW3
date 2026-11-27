package com.heirs.core.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HubMapValidatorTest {

    private static MapObject obj(int id, String type, double x, double y, Map<String, String> props) {
        return new MapObject(id, "o" + id, type, x, y, 0, 0, props);
    }

    private static MapData map(List<MapObject> objects, boolean withCollision) {
        int[] ground = new int[9];
        int[] collision = new int[9];
        collision[0] = 2;
        Map<String, int[]> layers = withCollision
                ? Map.of("ground", ground, "collision", collision)
                : Map.of("ground", ground);
        return new MapData(3, 3, 16, 16, layers, objects);
    }

    private static List<MapObject> goodObjects() {
        List<MapObject> list = new ArrayList<>();
        list.add(obj(1, "spawn", 24, 24, Map.of()));
        list.add(obj(2, "npc", 24, 8, Map.of("npcId", "smith")));
        list.add(obj(3, "portal", 40, 40, Map.of("target", "dungeon")));
        list.add(obj(4, "shop", 40, 24, Map.of("interior", "blacksmith")));
        return list;
    }

    @Test
    void correctMap_hasNoErrors() {
        assertEquals(List.of(), HubMapValidator.validate(map(goodObjects(), true)));
    }

    @Test
    void missingCollisionLayer_isReported() {
        List<String> errors = HubMapValidator.validate(map(goodObjects(), false));
        assertTrue(errors.stream().anyMatch(e -> e.contains("collision")));
    }

    @Test
    void noSpawn_isReported() {
        List<MapObject> objs = goodObjects();
        objs.remove(0);
        assertTrue(HubMapValidator.validate(map(objs, true)).stream().anyMatch(e -> e.contains("spawn")));
    }

    @Test
    void twoSpawns_areReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(9, "spawn", 24, 24, Map.of()));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream().anyMatch(e -> e.contains("spawn")));
    }

    @Test
    void npcWithoutId_andDuplicateIds_areReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(4, "npc", 8, 40, Map.of()));
        objs.add(obj(5, "npc", 40, 8, Map.of("npcId", "smith")));
        List<String> errors = HubMapValidator.validate(map(objs, true));
        assertTrue(errors.stream().anyMatch(e -> e.contains("no property npcId")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("duplicate npcId")));
    }

    @Test
    void portalWithWrongTarget_isReported() {
        List<MapObject> objs = goodObjects();
        objs.set(2, obj(3, "portal", 40, 40, Map.of("target", "nowhere")));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream().anyMatch(e -> e.contains("target=dungeon")));
    }

    @Test
    void shopWithoutInterior_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(5, "shop", 40, 8, Map.of()));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream()
                .anyMatch(e -> e.contains("shop id=5 has no property interior")));
    }

    @Test
    void duplicateShopInterior_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(5, "shop", 40, 8, Map.of("interior", "blacksmith")));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream()
                .anyMatch(e -> e.contains("duplicate shop interior 'blacksmith'")));
    }

    @Test
    void twoShopTriggersOnSameCell_areReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(5, "shop", 40, 24, Map.of("interior", "alchemist")));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream()
                .anyMatch(e -> e.contains("two shop triggers on cell")));
    }

    @Test
    void shopTriggerOnSolidTile_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(5, "shop", 8, 8, Map.of("interior", "alchemist")));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream()
                .anyMatch(e -> e.contains("shop id=5 trigger is placed on a solid tile")));
    }

    @Test
    void objectOutsideMap_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(obj(7, "npc", 500, 8, Map.of("npcId", "far")));
        assertTrue(HubMapValidator.validate(map(objs, true)).stream().anyMatch(e -> e.contains("outside")));
    }

    @Test
    void spawnOnSolidTile_isReported() {
        List<MapObject> objs = goodObjects();
        objs.set(0, obj(1, "spawn", 8, 8, Map.of()));       // клетка (0,0) — стена
        assertTrue(HubMapValidator.validate(map(objs, true)).stream().anyMatch(e -> e.contains("solid")));
    }

    @Test
    void zoneWithoutNameOrArea_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(new MapObject(8, "unnamed", "zone", 0, 0, 48, 48, Map.of()));
        objs.add(new MapObject(9, "empty", "zone", 16, 16, 0, 16, Map.of("name", "Пустая")));
        List<String> errors = HubMapValidator.validate(map(objs, true));

        assertTrue(errors.stream().anyMatch(e -> e.contains("zone id=8 has no property name")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("zone id=9 has empty area")));
    }

    @Test
    void zoneOutsideMap_isReported() {
        List<MapObject> objs = goodObjects();
        objs.add(new MapObject(8, "far", "zone", 32, 32, 32, 32, Map.of("name", "Дальняя")));

        assertTrue(HubMapValidator.validate(map(objs, true)).stream()
                .anyMatch(e -> e.contains("zone id=8") && e.contains("outside")));
    }
}
