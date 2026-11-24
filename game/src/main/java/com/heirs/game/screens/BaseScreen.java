package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.heirs.game.GameContext;
import com.heirs.game.HeirsGame;

/**
 * Базовый экран: мировая камера с фиксированным виртуальным размером (FitViewport) и отдельная
 * пиксельная камера для интерфейса (ScreenViewport), чтобы текст не расплывался при масштабировании.
 */
public abstract class BaseScreen extends ScreenAdapter {

    private static final float UI_REFERENCE_HEIGHT = 720f;
    private static final float MAX_UI_SCALE = 2f;

    protected final HeirsGame game;
    protected final GameContext ctx;
    protected final OrthographicCamera worldCamera = new OrthographicCamera();
    protected final Viewport worldViewport;
    protected final ScreenViewport uiViewport = new ScreenViewport();

    protected BaseScreen(HeirsGame game, float worldWidth, float worldHeight) {
        this.game = game;
        this.ctx = game.ctx();
        this.worldViewport = new FitViewport(worldWidth, worldHeight, worldCamera);
    }

    @Override
    public void show() {
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        worldViewport.update(width, height, true);
        float uiScale = Math.max(1f, Math.min(MAX_UI_SCALE, height / UI_REFERENCE_HEIGHT));
        uiViewport.setUnitsPerPixel(1f / uiScale);
        uiViewport.update(width, height, true);
    }

    protected void clear(float r, float g, float b) {
        Gdx.gl.glClearColor(r, g, b, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    /** Рисует интерфейс в пиксельных координатах окна (начало — левый нижний угол). */
    protected void drawUi(Runnable drawing) {
        uiViewport.apply();
        ctx.batch.setProjectionMatrix(uiViewport.getCamera().combined);
        ctx.batch.begin();
        drawing.run();
        ctx.batch.end();
    }
}
