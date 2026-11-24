package com.heirs.game.dungeon;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.engine.RealtimeDungeon;
import com.heirs.core.engine.RunState;
import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * Пиксельный туман войны и освещение подземелья. Маска строится с разрешением 1 мировой пиксель:
 * на каждую клетку 16×16 приходится 16×16 пикселей света. Видимость клеток берётся из FOV,
 * а яркость внутри видимой клетки считается радиальным градиентом от непрерывной позиции героя.
 *
 * <p>Исследованность хранится попиксельно: когда пиксель был освещён, он навсегда остаётся
 * в памяти этажа и рисуется приглушённым. При спуске на новый этаж маска памяти очищается.
 */
public final class DungeonFog {

    static final int TILE = 16;
    static final int LIGHT_EDGE_ALPHA = 170;
    static final int MEMORY_ALPHA = 180;
    private static final float INNER_LIGHT = 0.30f;

    private final int mapTilesW;
    private final int mapTilesH;
    private final int mapPixelW;
    private final int mapPixelH;
    private final boolean[] exploredPixels;

    private Pixmap pixmap;
    private Texture texture;
    private int maskW;
    private int maskH;
    private int originX;
    private int originY;
    private int lastDepth = Integer.MIN_VALUE;

    public DungeonFog(int mapTilesW, int mapTilesH) {
        this.mapTilesW = mapTilesW;
        this.mapTilesH = mapTilesH;
        this.mapPixelW = mapTilesW * TILE;
        this.mapPixelH = mapTilesH * TILE;
        this.exploredPixels = new boolean[mapPixelW * mapPixelH];
    }

    /**
     * Пересобирает маску под текущую камеру. Вызывать после обновления камеры и FOV.
     *
     * @param viewWidth  видимая ширина мира с учётом зума
     * @param viewHeight видимая высота мира с учётом зума
     */
    public void update(
            RunState run, RealtimeDungeon dungeon,
            float cameraX, float cameraY, float viewWidth, float viewHeight) {
        if (run.depth() != lastDepth) {
            Arrays.fill(exploredPixels, false);
            lastDepth = run.depth();
        }

        int newOriginX = (int) Math.floor(cameraX - viewWidth / 2f);
        int newOriginY = (int) Math.floor(cameraY - viewHeight / 2f);
        int newMaskW = Math.max(1, (int) Math.ceil(cameraX + viewWidth / 2f) - newOriginX);
        int newMaskH = Math.max(1, (int) Math.ceil(cameraY + viewHeight / 2f) - newOriginY);
        ensureTexture(newMaskW, newMaskH);
        originX = newOriginX;
        originY = newOriginY;

        pixmap.setColor(0f, 0f, 0f, 1f);
        pixmap.fill();
        ByteBuffer buffer = pixmap.getPixels();

        float heroX = dungeon.heroX() * TILE;
        float heroY = (mapTilesH - dungeon.heroY()) * TILE;
        float radius = run.hero().trait().visionRadius(8) * (float) TILE;
        float inner = radius * INNER_LIGHT;
        float radiusSq = radius * radius;
        Grid grid = run.level().grid();

        int minTileX = Math.max(0, Math.floorDiv(originX, TILE));
        int maxTileX = Math.min(mapTilesW - 1, Math.floorDiv(originX + maskW - 1, TILE));
        int minWorldTileY = Math.max(0, Math.floorDiv(originY, TILE));
        int maxWorldTileY = Math.min(mapTilesH - 1, Math.floorDiv(originY + maskH - 1, TILE));

        for (int tileX = minTileX; tileX <= maxTileX; tileX++) {
            int tileWorldX = tileX * TILE;
            int maskX0 = tileWorldX - originX;
            for (int worldTileY = minWorldTileY; worldTileY <= maxWorldTileY; worldTileY++) {
                int tileY = mapTilesH - 1 - worldTileY;
                boolean wallTile = grid.get(tileX, tileY) == Tile.WALL;
                boolean visibleWall = wallTile && run.fov().isVisible(new Point(tileX, tileY));
                int tileWorldY = worldTileY * TILE;
                int maskY0 = tileWorldY - originY;
                for (int py = 0; py < TILE; py++) {
                    int worldY = tileWorldY + py;
                    int maskY = maskH - 1 - maskY0 - py;
                    if (maskY < 0 || maskY >= maskH) {
                        continue;
                    }
                    for (int px = 0; px < TILE; px++) {
                        int maskX = maskX0 + px;
                        if (maskX < 0 || maskX >= maskW) {
                            continue;
                        }
                        int worldX = tileWorldX + px;
                        int pixelIndex = worldY * mapPixelW + worldX;
                        int alpha = 255;
                        float dx = worldX + 0.5f - heroX;
                        float dy = worldY + 0.5f - heroY;
                        float distanceSq = dx * dx + dy * dy;
                        if (visibleWall) {
                            alpha = distanceSq <= radiusSq
                                    ? lightAlpha((float) Math.sqrt(distanceSq), inner, radius)
                                    : MEMORY_ALPHA;
                            exploredPixels[pixelIndex] = true;
                        } else if (distanceSq <= radiusSq
                                && lineOfSight(grid, heroX, heroY,
                                        worldX + 0.5f, worldY + 0.5f)) {
                            alpha = lightAlpha((float) Math.sqrt(distanceSq), inner, radius);
                            exploredPixels[pixelIndex] = true;
                        } else if (exploredPixels[pixelIndex]) {
                            alpha = MEMORY_ALPHA;
                        }
                        int offset = (maskY * maskW + maskX) * 4;
                        buffer.put(offset, (byte) 0);
                        buffer.put(offset + 1, (byte) 0);
                        buffer.put(offset + 2, (byte) 0);
                        buffer.put(offset + 3, (byte) alpha);
                    }
                }
            }
        }
        texture.draw(pixmap, 0, 0);
    }

