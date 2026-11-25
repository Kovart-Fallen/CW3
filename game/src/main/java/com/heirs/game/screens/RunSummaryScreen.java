package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.session.RunSummary;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.UiLayout;
import com.heirs.game.ui.UiSkin;

/** Итоги забега (FR-HRS-01): глубина, убийства, золото, опыт и казна. */
public final class RunSummaryScreen extends BaseScreen {

    private static final float BUTTON_WIDTH = 320f;
    private static final float BUTTON_HEIGHT = 44f;

    private final RunSummary summary;

    public RunSummaryScreen(HeirsGame game) {
        super(game, 640, 360);
        summary = ctx.session.lastSummary().orElseThrow(
                () -> new IllegalStateException("summary screen requires a finished run"));
    }

    @Override
    public void render(float delta) {
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        var mouse = pointerUi();
        float buttonX = w / 2f - BUTTON_WIDTH / 2f;
        float buttonY = h / 2f - 210f;
        boolean continueHovered = UiLayout.contains(
                mouse.x, mouse.y, buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT);
        if ((continueHovered && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT))
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            ctx.session.openHeirSelection();
            game.goTo(GamePhase.HEIR_SELECT);
            return;
        }
        clear(0.09f, 0.04f, 0.05f);
        drawUi(() -> {
            ctx.ui.background(ctx.batch, w, h);
            ctx.ui.panel(ctx.batch, w / 2f - 300f, h / 2f - 250f, 600f, 500f);
            ctx.titleFont.setColor(UiSkin.GOLD);
            ctx.titleFont.draw(ctx.batch, "Забег окончен", 0, h * 0.76f, w, Align.center, false);
            drawStat("stairs", "Достигнутая глубина", String.valueOf(summary.depth()), h * 0.64f, w);
            drawStat("skull", "Убито врагов", String.valueOf(summary.kills()), h * 0.565f, w);
            drawStat("coin", "Золото забега", String.valueOf(summary.gold()), h * 0.49f, w);
            drawStat("star", "Опыт за забег", String.valueOf(summary.xp()), h * 0.415f, w);
            drawStat("chest", "В казну / казна рода",
                    summary.inheritedGold() + " / " + summary.treasury(), h * 0.34f, w);
            ctx.ui.button(ctx.batch, ctx.font, buttonX, buttonY, BUTTON_WIDTH, BUTTON_HEIGHT,
                    "Выбрать наследника", "play",
                    continueHovered ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Enter или ЛКМ", 0, h / 2f - 232f, w, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawStat(String icon, String label, String value, float topY, float width) {
        float x = width / 2f - 240f;
        ctx.ui.icon(ctx.batch, icon, x, topY - 22f, 24f);
        ctx.font.setColor(UiSkin.MUTED);
        ctx.font.draw(ctx.batch, label, x + 36f, topY);
        ctx.font.setColor(Color.WHITE);
        ctx.font.draw(ctx.batch, value, x, topY, 480f, Align.right, false);
    }
}
