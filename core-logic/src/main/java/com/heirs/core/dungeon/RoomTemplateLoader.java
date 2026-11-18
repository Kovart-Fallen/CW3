package com.heirs.core.dungeon;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Загружает встроенные шаблоны комнат из classpath. Файлы лежат в {@code assets/rooms} и
 * попадают в ресурсы {@code core-logic} при сборке. Загрузчик не зависит от libGDX и
 * используется и тестами, и игровым рантаймом.
 */
public final class RoomTemplateLoader {

    public static final List<String> BUNDLED_FILES = List.of(
            "rooms/room-7x7.tmx",
            "rooms/room-9x9.tmx",
            "rooms/room-11x7.tmx");

    private RoomTemplateLoader() {
    }

    /** Читает и структурно валидирует все встроенные шаблоны. */
    public static List<RoomTemplate> loadBundled() {
        List<RoomTemplate> templates = new ArrayList<>();
        for (String file : BUNDLED_FILES) {
            templates.add(load(file));
        }
        return List.copyOf(templates);
    }

    /** Читает один шаблон из classpath; имя берётся из имени файла. */
    public static RoomTemplate load(String resource) {
        try (InputStream in = RoomTemplateLoader.class.getResourceAsStream("/" + resource)) {
            if (in == null) {
                throw new IllegalStateException("room template resource not found: " + resource);
            }
            String name = resource.substring(resource.lastIndexOf('/') + 1);
            int dot = name.lastIndexOf('.');
            if (dot > 0) {
                name = name.substring(0, dot);
            }
            RoomTemplate template = new RoomTemplateParser().parse(name, in);
            RoomTemplateValidator.validate(template, Integer.MAX_VALUE);
            return template;
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read room template " + resource, e);
        }
    }
}
