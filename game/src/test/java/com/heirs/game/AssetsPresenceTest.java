package com.heirs.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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
    void actorSheets_haveDistinctIdleWalkAndAttackRows() throws IOException {
        for (String name : List.of("warrior", "archer", "mage", "rat", "skeleton", "goblin")) {
            BufferedImage sheet = ImageIO.read(
                    Path.of("..", "assets", "sprites", "characters", name + ".png").toFile());
            assertEquals(128, sheet.getWidth(), name + ": 4 frames of 32 px");
            assertEquals(96, sheet.getHeight(), name + ": idle/walk/attack rows");
            int[] idle = rowPixels(sheet, 0);
            int[] walk = rowPixels(sheet, 1);
            int[] attack = rowPixels(sheet, 2);
            assertFalse(Arrays.equals(idle, walk), name + ": walk должен отличаться от idle");
            assertFalse(Arrays.equals(walk, attack), name + ": attack должен отличаться от walk");
            assertFalse(Arrays.equals(idle, attack), name + ": attack должен отличаться от idle");
        }
        BufferedImage projectiles = ImageIO.read(
                Path.of("..", "assets", "sprites", "projectiles.png").toFile());
        assertEquals(64, projectiles.getWidth());
        assertEquals(16, projectiles.getHeight());
    }

    private static int[] rowPixels(BufferedImage sheet, int row) {
        return sheet.getRGB(0, row * 32, sheet.getWidth(), 32, null, 0, sheet.getWidth());
    }
}
