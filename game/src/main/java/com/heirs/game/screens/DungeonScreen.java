package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.RealtimeDungeon;
import com.heirs.core.engine.RunState;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.EventLog;
import com.heirs.game.ui.Labels;
import java.util.List;

/**
 * Подземелье в реальном времени (Soul Knight-like): свободное движение удержанием клавиш,
 * автоматическая атака ближайшего врага, преследование и атаки врагов по кулдаунам,
 * следящая камера и HUD с журналом событий.
 */
public final class DungeonScreen extends BaseScreen {

    private static final int TILE = 16;
    private static final int MAP_TILES_W = 64;
    private static final int MAP_TILES_H = 40;
    private static final int VIEW_TILES_W = 40;
    private static final int VIEW_TILES_H = 25;
    private static final Color EXPLORED_TINT = new Color(0.30f, 0.30f, 0.36f, 1f);

    private final RunState run;
    private final RealtimeDungeon dungeon;
    private final EventLog log = new EventLog();

    private final Texture tiles;
    private final Texture actors;
    private final TextureRegion wall;
    private final TextureRegion floor;
    private final TextureRegion stairs;
    private final TextureRegion heroSprite;
    private final TextureRegion ratSprite;
    private final TextureRegion skeletonSprite;
    private final TextureRegion goblinSprite;
    private final TextureRegion goldSprite;
    private final TextureRegion potionSprite;

    private boolean paused;
    private int pauseSelection;

    public DungeonScreen(HeirsGame game) {
        super(game, VIEW_TILES_W * TILE, VIEW_TILES_H * TILE);
        run = ctx.session.run().orElseThrow(
                () -> new IllegalStateException("dungeon screen requires an active run"));
        dungeon = new RealtimeDungeon(run, ctx.session.balance(), ctx.session.runFactory());
        tiles = texture("tilesets/tiles.png");
        actors = texture("sprites/actors.png");
        wall = region(tiles, 0);
        floor = region(tiles, 1);
        stairs = region(tiles, 2);
        heroSprite = region(actors, 0);
        ratSprite = region(actors, 1);
        skeletonSprite = region(actors, 2);
        goblinSprite = region(actors, 3);
        goldSprite = region(actors, 4);
        potionSprite = region(actors, 6);
    }

    private static Texture texture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static TextureRegion region(Texture texture, int index) {
        return new TextureRegion(texture, index * 16, 0, 16, 16);
    }

