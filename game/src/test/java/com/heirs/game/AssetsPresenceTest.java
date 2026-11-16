package com.heirs.game;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Дымовая проверка: файлы, без которых игра не стартует, лежат в assets/. Запуск — из папки game/. */
class AssetsPresenceTest {

    @Test
    void requiredAssets_exist() {
        List<String> required = List.of(
                "maps/hub.tmx",
                "tilesets/tiles.png",
                "fonts/DejaVuSans.ttf",
                "dialogues/blacksmith.json",
                "dialogues/alchemist.json",
                "dialogues/keeper.json");
        for (String rel : required) {
            Path p = Path.of("..", "assets").resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing asset: " + rel);
        }
    }
}
