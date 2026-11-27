package com.heirs.core.hub;

import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.Direction;
import com.heirs.core.map.HubMapValidator;
import com.heirs.core.map.MapData;
import com.heirs.core.map.MapObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Логика хаба без libGDX (ТЗ, FR-HUB-01..06): позиция героя на клеточной карте, стены слоя
 * {@code collision}, NPC как препятствия, взаимодействие с соседним NPC и вход в портал.
 *
 * <p>Карта обязана проходить {@link HubMapValidator}; иначе конструктор бросает исключение с
 * перечнем ошибок. NPC и порталы берутся из объектов карты, координаты переводятся в клетки.
 */
public final class HubWorld {

    private final MapData map;
    private final Point spawn;
    private final Point portal;
    private final String portalTarget;
    private final Map<Point, String> npcs;
    private final Map<Point, String> portals;
    private final Map<Point, String> shops;
    private final List<HubZone> zones;

    private Point hero;

    public HubWorld(MapData map) {
        this.map = Objects.requireNonNull(map, "map");
        List<String> errors = HubMapValidator.validate(map);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException("invalid hub map: " + String.join("; ", errors));
        }

        List<MapObject> spawns = map.objectsOfType(HubMapValidator.TYPE_SPAWN);
        spawn = cell(spawns.get(0));

        Map<Point, String> npcMap = new LinkedHashMap<>();
        for (MapObject object : map.objectsOfType(HubMapValidator.TYPE_NPC)) {
            Point cell = cell(object);
            String id = object.property(HubMapValidator.PROP_NPC_ID);
            if (npcMap.putIfAbsent(cell, id) != null) {
                throw new IllegalArgumentException("two NPCs on cell " + cell);
            }
        }
        npcs = Map.copyOf(npcMap);

        Map<Point, String> portalMap = new LinkedHashMap<>();
        for (MapObject object : map.objectsOfType(HubMapValidator.TYPE_PORTAL)) {
            portalMap.putIfAbsent(
                    cell(object), object.property(HubMapValidator.PROP_TARGET));
        }
        portals = Map.copyOf(portalMap);
        portal = portals.keySet().iterator().next();
        portalTarget = portals.get(portal);

        Map<Point, String> shopMap = new LinkedHashMap<>();
        for (MapObject object : map.objectsOfType(HubMapValidator.TYPE_SHOP)) {
            Point cell = cell(object);
            String interior = object.property(HubMapValidator.PROP_INTERIOR);
            if (shopMap.putIfAbsent(cell, interior) != null) {
                throw new IllegalArgumentException("two shop triggers on cell " + cell);
            }
        }
        shops = Map.copyOf(shopMap);

        List<HubZone> zoneList = new ArrayList<>();
        for (MapObject object : map.objectsOfType(HubMapValidator.TYPE_ZONE)) {
            String name = object.property(HubMapValidator.PROP_NAME);
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException(
                        "zone id=" + object.id() + " has no property name");
            }
            int width = (int) Math.ceil(object.width() / map.tileWidth());
            int height = (int) Math.ceil(object.height() / map.tileHeight());
            zoneList.add(new HubZone(
                    name, map.tileX(object), map.tileY(object), width, height));
        }
        zones = List.copyOf(zoneList);

        hero = spawn;
    }

    public MapData map() {
        return map;
    }

    public Point spawn() {
        return spawn;
    }

    public Point heroPosition() {
        return hero;
    }

    public Map<Point, String> npcs() {
        return npcs;
    }

    public Map<Point, String> portals() {
        return portals;
    }

    /** Триггеры входа в интерьеры: клетка двери → идентификатор лавки. */
    public Map<Point, String> shops() {
        return shops;
    }

    public Optional<String> shopAt(Point cell) {
        Objects.requireNonNull(cell, "cell");
        return Optional.ofNullable(shops.get(cell));
    }

    /**
     * Вход в лавку: сначала клетка двери под героем, затем соседние. Приоритет двери нужен,
     * потому что NPC обычно стоит вплотную к порогу.
     */
    public Optional<String> shopNearby(Point cell) {
        Optional<String> here = shopAt(cell);
        if (here.isPresent()) {
            return here;
        }
        for (Point neighbour : cell.neighbors4()) {
            Optional<String> id = shopAt(neighbour);
            if (id.isPresent()) {
                return id;
            }
        }
        return Optional.empty();
    }

    public List<HubZone> zones() {
        return zones;
    }

    /** Самая маленькая зона, накрывающая клетку (портал вложен в уличную зону). */
    public Optional<HubZone> zoneAt(Point cell) {
        Objects.requireNonNull(cell, "cell");
        return zones.stream()
                .filter(zone -> zone.contains(cell))
                .min(Comparator.comparingInt(HubZone::area));
    }

    /** Шаг героя в направлении; стены, NPC и границы карты непроходимы. */
    public boolean move(Direction direction) {
        Objects.requireNonNull(direction, "direction");
        Point target = direction.apply(hero);
        if (map.isSolid(target.x(), target.y()) || npcs.containsKey(target)) {
            return false;
        }
        hero = target;
        return true;
    }

    public Optional<String> npcAt(Point cell) {
        Objects.requireNonNull(cell, "cell");
        return Optional.ofNullable(npcs.get(cell));
    }

    /** NPC на соседней клетке в порядке «вверх, вправо, вниз, влево». */
    public Optional<String> npcNearby() {
        for (Point neighbour : hero.neighbors4()) {
            String id = npcs.get(neighbour);
            if (id != null) {
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    /** Цель портала на текущей клетке героя, если он стоит на портале. */
    public Optional<String> portalTarget() {
        return portalTargetAt(hero);
    }

    public Optional<String> portalTargetAt(Point cell) {
        Objects.requireNonNull(cell, "cell");
        return Optional.ofNullable(portals.get(cell));
    }

    /** Первый портал карты — используется подсказками и тестами. */
    public Point portalPosition() {
        return portal;
    }

    public String portalDestination() {
        return portalTarget;
    }

    private Point cell(MapObject object) {
        return new Point(map.tileX(object), map.tileY(object));
    }
}
