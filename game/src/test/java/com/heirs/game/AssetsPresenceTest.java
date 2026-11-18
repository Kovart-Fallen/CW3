package com.heirs.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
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
                "dialogues/keeper.json",
                "sprites/characters/warrior.png",
                "sprites/characters/archer.png",
                "sprites/characters/mage.png",
                "sprites/characters/rat.png",
                "sprites/characters/skeleton.png",
                "sprites/characters/goblin.png",
                "sprites/projectiles.png");
        for (String rel : required) {
            Path p = Path.of("..", "assets").resolve(rel);
            assertTrue(Files.isRegularFile(p), "missing asset: " + rel);
        }
    }

    @Test
    void actorSheets_haveIdleWalkAndAttackRows() throws IOException {
        for (String name : List.of("warrior", "archer", "mage", "rat", "skeleton", "goblin")) {
            BufferedImage sheet = ImageIO.read(
                    Path.of("..", "assets", "sprites", "characters", name + ".png").toFile());
            assertEquals(128, sheet.getWidth(), name + ": 4 frames of 32 px");
            assertEquals(96, sheet.getHeight(), name + ": idle/walk/attack rows");
        }
        BufferedImage projectiles = ImageIO.read(
                Path.of("..", "assets", "sprites", "projectiles.png").toFile());
        assertEquals(64, projectiles.getWidth());
        assertEquals(16, projectiles.getHeight());
    }
}
