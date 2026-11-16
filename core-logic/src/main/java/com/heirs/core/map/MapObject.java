package com.heirs.core.map;

import java.util.Map;

/**
 * Объект объектного слоя Tiled (точка или прямоугольник).
 * Координаты — в пикселях карты, ось Y направлена ВНИЗ (как в Tiled).
 */
public record MapObject(
        int id,
        String name,
        String type,
        double x,
        double y,
        double width,
        double height,
        Map<String, String> properties) {

    public MapObject {
        properties = Map.copyOf(properties);
    }

    /** Значение пользовательского свойства или null, если его нет. */
    public String property(String key) {
        return properties.get(key);
    }
}
