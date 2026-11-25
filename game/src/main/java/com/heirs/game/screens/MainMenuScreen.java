package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.save.SaveException;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.SettingsOverlay;
import com.heirs.game.ui.UiLayout;
import com.heirs.game.ui.UiSkin;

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
    private static final float BUTTON_WIDTH = 320f;
    private static final float BUTTON_HEIGHT = 44f;
    private static final float BUTTON_GAP = 10f;
    private static final float CONFIRM_BUTTON_WIDTH = 180f;
    private static final float CONFIRM_BUTTON_HEIGHT = 42f;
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
            ctx.ui.background(ctx.batch, w, h);
            ctx.ui.panel(ctx.batch, w / 2f - 280f, h * 0.70f, 560f, 112f);
            drawShadowed(ctx.titleFont, "Наследники глубин", h * 0.79f, w, UiSkin.GOLD);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "рогалик о наследниках подземелья",
                    0, h * 0.73f, w, Align.center, false);

            float panelY = buttonTop(3) - BUTTON_HEIGHT - 24f;
            ctx.ui.panel(ctx.batch, w / 2f - 200f, panelY, 400f,
                    buttonTop(0) + 10f - panelY);
            for (int i = 0; i < ITEMS.length; i++) {
                boolean disabled = i == CONTINUE && !ctx.hasContinue();
                UiSkin.ButtonStyle style = disabled ? UiSkin.ButtonStyle.DISABLED
                        : i == selected ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL;
                ctx.ui.button(ctx.batch, ctx.font, buttonLeft(),
                        buttonTop(i) - BUTTON_HEIGHT, BUTTON_WIDTH, BUTTON_HEIGHT,
                        ITEMS[i], itemIcon(i), style);
            }
            if (ctx.saveMessage != null) {
                ctx.smallFont.setColor(UiSkin.DANGER);
                ctx.smallFont.draw(ctx.batch, ctx.saveMessage, 0, panelY - 12f, w, Align.center, false);
            }
            ctx.ui.panel(ctx.batch, w / 2f - 330f, 24f, 660f, 30f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch,
                    "Стрелки/мышь — выбор, Enter/ЛКМ — подтвердить",
                    0, 46f, w, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawShadowed(BitmapFont font,
                              String text, float topY, float width, Color color) {
        font.setColor(0f, 0f, 0f, 0.65f);
        font.draw(ctx.batch, text, 2, topY - 2, width, Align.center, false);
        font.setColor(color);
        font.draw(ctx.batch, text, 0, topY, width, Align.center, false);
    }

    private static String itemIcon(int index) {
        return switch (index) {
            case NEW_GAME -> "sword";
            case CONTINUE -> "clock";
            case SETTINGS -> "gear";
            default -> "door";
        };
    }

    private float buttonLeft() {
        return uiViewport.getWorldWidth() / 2f - BUTTON_WIDTH / 2f;
    }

    private float buttonTop(int index) {
        return uiViewport.getWorldHeight() * 0.55f
                - index * (BUTTON_HEIGHT + BUTTON_GAP);
    }

    private boolean buttonContains(int index, float x, float y) {
        return UiLayout.contains(x, y, buttonLeft(), buttonTop(index) - BUTTON_HEIGHT,
                BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private void drawConfirmation() {
        clear(0.09f, 0.06f, 0.04f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.ui.background(ctx.batch, w, h);
            ctx.ui.panel(ctx.batch, w / 2f - 300f, h / 2f - 150f, 600f, 300f);
            drawShadowed(ctx.titleFont, "Начать новую игру?", h * 0.64f, w, Color.WHITE);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Текущее сохранение будет перезаписано.",
                    0, h * 0.54f, w, Align.center, false);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Старый файл сохранится как meta.json.bak.",
                    0, h * 0.49f, w, Align.center, false);
            drawConfirmButton(CONFIRM_YES, "Да, начать", "check", w / 2f - 200f);
            drawConfirmButton(CONFIRM_NO, "Отмена", "cross", w / 2f + 20f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Enter/ЛКМ — подтвердить, Esc — отмена",
                    0, h * 0.17f, w, Align.center, false);
        });
    }

    private void drawConfirmButton(int index, String text, String icon, float x) {
        UiSkin.ButtonStyle style = index == confirmationChoice
                ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL;
        ctx.ui.button(ctx.batch, ctx.font, x, confirmButtonY(), CONFIRM_BUTTON_WIDTH,
                CONFIRM_BUTTON_HEIGHT, text, icon, style);
    }

    private float confirmButtonY() {
        return uiViewport.getWorldHeight() / 2f - 70f;
    }

    private void drawSettings() {
        clear(0.05f, 0.05f, 0.07f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> ctx.ui.background(ctx.batch, w, h));
        settings.drawBackdrop(ctx.shapes, uiViewport.getCamera().combined, w, h);
        drawUi(() -> settings.draw(ctx.batch, ctx.font, ctx.smallFont, ctx.titleFont, w, h));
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
        for (int i = 0; i < ITEMS.length; i++) {
            if (isEnabled(i) && buttonContains(i, mouse.x, mouse.y)) {
                selected = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    return activate(i);
                }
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
        float width = uiViewport.getWorldWidth();
        float y = confirmButtonY();
        int hovered = -1;
        if (UiLayout.contains(mouse.x, mouse.y,
                width / 2f - 200f, y, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT)) {
            hovered = CONFIRM_YES;
        } else if (UiLayout.contains(mouse.x, mouse.y,
                width / 2f + 20f, y, CONFIRM_BUTTON_WIDTH, CONFIRM_BUTTON_HEIGHT)) {
            hovered = CONFIRM_NO;
        }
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
