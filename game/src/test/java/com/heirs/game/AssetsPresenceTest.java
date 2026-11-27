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
                "maps/shops/blacksmith.tmx",
                "maps/shops/alchemist.tmx",
                "maps/shops/keeper.tmx",
                "tilesets/tiles.png",
                "tilesets/hub.png",
                "tilesets/dungeon.png",
                "tilesets/interiors.png",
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
                "sprites/bosses/bone_warden.png",
                "sprites/bosses/plague_brute.png",
                "sprites/bosses/abyss_sorcerer.png",
                "sprites/hub_npcs.png",
                "sprites/hub_props.png",
                "sprites/glow_warm.png",
                "sprites/glow_cool.png",
                "sprites/projectiles.png",
                "ui/ui.png",
                "ui/raven_icons.png",
                "ui/runewood_bar.png");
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
        BufferedImage dungeon = ImageIO.read(
                Path.of("..", "assets", "tilesets", "dungeon.png").toFile());
        assertEquals(128, dungeon.getWidth());
        assertEquals(48, dungeon.getHeight());
        BufferedImage hub = ImageIO.read(
                Path.of("..", "assets", "tilesets", "hub.png").toFile());
        assertEquals(256, hub.getWidth());
        assertEquals(64, hub.getHeight());
        BufferedImage npcs = ImageIO.read(
                Path.of("..", "assets", "sprites", "hub_npcs.png").toFile());
        assertEquals(96, npcs.getWidth());
        assertEquals(32, npcs.getHeight());
        BufferedImage props = ImageIO.read(
                Path.of("..", "assets", "sprites", "hub_props.png").toFile());
        assertEquals(96, props.getWidth());
        assertEquals(16, props.getHeight());
        BufferedImage glow = ImageIO.read(
                Path.of("..", "assets", "sprites", "glow_warm.png").toFile());
        assertEquals(64, glow.getWidth());
        assertEquals(64, glow.getHeight());
        BufferedImage interiors = ImageIO.read(
                Path.of("..", "assets", "tilesets", "interiors.png").toFile());
        assertEquals(203, interiors.getWidth(), "12 tiles of 16 px + 1 px spacing");
        assertEquals(186, interiors.getHeight(), "11 tiles of 16 px + 1 px spacing");
        BufferedImage roguelike = ImageIO.read(
                Path.of("..", "assets", "tilesets", "roguelike-indoors.png").toFile());
        assertEquals(458, roguelike.getWidth(), "27 tiles of 16 px + 1 px spacing");
        assertEquals(305, roguelike.getHeight(), "18 tiles of 16 px + 1 px spacing");
    }

    @Test
    void uiAtlas_hasPanelButtonSlotAndDistinctIcons() throws IOException {
        BufferedImage ui = ImageIO.read(
                Path.of("..", "assets", "ui", "ui.png").toFile());
        assertEquals(256, ui.getWidth());
        assertEquals(224, ui.getHeight());
        assertFalse(emptyRegion(ui, 2, 2, 20, 20), "panel region");
        assertFalse(emptyRegion(ui, 34, 2, 20, 20), "button region");
        assertFalse(emptyRegion(ui, 130, 2, 16, 16), "slot region");
        assertFalse(emptyRegion(ui, 0, 112, 96, 96), "background region");
        for (int index = 0; index < 28; index++) {
            int column = index % 8;
            int row = index / 8;
            assertFalse(emptyRegion(ui, column * 16, 32 + row * 16, 16, 16),
                    "icon " + row + "/" + column);
        }
        int[] heart = regionPixels(ui, 0, 32, 16, 16);
        int[] skull = regionPixels(ui, 48, 32, 16, 16);
        assertFalse(Arrays.equals(heart, skull), "icons must not repeat");

        BufferedImage raven = ImageIO.read(
                Path.of("..", "assets", "ui", "raven_icons.png").toFile());
        assertEquals(480, raven.getWidth());
        assertEquals(32, raven.getHeight());
        for (int index = 0; index < 15; index++) {
            assertFalse(emptyRegion(raven, index * 32, 0, 32, 32), "raven icon " + index);
        }
        BufferedImage bar = ImageIO.read(
                Path.of("..", "assets", "ui", "runewood_bar.png").toFile());
        assertEquals(48, bar.getWidth());
        assertEquals(22, bar.getHeight());
        assertFalse(emptyRegion(bar, 0, 0, 48, 22), "runewood bar");
    }

    private static boolean emptyRegion(
            BufferedImage image, int x, int y, int width, int height) {
        for (int py = y; py < y + height; py++) {
            for (int px = x; px < x + width; px++) {
                if (((image.getRGB(px, py) >>> 24) & 0xFF) > 8) {
                    return false;
                }
            }
        }
        return true;
    }

    private static int[] regionPixels(
            BufferedImage image, int x, int y, int width, int height) {
        return image.getRGB(x, y, width, height, null, 0, width);
    }

    @Test
    void bossSheets_haveThreeAnimationRows() throws IOException {
        for (String name : List.of("bone_warden", "plague_brute", "abyss_sorcerer")) {
            BufferedImage sheet = ImageIO.read(
                    Path.of("..", "assets", "sprites", "bosses", name + ".png").toFile());
            assertEquals(256, sheet.getWidth(), name + ": 4 frames of 64 px");
            assertEquals(192, sheet.getHeight(), name + ": idle/walk/attack rows");
            int[] idle = rowPixels(sheet, 0, 64);
            int[] walk = rowPixels(sheet, 1, 64);
            int[] attack = rowPixels(sheet, 2, 64);
            assertFalse(Arrays.equals(idle, walk), name + ": walk должен отличаться от idle");
            assertFalse(Arrays.equals(walk, attack), name + ": attack должен отличаться от walk");
        }
    }

    @Test
    void actorBodyFrames_areCenteredOnPivotAndFeet() throws IOException {
        for (String name : List.of("warrior", "archer", "mage", "rat", "skeleton", "goblin")) {
            BufferedImage sheet = ImageIO.read(
                    Path.of("..", "assets", "sprites", "characters", name + ".png").toFile());
            for (int row = 0; row <= 1; row++) {
                for (int column = 0; column < 4; column++) {
                    int[] bounds = alphaBounds(sheet, column, row);
                    double centerX = (bounds[0] + bounds[2]) / 2.0;
                    assertTrue(centerX >= 14.0 && centerX <= 18.0,
                            name + ": кадр " + row + "/" + column
                                    + " смещён по X, center=" + centerX);
                    assertTrue(bounds[3] >= 28,
                            name + ": ноги кадра " + row + "/" + column
                                    + " слишком высоко, maxY=" + bounds[3]);
                }
            }
        }
    }

    /**
     * Оружие и дуга удара рисуются поверх walk-кадра, поэтому их слой — это разница attack- и
     * walk-пикселей. Пивот руки находится на y≈22, значит слой должен доходить до этой строки:
     * иначе оружие снова окажется над головой (D-007).
     */
    @Test
    void attackFrames_anchorWeaponAtHandHeight() throws IOException {
        int[] attackToWalk = {1, 2, 3, 2};
        for (String name : List.of("warrior", "archer", "mage", "rat", "skeleton", "goblin")) {
            BufferedImage sheet = ImageIO.read(
                    Path.of("..", "assets", "sprites", "characters", name + ".png").toFile());
            for (int column = 0; column < 4; column++) {
                int[] overlay = differenceBounds(sheet, column, attackToWalk[column]);
                if (overlay == null) {
                    continue;
                }
                assertTrue(overlay[3] >= 22,
                        name + ": оружие/взмах кадра " + column
                                + " слишком высоко, maxY=" + overlay[3]);
            }
        }
    }

    private static int[] differenceBounds(
            BufferedImage sheet, int attackColumn, int walkColumn) {
        int minX = 32;
        int minY = 32;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int attack = sheet.getRGB(attackColumn * 32 + x, 2 * 32 + y);
                int walk = sheet.getRGB(walkColumn * 32 + x, 32 + y);
                if (attack != walk) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return maxX < 0 ? null : new int[] {minX, minY, maxX, maxY};
    }

    private static int[] alphaBounds(BufferedImage sheet, int column, int row) {
        int minX = 32;
        int minY = 32;
        int maxX = -1;
        int maxY = -1;
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int alpha = (sheet.getRGB(column * 32 + x, row * 32 + y) >>> 24) & 0xFF;
                if (alpha > 8) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        return new int[] {minX, minY, maxX, maxY};
    }

    private static int[] rowPixels(BufferedImage sheet, int row) {
        return rowPixels(sheet, row, 32);
    }

    private static int[] rowPixels(BufferedImage sheet, int row, int cellHeight) {
        return sheet.getRGB(0, row * cellHeight, sheet.getWidth(), cellHeight,
                null, 0, sheet.getWidth());
    }
}