    /**
     * DDA-обход клеток от героя до пикселя. В отличие от сэмплирования с шагом 4 px,
     * не пропускает углы стен и не даёт световых щелей на стыках. Стена-цель считается
     * видимой: иначе все стены оставались бы в тени.
     */
    boolean lineOfSight(Grid grid, float fromX, float fromY, float toX, float toY) {
        int tileX = (int) Math.floor(fromX / TILE);
        int tileWorldY = (int) Math.floor(fromY / TILE);
        int endTileX = (int) Math.floor(toX / TILE);
        int endTileWorldY = (int) Math.floor(toY / TILE);
        if (tileX == endTileX && tileWorldY == endTileWorldY) {
            return true;
        }

        float dx = toX - fromX;
        float dy = toY - fromY;
        int stepX = dx > 0 ? 1 : -1;
        int stepWorldY = dy > 0 ? 1 : -1;
        float deltaX = dx == 0 ? Float.POSITIVE_INFINITY : TILE / Math.abs(dx);
        float deltaY = dy == 0 ? Float.POSITIVE_INFINITY : TILE / Math.abs(dy);
        float maxX = dx == 0 ? Float.POSITIVE_INFINITY
                : ((stepX > 0 ? (tileX + 1) * TILE : tileX * TILE) - fromX) / dx;
        float maxY = dy == 0 ? Float.POSITIVE_INFINITY
                : ((stepWorldY > 0 ? (tileWorldY + 1) * TILE : tileWorldY * TILE) - fromY) / dy;

        for (int guard = 0; guard < 512; guard++) {
            if (Math.abs(maxX - maxY) < 1e-6f) {
                int nextX = tileX + stepX;
                int nextWorldY = tileWorldY + stepWorldY;
                boolean reachedEnd = nextX == endTileX && nextWorldY == endTileWorldY;
                if (!reachedEnd && (isWall(grid, nextX, tileWorldY)
                        || isWall(grid, tileX, nextWorldY))) {
                    return false;
                }
                tileX = nextX;
                tileWorldY = nextWorldY;
                maxX += deltaX;
                maxY += deltaY;
            } else if (maxX < maxY) {
                tileX += stepX;
                maxX += deltaX;
            } else {
                tileWorldY += stepWorldY;
                maxY += deltaY;
            }
            if (tileX == endTileX && tileWorldY == endTileWorldY) {
                return true;
            }
            if (isWall(grid, tileX, tileWorldY)) {
                return false;
            }
        }
        return false;
    }

    private boolean isWall(Grid grid, int tileX, int worldTileY) {
        int tileY = mapTilesH - 1 - worldTileY;
        if (tileX < 0 || tileY < 0 || tileX >= mapTilesW || tileY >= mapTilesH) {
            return true;
        }
        return grid.get(tileX, tileY) == Tile.WALL;
    }

    /** Прозрачность тёмного оверлея: 0 в центре света, LIGHT_EDGE_ALPHA на краю радиуса. */
    static int lightAlpha(float distance, float inner, float radius) {
        if (distance <= inner) {
            return 0;
        }
        if (distance >= radius) {
            return LIGHT_EDGE_ALPHA;
        }
        float t = (distance - inner) / (radius - inner);
        float smooth = t * t * (3f - 2f * t);
        return Math.round(LIGHT_EDGE_ALPHA * smooth);
    }

    public void draw(SpriteBatch batch, Matrix4 projection) {
        if (texture == null) {
            return;
        }
        batch.setProjectionMatrix(projection);
        batch.begin();
        batch.setColor(1f, 1f, 1f, 1f);
        batch.draw(texture, originX, originY, maskW, maskH);
        batch.end();
    }

    private void ensureTexture(int width, int height) {
        if (pixmap != null && maskW == width && maskH == height) {
            return;
        }
        if (texture != null) {
            texture.dispose();
        }
        if (pixmap != null) {
            pixmap.dispose();
        }
        maskW = width;
        maskH = height;
        pixmap = new Pixmap(maskW, maskH, Pixmap.Format.RGBA8888);
        texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
    }

    public void dispose() {
        if (texture != null) {
            texture.dispose();
        }
        if (pixmap != null) {
            pixmap.dispose();
        }
        texture = null;
        pixmap = null;
    }
}
