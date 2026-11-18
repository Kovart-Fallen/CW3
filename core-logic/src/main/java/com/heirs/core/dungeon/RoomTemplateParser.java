package com.heirs.core.dungeon;

import com.heirs.core.map.MapData;
import com.heirs.core.map.MapFormatException;
import com.heirs.core.map.MapObject;
import com.heirs.core.map.TmxMapParser;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Читает шаблон комнаты из Tiled-файла (этап 13). Использует {@link TmxMapParser}, поэтому
 * не зависит от libGDX и принимает только CSV-слои, как и карта хаба.
 *
 * <p>Проходимость: клетка проходима, если в слое {@code floor} стоит тайл и в слое
 * {@code collision} пусто. Объекты с типом {@code door}, {@code enemy_slot} и {@code chest}
 * превращаются в координаты клеток; объекты других типов игнорируются.
 */
public final class RoomTemplateParser {

    public RoomTemplate parse(String name, InputStream in) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(in, "in");
        MapData map = TmxMapParser.parse(in);
        requireLayer(map, "floor");
        requireLayer(map, "collision");

        int width = map.width();
        int height = map.height();
        boolean[][] walkable = new boolean[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                walkable[y][x] = map.gid("floor", x, y) != 0
                        && map.gid("collision", x, y) == 0;
            }
        }
        return new RoomTemplate(
                name,
                width,
                height,
                walkable,
                points(map, "door"),
                points(map, "enemy_slot"),
                points(map, "chest"));
    }

    private static void requireLayer(MapData map, String layer) {
        if (!map.hasLayer(layer)) {
            throw new MapFormatException("room template must have layer '" + layer + "'");
        }
    }

    private static List<Point> points(MapData map, String type) {
        List<Point> result = new ArrayList<>();
        for (MapObject object : map.objectsOfType(type)) {
            Point point = new Point(map.tileX(object), map.tileY(object));
            if (point.x() < 0 || point.y() < 0
                    || point.x() >= map.width() || point.y() >= map.height()) {
                throw new MapFormatException("object '" + object.name() + "' is outside the template");
            }
            result.add(point);
        }
        return List.copyOf(result);
    }
}
