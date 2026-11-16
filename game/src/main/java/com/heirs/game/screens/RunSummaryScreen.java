package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.session.RunSummary;
import com.heirs.game.HeirsGame;

/** Итоги забега (FR-HRS-01): глубина, убийства, золото, опыт и казна. */
public final class RunSummaryScreen extends BaseScreen {

    private final RunSummary summary;

    public RunSummaryScreen(HeirsGame game) {
        super(game, 640, 360);
        summary = ctx.session.lastSummary().orElseThrow(
                () -> new IllegalStateException("summary screen requires a finished run"));
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            ctx.session.openHeirSelection();
            game.goTo(GamePhase.HEIR_SELECT);
            return;
        }
        clear(0.09f, 0.04f, 0.05f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Забег окончен", 0, h * 0.82f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Достигнутая глубина: " + summary.depth(),
                    0, h * 0.62f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Убито врагов: " + summary.kills(),
                    0, h * 0.55f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Золото забега: " + summary.gold(),
                    0, h * 0.48f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Опыт за забег: " + summary.xp(),
                    0, h * 0.41f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "В казну перешло: " + summary.inheritedGold()
                            + "   Казна рода: " + summary.treasury(),
                    0, h * 0.34f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Enter — выбрать наследника", 0, h * 0.16f, w, Align.center, false);
        });
    }
}
