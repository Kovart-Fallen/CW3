package com.heirs.game.screens;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.utils.viewport.Viewport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Проверяет, что fullscreen не добавляет полосы: высота мира та же, ширина расширяется. */
class BaseScreenViewportTest {

    private Graphics previousGraphics;
    private GL20 previousGl;
    private GL20 previousGl20;

    @BeforeAll
    static void loadNatives() {
        GdxNativesLoader.load();
    }

    @BeforeEach
    void stubGdx() {
        previousGraphics = Gdx.graphics;
        previousGl = Gdx.gl;
        previousGl20 = Gdx.gl20;
        Gdx.graphics = mock(Graphics.class);
        Gdx.gl = mock(GL20.class);
        Gdx.gl20 = Gdx.gl;
    }

    @AfterEach
    void restoreGdx() {
        Gdx.graphics = previousGraphics;
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl20;
    }

    @Test
    void fullHd_keepsWorldHeight_andExtendsWidthTo16by9() {
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = BaseScreen.createWorldViewport(320f, 240f, camera);

        viewport.update(1920, 1080, true);

        assertThat(viewport.getWorldHeight()).isEqualTo(240f);
        assertThat(viewport.getWorldWidth()).isCloseTo(426.666f, within(0.01f));
    }

    @Test
    void windowed16by10_alsoFillsWidthWithoutBars() {
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = BaseScreen.createWorldViewport(320f, 240f, camera);

        viewport.update(1024, 640, true);

        assertThat(viewport.getWorldHeight()).isEqualTo(240f);
        assertThat(viewport.getWorldWidth()).isCloseTo(384f, within(0.5f));
    }

    @Test
    void fourByThree_keepsBaseWorldSize() {
        OrthographicCamera camera = new OrthographicCamera();
        Viewport viewport = BaseScreen.createWorldViewport(320f, 240f, camera);

        viewport.update(1024, 768, true);

        assertThat(viewport.getWorldHeight()).isEqualTo(240f);
        assertThat(viewport.getWorldWidth()).isEqualTo(320f);
    }
}
