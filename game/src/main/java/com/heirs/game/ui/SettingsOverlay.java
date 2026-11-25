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

        float rowHeight = height * 0.08f;
        int hovered = MenuHit.rowAt(
                mouseX, mouseY, width, height * 0.60f, rowHeight, rowHeight, ITEMS);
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
            SpriteBatch batch, BitmapFont font, BitmapFont title,
            float width, float height) {
        title.setColor(Color.WHITE);
        title.draw(batch, "Настройки", 0, height * 0.78f, width, Align.center, false);

        font.setColor(selected == FULLSCREEN ? Color.GOLD : Color.WHITE);
        font.draw(batch,
                (selected == FULLSCREEN ? "> " : "  ") + "Полный экран: "
                        + (ctx.settings.fullscreen() ? "Вкл" : "Выкл"),
                0, height * 0.60f, width, Align.center, false);

        font.setColor(selected == CAMERA ? Color.GOLD : Color.WHITE);
        font.draw(batch,
                (selected == CAMERA ? "> " : "  ") + "Дистанция камеры: "
                        + Math.round(ctx.settings.cameraZoom() * 100f) + "%",
                0, height * 0.52f, width, Align.center, false);

        font.setColor(selected == BACK ? Color.GOLD : Color.WHITE);
        font.draw(batch, (selected == BACK ? "> " : "  ") + "Назад",
                0, height * 0.44f, width, Align.center, false);

        font.setColor(Color.LIGHT_GRAY);
        font.draw(batch,
                "Стрелки или мышь — выбор, влево/вправо — изменить, Enter/ЛКМ — переключить/сброс, Esc — назад\n"
                        + "колесо мыши в подземелье — приблизить/отдалить камеру",
                0, height * 0.20f, width, Align.center, false);
        font.setColor(Color.WHITE);
    }
}
