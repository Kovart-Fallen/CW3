package com.heirs.core.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Независимое от libGDX представление карты Tiled: размеры, тайловые слои (GID по строкам,
 * сверху вниз) и объекты. Нужно, чтобы проверять реальные .tmx-файлы в обычных unit-тестах.
 */
public record MapData(
        int width,
        int height,
        int tileWidth,
        int tileHeight,
        Map<String, int[]> layers,
        List<MapObject> objects) {

    public MapData {
        layers = Map.copyOf(layers);
        objects = List.copyOf(objects);
    }

    public boolean hasLayer(String name) {
        return layers.containsKey(name);
    }

    /** GID клетки (0 — пусто). Строка 0 — верхняя. */
    public int gid(String layer, int tileX, int tileY) {
        int[] data = layers.get(layer);
        if (data == null) {
            throw new IllegalArgumentException("no such layer: " + layer);
        }
        if (tileX < 0 || tileY < 0 || tileX >= width || tileY >= height) {
            throw new IndexOutOfBoundsException("tile (" + tileX + "," + tileY + ")");
        }
        return data[tileY * width + tileX];
    }

    /** Клетка непроходима, если в слое {@code collision} стоит любой тайл. За картой — непроходима. */
    public boolean isSolid(int tileX, int tileY) {
        if (tileX < 0 || tileY < 0 || tileX >= width || tileY >= height) {
            return true;
        }
        return hasLayer("collision") && gid("collision", tileX, tileY) != 0;
    }

    public List<MapObject> objectsOfType(String type) {
        List<MapObject> result = new ArrayList<>();
        for (MapObject o : objects) {
            if (type.equals(o.type())) {
                result.add(o);
            }
        }
        return result;
    }

    /** Индекс клетки (по X) для пиксельной координаты объекта. */
    public int tileX(MapObject o) {
        return (int) Math.floor(o.x() / tileWidth);
    }

    /** Индекс клетки (по Y, сверху вниз) для пиксельной координаты объекта. */
    public int tileY(MapObject o) {
        return (int) Math.floor(o.y() / tileHeight);
    }
}
