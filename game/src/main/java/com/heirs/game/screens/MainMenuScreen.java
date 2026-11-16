package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.HeirsGame;

/** Главное меню (FR-MENU-01..03). «Продолжить» появится на этапе 7 (сохранения). */
public final class MainMenuScreen extends BaseScreen {

    private static final String[] ITEMS = {"Новая игра", "Продолжить", "Выход"};
    private static final int CONTINUE = 1;

    private int selected;

    public MainMenuScreen(HeirsGame game) {
        super(game, 640, 360);
    }

    @Override
    public void render(float delta) {
        if (handleInput()) {
            return;
        }
        clear(0.06f, 0.05f, 0.09f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.titleFont.draw(ctx.batch, "Наследники глубин", 0, h * 0.75f, w, Align.center, false);
            for (int i = 0; i < ITEMS.length; i++) {
                boolean disabled = i == CONTINUE;                        // TODO этап 7: есть ли сохранение
                ctx.font.setColor(disabled ? Color.DARK_GRAY : i == selected ? Color.GOLD : Color.WHITE);
                String text = (i == selected ? "> " : "") + ITEMS[i];
                ctx.font.draw(ctx.batch, text, 0, h * 0.5f - i * 34f, w, Align.center, false);
            }
            ctx.font.setColor(Color.WHITE);
        });
    }

    /** @return true, если произошёл переход на другой экран */
    private boolean handleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = (selected + 1) % ITEMS.length;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = (selected + ITEMS.length - 1) % ITEMS.length;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            switch (selected) {
                case 0 -> {
                    ctx.newGame();
                    game.goTo(GamePhase.HUB);
                    return true;
                }
                case 2 -> Gdx.app.exit();
                default -> { /* «Продолжить» пока недоступно */ }
            }
        }
        return false;
    }
}
