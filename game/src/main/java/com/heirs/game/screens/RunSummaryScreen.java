package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.HeirsGame;

/** Итоги забега (FR-HRS-01). Золото уже переведено в казну в GameContext.finishRun(). */
public final class RunSummaryScreen extends BaseScreen {

    public RunSummaryScreen(HeirsGame game) {
        super(game, 640, 360);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            game.goTo(GamePhase.HEIR_SELECT);
            return;
        }
        clear(0.09f, 0.04f, 0.05f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Забег окончен", 0, h * 0.75f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Достигнутая глубина: " + ctx.depth, 0, h * 0.55f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Золото забега: " + ctx.runGold, 0, h * 0.48f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Казна рода: " + ctx.meta.gold(), 0, h * 0.41f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Enter — выбрать наследника", 0, h * 0.2f, w, Align.center, false);
        });
    }
}