    @Override
    public void render(float delta) {
        if (paused) {
            handlePause();
            if (game.getScreen() != this) {
                return;
            }
        } else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                paused = true;
                pauseSelection = 0;
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) && dungeon.onStairs()) {
                if (dungeon.descend()) {
                    log.accept(dungeon.drainEvents());
                }
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                dungeon.useAbility();
                log.accept(dungeon.drainEvents());
            }
            dungeon.update(delta, heldX(), heldY());
            log.accept(dungeon.drainEvents());
            if (dungeon.isFinished()) {
                ctx.session.finishRun();
                ctx.save();
                game.goTo(GamePhase.RUN_SUMMARY);
                return;
            }
        }

        updateCamera();
        clear(0.02f, 0.02f, 0.03f);
        drawWorld();
        drawHud();
        if (paused) {
            drawPause();
        }
    }

    private static float heldX() {
        float x = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            x -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            x += 1f;
        }
        return x;
    }

    private static float heldY() {
        float y = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            y -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            y += 1f;
        }
        return y;
    }

    private void handlePause() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            paused = false;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            pauseSelection = 1 - pauseSelection;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            if (pauseSelection == 0) {
                paused = false;
            } else {
                ctx.session.finishRun();
                ctx.save();
                game.goTo(GamePhase.RUN_SUMMARY);
            }
        }
    }

    private void updateCamera() {
        float halfW = VIEW_TILES_W * TILE / 2f;
        float halfH = VIEW_TILES_H * TILE / 2f;
        float mapW = MAP_TILES_W * TILE;
        float mapH = MAP_TILES_H * TILE;
        float x = dungeon.heroX() * TILE;
        float y = (MAP_TILES_H - dungeon.heroY()) * TILE;
        x = Math.max(halfW, Math.min(mapW - halfW, x));
        y = Math.max(halfH, Math.min(mapH - halfH, y));
        worldCamera.position.set(x, y, 0f);
        worldCamera.update();
    }

    private void drawWorld() {
        Grid grid = run.level().grid();
        worldViewport.apply();
        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Point point = new Point(x, y);
                boolean visible = run.fov().isVisible(point);
                if (!visible && !run.fov().isExplored(point)) {
                    continue;
                }
                TextureRegion tile = switch (grid.get(x, y)) {
                    case WALL -> wall;
                    case FLOOR -> floor;
                    case STAIRS_DOWN -> stairs;
                };
                ctx.batch.setColor(visible ? Color.WHITE : EXPLORED_TINT);
                ctx.batch.draw(tile, x * TILE, (MAP_TILES_H - 1 - y) * TILE, TILE, TILE);
            }
        }
        ctx.batch.setColor(Color.WHITE);
        for (GoldPile gold : run.goldPiles()) {
            if (run.fov().isVisible(gold.position())) {
                drawAt(goldSprite, gold.position().x() + 0.5f, gold.position().y() + 0.5f);
            }
        }
        run.floorItems().stream()
                .filter(item -> run.fov().isVisible(item.position()))
                .forEach(item -> drawAt(
                        potionSprite, item.position().x() + 0.5f, item.position().y() + 0.5f));
        for (Enemy enemy : run.enemies()) {
            if (!run.fov().isVisible(enemy.position())) {
                continue;
            }
            TextureRegion sprite = switch (enemy.type()) {
                case RAT -> ratSprite;
                case SKELETON -> skeletonSprite;
                case GOBLIN -> goblinSprite;
            };
            drawAt(sprite, dungeon.enemyX(enemy), dungeon.enemyY(enemy));
        }
        drawAt(heroSprite, dungeon.heroX(), dungeon.heroY());
        ctx.batch.end();
    }

    private void drawAt(TextureRegion region, float tileX, float tileY) {
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.draw(region,
                tileX * TILE - TILE / 2f,
                (MAP_TILES_H - tileY) * TILE - TILE / 2f,
                TILE, TILE);
    }

    private void drawHud() {
        var hero = run.hero();
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch,
                    "HP " + hero.hp() + "/" + hero.maxHp()
                            + "   Уровень " + hero.level()
                            + "   XP " + hero.xp() + "/" + hero.xpToNext(),
                    12, height - 12);
            ctx.font.draw(ctx.batch,
                    "Золото " + run.gold() + "   Глубина " + run.depth()
                            + "   Убийства " + run.kills(),
                    12, height - 34);
            ctx.font.draw(ctx.batch,
                    "Атака: автоматическая   Способность: " + Labels.ability(hero.ability())
                            + " (готовность " + String.format("%.1f", dungeon.abilityCooldown()) + " с)"
                            + "   Инвентарь: " + inventoryLine(run),
                    12, height - 56);

            ctx.font.setColor(Color.LIGHT_GRAY);
            List<String> lines = log.lines();
            for (int i = 0; i < lines.size(); i++) {
                ctx.font.draw(ctx.batch, lines.get(i), 12, 150 - i * 20);
            }
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch,
                    "Стрелки/WASD — движение, Space — способность, Enter на лестнице — спуск, Esc — пауза",
                    12, 26, width - 24, Align.left, true);
        });
    }

    private static String inventoryLine(RunState run) {
        var items = run.inventory();
        if (items.isEmpty()) {
            return "0/" + com.heirs.core.item.Inventory.CAPACITY;
        }
        StringBuilder text = new StringBuilder(items.size() + "/"
                + com.heirs.core.item.Inventory.CAPACITY + " [");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(i + 1).append(' ').append(Labels.item(items.get(i)));
        }
        return text.append(']').toString();
    }

    private void drawPause() {
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        ctx.shapes.setProjectionMatrix(uiViewport.getCamera().combined);
        ctx.shapes.begin(ShapeType.Filled);
        ctx.shapes.setColor(0f, 0f, 0f, 0.75f);
        ctx.shapes.rect(0, 0, width, height);
        ctx.shapes.end();
        drawUi(() -> {
            ctx.titleFont.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Пауза", 0, height * 0.7f, width, Align.center, false);
            ctx.font.setColor(pauseSelection == 0 ? Color.GOLD : Color.WHITE);
            ctx.font.draw(ctx.batch, (pauseSelection == 0 ? "> " : "  ") + "Продолжить",
                    0, height * 0.5f, width, Align.center, false);
            ctx.font.setColor(pauseSelection == 1 ? Color.GOLD : Color.WHITE);
            ctx.font.draw(ctx.batch, (pauseSelection == 1 ? "> " : "  ")
                            + "Выйти из забега (поражение)",
                    0, height * 0.44f, width, Align.center, false);
            ctx.font.setColor(Color.LIGHT_GRAY);
            ctx.font.draw(ctx.batch, "Стрелки — выбор, Enter — подтвердить, Esc — продолжить",
                    0, height * 0.2f, width, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    @Override
    public void dispose() {
        tiles.dispose();
        actors.dispose();
    }
}
