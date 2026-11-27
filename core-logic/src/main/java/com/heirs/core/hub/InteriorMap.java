package com.heirs.core.hub;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import com.heirs.core.map.MapObject;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Интерьер лавки из Tiled: точка появления героя, дверь-выход, NPC и предметы обстановки.
 *
 * <p>Карта обязана содержать слои {@code ground}/{@code collision}, ровно один объект каждого
 * типа {@code spawn}, {@code exit}, {@code npc} и любое число объектов {@code prop}. Выход должен
 * быть достижим от появления, а к NPC должна подходить хотя бы одна проходимая клетка. Ошибки
 * возвращаются списком понятных сообщений, чтобы экран показал их без падения.
 */
public final class InteriorMap {

    public static final String LAYER_GROUND = "ground";
    public static final String LAYER_COLLISION = "collision";
    public static final String TYPE_SPAWN = "spawn";
    public static final String TYPE_EXIT = "exit";
    public static final String TYPE_NPC = "npc";
    public static final String TYPE_PROP = "prop";
    public static final String PROP_NPC_ID = "npcId";
    public static final String PROP_KIND = "kind";

    private final MapData map;
    private final Point spawn;
    private final Point exit;
    private final Point npcCell;
    private final String npcId;
    private final List<MapObject> props;

    public InteriorMap(MapData map) {
        this.map = Objects.requireNonNull(map, "map");
        List<String> errors = validate(map);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(
                    "invalid interior map: " + String.join("; ", errors));
        }
        spawn = cell(map.objectsOfType(TYPE_SPAWN).get(0));
        exit = cell(map.objectsOfType(TYPE_EXIT).get(0));
        MapObject npc = map.objectsOfType(TYPE_NPC).get(0);
        npcCell = cell(npc);
        npcId = npc.property(PROP_NPC_ID);
        props = List.copyOf(map.objectsOfType(TYPE_PROP));
    }

    /** Проверка карты интерьера; пустой список — карта корректна. */
    public static List<String> validate(MapData map) {
        Objects.requireNonNull(map, "map");
        List<String> errors = new ArrayList<>();

        if (!map.hasLayer(LAYER_GROUND)) {
            errors.add("missing tile layer '" + LAYER_GROUND + "'");
        }
        if (!map.hasLayer(LAYER_COLLISION)) {
            errors.add("missing tile layer '" + LAYER_COLLISION + "'");
        }

        List<MapObject> spawns = map.objectsOfType(TYPE_SPAWN);
        List<MapObject> exits = map.objectsOfType(TYPE_EXIT);
        List<MapObject> npcs = map.objectsOfType(TYPE_NPC);
        if (spawns.size() != 1) {
            errors.add("expected exactly one object of class 'spawn', found " + spawns.size());
        }
        if (exits.size() != 1) {
            errors.add("expected exactly one object of class 'exit', found " + exits.size());
        }
        if (npcs.size() != 1) {
            errors.add("expected exactly one object of class 'npc', found " + npcs.size());
        }

        for (MapObject o : map.objects()) {
            if (outside(map, o)) {
                errors.add("object id=" + o.id() + " is outside the map");
            }
        }

        String npcId = npcs.size() == 1 ? npcs.get(0).property(PROP_NPC_ID) : null;
        if (npcs.size() == 1 && (npcId == null || npcId.isBlank())) {
            errors.add("npc id=" + npcs.get(0).id() + " has no property npcId");
        }

        Map<Point, MapObject> propCells = new LinkedHashMap<>();
        for (MapObject prop : map.objectsOfType(TYPE_PROP)) {
            String kind = prop.property(PROP_KIND);
            if (kind == null || kind.isBlank()) {
                errors.add("prop id=" + prop.id() + " has no property kind");
            }
            if (!outside(map, prop)) {
                Point cell = cell(map, prop);
                if (propCells.putIfAbsent(cell, prop) != null) {
                    errors.add("two props on cell " + at(cell)
                            + " (ids " + propCells.get(cell).id() + ", " + prop.id() + ")");
                }
            }
        }

        Point spawn = spawns.size() == 1 && !outside(map, spawns.get(0))
                ? cell(map, spawns.get(0)) : null;
        Point exit = exits.size() == 1 && !outside(map, exits.get(0))
                ? cell(map, exits.get(0)) : null;
        Point npc = npcs.size() == 1 && !outside(map, npcs.get(0))
                ? cell(map, npcs.get(0)) : null;

        if (spawn != null && exit != null && spawn.equals(exit)) {
            errors.add("spawn and exit are on the same cell " + at(spawn));
        }
        if (spawn != null && map.isSolid(spawn.x(), spawn.y())) {
            errors.add("spawn point is placed on a solid tile");
        }
        if (exit != null && map.isSolid(exit.x(), exit.y())) {
            errors.add("exit point is placed on a solid tile");
        }
        if (npc != null && map.isSolid(npc.x(), npc.y())) {
            errors.add("npc point is placed on a solid tile");
        }

        if (spawn != null && exit != null && npc != null
                && map.hasLayer(LAYER_COLLISION)) {
            Set<Point> blocked = new HashSet<>();
            for (int y = 0; y < map.height(); y++) {
                for (int x = 0; x < map.width(); x++) {
                    if (map.isSolid(x, y)) {
                        blocked.add(new Point(x, y));
                    }
                }
            }
            blocked.add(npc);
            blocked.addAll(propCells.keySet());
            if (spawn.equals(npc)) {
                errors.add("spawn and npc are on the same cell " + at(spawn));
            } else if (propCells.containsKey(spawn)) {
                errors.add("spawn point is blocked by a prop");
            }

            Set<Point> reachable = reachableFrom(map, spawn, blocked);
            if (!reachable.contains(exit)) {
                errors.add("exit " + at(exit) + " is unreachable from spawn " + at(spawn));
            }
            boolean npcApproachable = false;
            for (Point neighbour : npc.neighbors4()) {
                if (reachable.contains(neighbour)) {
                    npcApproachable = true;
                    break;
                }
            }
            if (!npcApproachable) {
                errors.add("npc " + at(npc) + " cannot be approached from spawn " + at(spawn));
            }
        }
        return errors;
    }

    private static Set<Point> reachableFrom(MapData map, Point start, Set<Point> blocked) {
        Set<Point> visited = new HashSet<>();
        if (blocked.contains(start)) {
            return visited;
        }
        Deque<Point> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty()) {
            Point current = queue.removeFirst();
            for (Point next : current.neighbors4()) {
                if (next.x() < 0 || next.y() < 0
                        || next.x() >= map.width() || next.y() >= map.height()
                        || blocked.contains(next) || !visited.add(next)) {
                    continue;
                }
                queue.addLast(next);
            }
        }
        return visited;
    }

    private static String at(Point point) {
        return "(" + point.x() + "," + point.y() + ")";
    }

    private static boolean outside(MapData map, MapObject object) {
        int x = map.tileX(object);
        int y = map.tileY(object);
        return x < 0 || y < 0 || x >= map.width() || y >= map.height();
    }

    private static Point cell(MapData map, MapObject object) {
        return new Point(map.tileX(object), map.tileY(object));
    }

    private Point cell(MapObject object) {
        return cell(map, object);
    }

    public MapData map() {
        return map;
    }

    public Point spawn() {
        return spawn;
    }

    public Point exit() {
        return exit;
    }

    public boolean isExit(Point cell) {
        return exit.equals(cell);
    }

    public Point npcCell() {
        return npcCell;
    }

    public String npcId() {
        return npcId;
    }

    /** Объекты мебели; рисуются спрайтами лавки поверх тайлового слоя. */
    public List<MapObject> props() {
        return props;
    }
}
