package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.save.SaveException;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.SettingsOverlay;

/**
 * Главное меню (FR-MENU-01..03): «Продолжить» активно только при валидном сохранении,
 * «Новая игра» при существующем файле требует подтверждения и делает meta.json.bak.
 */
public final class MainMenuScreen extends BaseScreen {

    private static final String[] ITEMS = {"Новая игра", "Продолжить", "Настройки", "Выход"};
    private static final int CONTINUE = 1;
    private static final int SETTINGS = 2;

    private final SettingsOverlay settings;
    private int selected;
    private boolean confirmOverwrite;

    public MainMenuScreen(HeirsGame game) {
        super(game, 640, 360);
        settings = new SettingsOverlay(ctx);
    }

    @Override
    public void render(float delta) {
        if (settings.isOpen()) {
            settings.handleInput();
            drawSettings();
            return;
        }
        if (confirmOverwrite) {
            if (handleOverwriteConfirmation()) {
                return;
            }
            drawConfirmation();
            return;
        }
        if (handleInput()) {
            return;
        }
        drawMenu();
    }

    private void drawMenu() {
        clear(0.06f, 0.05f, 0.09f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.titleFont.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Наследники глубин", 0, h * 0.75f, w, Align.center, false);
            for (int i = 0; i < ITEMS.length; i++) {
                boolean disabled = i == CONTINUE && !ctx.hasContinue();
                ctx.font.setColor(disabled ? Color.DARK_GRAY : i == selected ? Color.GOLD : Color.WHITE);
                String text = (i == selected ? "> " : "") + ITEMS[i];
                ctx.font.draw(ctx.batch, text, 0, h * 0.5f - i * 34f, w, Align.center, false);
            }
            if (ctx.saveMessage != null) {
                ctx.font.setColor(Color.SALMON);
                ctx.font.draw(ctx.batch, ctx.saveMessage, 0, 32, w, Align.center, false);
            }
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawConfirmation() {
        clear(0.09f, 0.06f, 0.04f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.titleFont.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Начать новую игру?", 0, h * 0.65f, w, Align.center, false);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Текущее сохранение будет перезаписано.",
                    0, h * 0.48f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Старый файл сохранится как meta.json.bak.",
                    0, h * 0.40f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Enter — подтвердить, Esc — отмена",
                    0, h * 0.22f, w, Align.center, false);
        });
    }

    private void drawSettings() {
        clear(0.05f, 0.05f, 0.07f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        settings.drawBackdrop(ctx.shapes, uiViewport.getCamera().combined, w, h);
        drawUi(() -> settings.draw(ctx.batch, ctx.font, ctx.titleFont, w, h));
    }

    /** @return true, если произошёл переход на другой экран */
    private boolean handleInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            moveSelection(1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            moveSelection(-1);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            switch (selected) {
                case 0 -> {
                    if (ctx.hasSaveFile()) {
                        confirmOverwrite = true;
                        return false;
                    }
                    return startNewGame();
                }
                case CONTINUE -> {
                    if (ctx.hasContinue()) {
                        ctx.continueGame();
                        game.goTo(GamePhase.HUB);
                        return true;
                    }
                }
                case SETTINGS -> settings.open();
                case 3 -> Gdx.app.exit();
                default -> { }
            }
        }
        return false;
    }

    private boolean handleOverwriteConfirmation() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            confirmOverwrite = false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            confirmOverwrite = false;
            return startNewGame();
        }
        return false;
    }

    private boolean startNewGame() {
        try {
            ctx.newGame();
            game.goTo(GamePhase.HUB);
            return true;
        } catch (SaveException e) {
            ctx.saveMessage = e.getMessage();
            return false;
        }
    }

    private void moveSelection(int delta) {
        int next = selected;
        do {
            next = (next + delta + ITEMS.length) % ITEMS.length;
        } while (next == CONTINUE && !ctx.hasContinue());
        selected = next;
    }
}
