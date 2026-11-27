package com.heirs.core.map;

import com.heirs.core.dungeon.Point;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Проверка карты хаба по контракту из ТЗ (раздел 7.1). Возвращает список понятных сообщений об
 * ошибках; пустой список — карта корректна.
 */
public final class HubMapValidator {

    public static final String LAYER_GROUND = "ground";
    public static final String LAYER_COLLISION = "collision";
    public static final String TYPE_SPAWN = "spawn";
    public static final String TYPE_NPC = "npc";
    public static final String TYPE_PORTAL = "portal";
    public static final String TYPE_ZONE = "zone";
    public static final String TYPE_SHOP = "shop";
    public static final String PROP_NPC_ID = "npcId";
    public static final String PROP_TARGET = "target";
    public static final String PROP_NAME = "name";
    public static final String PROP_INTERIOR = "interior";

    private HubMapValidator() {
    }

    public static List<String> validate(MapData map) {
        List<String> errors = new ArrayList<>();

        if (!map.hasLayer(LAYER_GROUND)) {
            errors.add("missing tile layer '" + LAYER_GROUND + "'");
        }
        if (!map.hasLayer(LAYER_COLLISION)) {
            errors.add("missing tile layer '" + LAYER_COLLISION + "'");
        }

        List<MapObject> spawns = map.objectsOfType(TYPE_SPAWN);
        if (spawns.size() != 1) {
            errors.add("expected exactly one object of class 'spawn', found " + spawns.size());
        }

        List<MapObject> portals = map.objectsOfType(TYPE_PORTAL);
        if (portals.isEmpty()) {
            errors.add("expected at least one object of class 'portal'");
        }
        for (MapObject p : portals) {
            if (!"dungeon".equals(p.property(PROP_TARGET))) {
                errors.add("portal id=" + p.id() + " must have property target=dungeon");
            }
        }

        Set<String> npcIds = new HashSet<>();
        for (MapObject npc : map.objectsOfType(TYPE_NPC)) {
            String id = npc.property(PROP_NPC_ID);
            if (id == null || id.isBlank()) {
                errors.add("npc id=" + npc.id() + " has no property npcId");
            } else if (!npcIds.add(id)) {
                errors.add("duplicate npcId '" + id + "'");
            }
        }

        Set<String> interiors = new HashSet<>();
        Set<Point> shopCells = new HashSet<>();
        for (MapObject shop : map.objectsOfType(TYPE_SHOP)) {
            String interior = shop.property(PROP_INTERIOR);
            if (interior == null || interior.isBlank()) {
                errors.add("shop id=" + shop.id() + " has no property interior");
            } else if (!interiors.add(interior)) {
                errors.add("duplicate shop interior '" + interior + "'");
            }
            Point cell = new Point(map.tileX(shop), map.tileY(shop));
            if (!shopCells.add(cell)) {
                errors.add("two shop triggers on cell " + cell);
            }
            if (map.isSolid(cell.x(), cell.y())) {
                errors.add("shop id=" + shop.id() + " trigger is placed on a solid tile");
            }
        }

        for (MapObject o : map.objects()) {
            int tx = map.tileX(o);
            int ty = map.tileY(o);
            if (tx < 0 || ty < 0 || tx >= map.width() || ty >= map.height()) {
                errors.add("object id=" + o.id() + " is outside the map");
            }
        }

        for (MapObject zone : map.objectsOfType(TYPE_ZONE)) {
            String name = zone.property(PROP_NAME);
            if (name == null || name.isBlank()) {
                errors.add("zone id=" + zone.id() + " has no property name");
            }
            int width = (int) Math.ceil(zone.width() / map.tileWidth());
            int height = (int) Math.ceil(zone.height() / map.tileHeight());
            if (width <= 0 || height <= 0) {
                errors.add("zone id=" + zone.id() + " has empty area");
            } else if (map.tileX(zone) < 0 || map.tileY(zone) < 0
                    || map.tileX(zone) + width > map.width()
                    || map.tileY(zone) + height > map.height()) {
                errors.add("zone id=" + zone.id() + " is outside the map");
            }
        }

        for (MapObject s : spawns) {
            if (map.isSolid(map.tileX(s), map.tileY(s))) {
                errors.add("spawn point is placed on a solid tile");
            }
        }
        return errors;
    }
}
