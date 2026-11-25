package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import com.heirs.game.GameContext;
import com.heirs.game.settings.GameSettings;

/**
 * Общее окно настроек для главного меню и паузы. Управление: стрелки вверх/вниз — выбор,
 * влево/вправо — изменение, Enter — переключить/сбросить, Esc — закрыть; мышь — наведение и клик.
 */
public final class SettingsOverlay {

    private static final int FULLSCREEN = 0;
    private static final int CAMERA = 1;
    private static final int BACK = 2;
    private static final int ITEMS = 3;

    private final GameContext ctx;
    private boolean open;
    private int selected;

    public SettingsOverlay(GameContext ctx) {
        this.ctx = ctx;
    }

    public boolean isOpen() {
        return open;
    }

    public void open() {
        open = true;
        selected = 0;
    }

    public void close() {
        open = false;
    }

    /** @return true, если окно осталось открытым */
    public boolean handleInput(float width, float height, float mouseX, float mouseY) {
        if (!open) {
            return false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            close();
            return false;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = (selected + ITEMS - 1) % ITEMS;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = (selected + 1) % ITEMS;
        }

        float rowHeight = 40f;
        float rowX = width / 2f - 220f;
        int hovered = -1;
        for (int i = 0; i < ITEMS; i++) {
            float top = height * (0.60f - i * 0.08f);
            if (UiLayout.contains(mouseX, mouseY, rowX, top - 36f, 440f, rowHeight)) {
                hovered = i;
            }
        }
        if (hovered >= 0) {
            selected = hovered;
        }
        boolean clicked = hovered >= 0 && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);

        if (selected == FULLSCREEN
                && (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.LEFT)
                || Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)
                || clicked)) {
            ctx.settings.toggleFullscreen();
            ctx.settings.applyDisplayMode();
        }
        if (selected == CAMERA) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT)) {
                ctx.settings.adjustCameraZoom(-GameSettings.CAMERA_ZOOM_STEP);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT)) {
                ctx.settings.adjustCameraZoom(GameSettings.CAMERA_ZOOM_STEP);
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || clicked) {
                ctx.settings.setCameraZoom(GameSettings.DEFAULT_CAMERA_ZOOM);
            }
        }
        if (selected == BACK && (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || clicked)) {
            close();
            return false;
        }
        return open;
    }

    public void drawBackdrop(ShapeRenderer shapes, Matrix4 projection, float width, float height) {
        shapes.setProjectionMatrix(projection);
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(0f, 0f, 0f, 0.86f);
        shapes.rect(0, 0, width, height);
        shapes.end();
        shapes.setColor(Color.WHITE);
    }

    public void draw(
            SpriteBatch batch, BitmapFont font, BitmapFont smallFont, BitmapFont title,
            float width, float height) {
        ctx.ui.panel(batch, width / 2f - 250f, height * 0.24f, 500f, height * 0.58f);
        title.setColor(Color.WHITE);
        title.draw(batch, "Настройки", 0, height * 0.74f, width, Align.center, false);

        drawRow(batch, font, width, height * 0.60f, "gear", "Полный экран",
                ctx.settings.fullscreen() ? "Вкл" : "Выкл", selected == FULLSCREEN);
        drawRow(batch, font, width, height * 0.52f, "map", "Дистанция камеры",
                Math.round(ctx.settings.cameraZoom() * 100f) + "%", selected == CAMERA);
        drawRow(batch, font, width, height * 0.44f, "door", "Назад", null, selected == BACK);

        smallFont.setColor(UiSkin.MUTED);
        smallFont.draw(batch,
                "Стрелки/мышь — выбор · Enter/ЛКМ — изменить/сброс",
                0, height * 0.30f, width, Align.center, false);
        smallFont.draw(batch,
                "Esc — назад · колесо мыши в подземелье — камера",
                0, height * 0.265f, width, Align.center, false);
        font.setColor(Color.WHITE);
    }

    private void drawRow(
            SpriteBatch batch, BitmapFont font, float width, float topY,
            String icon, String label, String value, boolean active) {
        float x = width / 2f - 220f;
        float y = topY - 36f;
        ctx.ui.button(batch, x, y, 440f, 40f,
                active ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
        ctx.ui.icon(batch, icon, x + 12f, y + 10f, 20f);
        font.setColor(active ? UiSkin.GOLD : Color.WHITE);
        font.draw(batch, label, x + 44f, y + 27f);
        if (value != null) {
            font.draw(batch, value, x, y + 27f, 428f, Align.right, false);
        }
        font.setColor(Color.WHITE);
    }
}
