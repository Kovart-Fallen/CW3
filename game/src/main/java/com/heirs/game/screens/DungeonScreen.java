package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.heirs.core.dungeon.DungeonGenerator;
import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.DungeonParams;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.rng.GameRandom;
import com.heirs.game.HeirsGame;

/**
 * Заглушка данжа: рисует сгенерированный этаж плейсхолдерами. Клавиши отладки:
 * R — другой seed, N — следующий этаж (с «золотом»), K/Esc — поражение.
 * Настоящая игровая логика (ходы, враги, бой) — этапы 2–5.
 */
public final class DungeonScreen extends BaseScreen {

    private static final int TILE = 8;
    private static final DungeonParams SIZE = DungeonParams.forDepth(1);

    private final DungeonGenerator generator = new DungeonGenerator();
    private DungeonLevel level;

    public DungeonScreen(HeirsGame game) {
        super(game, SIZE.width() * TILE, SIZE.height() * TILE);
        generate();
    }

    private void generate() {
        long seed = GameRandom.derive(ctx.runSeed, "floor", ctx.depth).nextLong();
        level = generator.generate(seed, DungeonParams.forDepth(ctx.depth));
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            ctx.runSeed++;
            generate();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) {
            ctx.runGold += 5 * ctx.depth;          // заглушка: «подобранное» золото
            ctx.depth++;
            generate();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.K) || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            ctx.finishRun();
            game.goTo(GamePhase.RUN_SUMMARY);
            return;
        }

        clear(0.02f, 0.02f, 0.03f);
        worldViewport.apply();
        drawLevel();

        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Глубина: " + ctx.depth + "   Золото забега: " + ctx.runGold,
                    12, uiViewport.getWorldHeight() - 10);
            ctx.font.draw(ctx.batch, "Отладка: R — другой seed, N — глубже, K/Esc — поражение", 12, 28);
        });
    }

    private void drawLevel() {
        Grid g = level.grid();
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Filled);
        for (int y = 0; y < g.height(); y++) {
            for (int x = 0; x < g.width(); x++) {
                Tile t = g.get(x, y);
                ctx.shapes.setColor(switch (t) {
                    case WALL -> Color.valueOf("1c1a22");
                    case FLOOR -> Color.valueOf("4a4452");
                    case STAIRS_DOWN -> Color.GOLD;
                });
                ctx.shapes.rect(x * TILE, (g.height() - 1 - y) * TILE, TILE, TILE);   // ось Y: сетка вниз, экран вверх
            }
        }
        ctx.shapes.setColor(Color.GREEN);
        ctx.shapes.circle(level.start().x() * TILE + TILE / 2f,
                (g.height() - 1 - level.start().y()) * TILE + TILE / 2f, TILE / 2f);
        ctx.shapes.end();
    }
}
