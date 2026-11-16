package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.engine.Command;
import com.heirs.core.engine.RunState;
import com.heirs.core.engine.TurnResult;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.HeirsGame;
import com.heirs.game.input.InputMapper;
import com.heirs.game.ui.EventLog;
import com.heirs.game.ui.Labels;
import java.util.List;
import java.util.Optional;

/**
 * Играбельный экран забега (FR-UI-02/03, FR-DNG, FR-TRN): рисует RunState спрайтами,
 * превращает ввод в Command, ведёт HUD и журнал последних 5 событий, ставит паузу с выходом
 * из забега (выход равен поражению).
 */
public final class DungeonScreen extends BaseScreen {

    private static final int TILE = 16;
    private static final int VIEW_TILES_W = 64;
    private static final int VIEW_TILES_H = 40;
    private static final Color EXPLORED_TINT = new Color(0.30f, 0.30f, 0.36f, 1f);

    private final RunState run;
    private final InputMapper input = new InputMapper();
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
            if (handleGlobalKeys()) {
                return;
            }
            Optional<Command> command = input.poll(Gdx.input);
            if (command.isPresent()) {
                TurnResult result = ctx.session.turn(command.get());
                log.accept(result.events());
                if (ctx.session.phase() == GamePhase.RUN_SUMMARY) {
                    ctx.save();
                    game.goTo(GamePhase.RUN_SUMMARY);
                    return;
                }
            }
        }

        clear(0.02f, 0.02f, 0.03f);
        drawWorld();
        drawHud();
        if (paused) {
            drawPause();
        }
    }

    /** @return true, если экран уже сменился */
    private boolean handleGlobalKeys() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (input.isAbilityMode()) {
                input.cancelAbility();
            } else {
                paused = true;
                pauseSelection = 0;
            }
            return false;
        }
        return false;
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

    private void drawWorld() {
        DungeonLevel level = run.level();
        Grid grid = level.grid();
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
                ctx.batch.draw(tile, x * TILE, (grid.height() - 1 - y) * TILE, TILE, TILE);
            }
        }
        ctx.batch.setColor(Color.WHITE);
        for (GoldPile gold : run.goldPiles()) {
            if (run.fov().isVisible(gold.position())) {
                draw(goldSprite, gold.position(), Color.WHITE);
            }
        }
        run.floorItems().stream()
                .filter(item -> run.fov().isVisible(item.position()))
                .forEach(item -> draw(potionSprite, item.position(), Color.WHITE));
        for (Enemy enemy : run.enemies()) {
            if (!run.fov().isVisible(enemy.position())) {
                continue;
            }
            TextureRegion sprite = switch (enemy.type()) {
                case RAT -> ratSprite;
                case SKELETON -> skeletonSprite;
                case GOBLIN -> goblinSprite;
            };
            draw(sprite, enemy.position(), Color.WHITE);
        }
        draw(heroSprite, run.hero().position(), Color.WHITE);
        ctx.batch.end();
    }

    private void draw(TextureRegion region, Point cell, Color color) {
        ctx.batch.setColor(color);
        ctx.batch.draw(region, cell.x() * TILE,
                (VIEW_TILES_H - 1 - cell.y()) * TILE, TILE, TILE);
        ctx.batch.setColor(Color.WHITE);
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
                            + "   Ход " + run.turn() + "   Убийства " + run.kills(),
                    12, height - 34);
            ctx.font.draw(ctx.batch,
                    "Способность: " + Labels.ability(hero.ability())
                            + "   Перезарядка: " + hero.abilityCooldown()
                            + "   Инвентарь: " + inventoryLine(run)
                            + (input.isAbilityMode() ? "   [выберите направление]" : ""),
                    12, height - 56);

            ctx.font.setColor(Color.LIGHT_GRAY);
            List<String> lines = log.lines();
            for (int i = 0; i < lines.size(); i++) {
                ctx.font.draw(ctx.batch, lines.get(i), 12, 150 - i * 20);
            }
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch,
                    "Стрелки/WASD — ход, Space+стрелка — способность, 1–6 — предмет, . — ждать, Enter — спуск, Esc — пауза",
                    12, 26, width - 24, Align.left, true);
        });
    }

    private static String inventoryLine(RunState run) {
        var items = run.inventory();
        if (items.isEmpty()) {
            return "0/" + com.heirs.core.item.Inventory.CAPACITY;
        }
        StringBuilder text = new StringBuilder(items.size() + "/" + com.heirs.core.item.Inventory.CAPACITY + " [");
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
