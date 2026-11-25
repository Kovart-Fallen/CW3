package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.save.SaveException;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.MenuHit;
import com.heirs.game.ui.SettingsOverlay;

/**
 * Главное меню (FR-MENU-01..03): «Продолжить» активно только при валидном сохранении,
 * «Новая игра» при существующем файле требует подтверждения и делает meta.json.bak.
 */
public final class MainMenuScreen extends BaseScreen {

    private static final String[] ITEMS = {"Новая игра", "Продолжить", "Настройки", "Выход"};
    private static final int NEW_GAME = 0;
    private static final int CONTINUE = 1;
    private static final int SETTINGS = 2;
    private static final int QUIT = 3;
    private static final float ROW_HEIGHT = 34f;
    private static final float CONFIRM_SPACING = 40f;
    private static final float CONFIRM_ROW_HEIGHT = 34f;
    private static final int CONFIRM_YES = 0;
    private static final int CONFIRM_NO = 1;

    private final SettingsOverlay settings;
    private int selected;
    private int confirmationChoice;
    private boolean confirmOverwrite;

    public MainMenuScreen(HeirsGame game) {
        super(game, 640, 360);
        settings = new SettingsOverlay(ctx);
    }

    @Override
    public void render(float delta) {
        if (settings.isOpen()) {
            var mouse = pointerUi();
            settings.handleInput(
                    uiViewport.getWorldWidth(), uiViewport.getWorldHeight(),
                    mouse.x, mouse.y);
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
            ctx.titleFont.draw(ctx.batch, "Начать новую игру?", 0, h * 0.68f, w, Align.center, false);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Текущее сохранение будет перезаписано.",
                    0, h * 0.52f, w, Align.center, false);
            ctx.font.draw(ctx.batch, "Старый файл сохранится как meta.json.bak.",
                    0, h * 0.45f, w, Align.center, false);
            drawConfirmOption(CONFIRM_YES, "Да, начать", h * 0.30f, w);
            drawConfirmOption(CONFIRM_NO, "Отмена", h * 0.30f - CONFIRM_SPACING, w);
            ctx.font.setColor(Color.LIGHT_GRAY);
            ctx.font.draw(ctx.batch, "Enter/ЛКМ — подтвердить, Esc — отмена",
                    0, h * 0.12f, w, Align.center, false);
        });
    }

    private void drawConfirmOption(int index, String text, float topY, float width) {
        ctx.font.setColor(index == confirmationChoice ? Color.GOLD : Color.WHITE);
        String prefix = index == confirmationChoice ? "> " : "  ";
        ctx.font.draw(ctx.batch, prefix + text, 0, topY, width, Align.center, false);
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
            return activate(selected);
        }

        var mouse = pointerUi();
        int hovered = MenuHit.rowAt(
                mouse.x, mouse.y, uiViewport.getWorldWidth(),
                uiViewport.getWorldHeight() * 0.5f, ROW_HEIGHT, ROW_HEIGHT, ITEMS.length);
        if (hovered >= 0 && isEnabled(hovered)) {
            selected = hovered;
            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                return activate(hovered);
            }
        }
        return false;
    }

    private boolean activate(int index) {
        if (!isEnabled(index)) {
            return false;
        }
        return switch (index) {
            case NEW_GAME -> ctx.hasSaveFile() ? requestNewGame() : startNewGame();
            case CONTINUE -> {
                ctx.continueGame();
                game.goTo(GamePhase.HUB);
                yield true;
            }
            case SETTINGS -> {
                settings.open();
                yield false;
            }
            case QUIT -> {
                Gdx.app.exit();
                yield false;
            }
            default -> false;
        };
    }

    private boolean requestNewGame() {
        confirmOverwrite = true;
        confirmationChoice = CONFIRM_YES;
        return false;
    }

    private boolean isEnabled(int index) {
        return index != CONTINUE || ctx.hasContinue();
    }

    private boolean handleOverwriteConfirmation() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            confirmOverwrite = false;
            return false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)
                || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            confirmationChoice = confirmationChoice == CONFIRM_YES ? CONFIRM_NO : CONFIRM_YES;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            return activateConfirmation(confirmationChoice);
        }

        var mouse = pointerUi();
        float height = uiViewport.getWorldHeight();
        int hovered = MenuHit.rowAt(
                mouse.x, mouse.y, uiViewport.getWorldWidth(),
                height * 0.30f, CONFIRM_SPACING, CONFIRM_ROW_HEIGHT, 2);
        if (hovered >= 0) {
            confirmationChoice = hovered;
            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                return activateConfirmation(hovered);
            }
        }
        return false;
    }

    private boolean activateConfirmation(int choice) {
        if (choice == CONFIRM_NO) {
            confirmOverwrite = false;
            return false;
        }
        confirmOverwrite = false;
        return startNewGame();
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
