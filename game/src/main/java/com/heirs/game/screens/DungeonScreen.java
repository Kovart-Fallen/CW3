package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.DungeonParams;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.engine.RunState;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.HeirsGame;

/**
 * Экран забега: рисует текущий этаж из {@link RunState}. Полноценное управление героем и HUD —
 * этап 7; пока K/Esc означает выход из забега (по ТЗ это поражение) с переходом к итогам.
 */
public final class DungeonScreen extends BaseScreen {

    private static final int TILE = 8;
    private static final DungeonParams SIZE = DungeonParams.forDepth(1);

    private final RunState run;
    private final DungeonLevel level;

    public DungeonScreen(HeirsGame game) {
        super(game, SIZE.width() * TILE, SIZE.height() * TILE);
        run = ctx.session.run().orElseThrow(
                () -> new IllegalStateException("dungeon screen requires an active run"));
        level = run.level();
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.K) || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            ctx.session.finishRun();
            ctx.save();
            game.goTo(GamePhase.RUN_SUMMARY);
            return;
        }

        clear(0.02f, 0.02f, 0.03f);
        worldViewport.apply();
        drawLevel();

        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Глубина: " + run.depth() + "   Золото забега: " + run.gold()
                    + "   Убийства: " + run.kills(), 12, uiViewport.getWorldHeight() - 10);
            ctx.font.draw(ctx.batch, "Выход из забега: K/Esc (поражение)", 12, 28);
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
