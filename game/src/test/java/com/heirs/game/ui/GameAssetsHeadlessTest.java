package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.hub.HubWorld;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Headless-проверки загрузки реальных ассетов: карта хаба, диалог и шрифт с кириллицей. */
class GameAssetsHeadlessTest {

    private static final CountDownLatch READY = new CountDownLatch(1);

    @BeforeAll
    static void startGdx() throws InterruptedException {
        new HeadlessApplication(new ApplicationAdapter() {
            @Override
            public void create() {
                READY.countDown();
            }
        });
        assertThat(READY.await(10, TimeUnit.SECONDS)).isTrue();
        Gdx.gl = mock(GL20.class);
        Gdx.gl20 = Gdx.gl;
    }

    @AfterAll
    static void stopGdx() {
        Gdx.app.exit();
    }

    @Test
    void hubMapLoadsFromClasspath_andBuildsWorld() {
        HubWorld hub = GameAssets.loadHub(Gdx.files.classpath("maps/hub.tmx"));

        assertThat(hub.spawn().x()).isEqualTo(9);
        assertThat(hub.spawn().y()).isEqualTo(7);
        assertThat(hub.npcs()).hasSize(3);
    }

    @Test
    void dialogueLoadsFromClasspath() {
        DialogueTree tree = GameAssets.loadDialogue(
                Gdx.files.classpath("dialogues/blacksmith.json"));

        assertThat(tree.id()).isEqualTo("blacksmith");
        assertThat(tree.nodes()).containsKey("greet");
    }

    @Test
    void fontContainsCyrillicGlyphs() {
        BitmapFont font = FontFactory.create(Gdx.files.classpath("fonts/DejaVuSans.ttf"), 18);
        try {
            assertThat(font.getData().getGlyph('Ж')).isNotNull();
            assertThat(font.getData().getGlyph('ё')).isNotNull();
            assertThat(font.getData().scaleX).isEqualTo(1f / FontFactory.SUPERSAMPLE);
        } finally {
            font.dispose();
        }
    }
}
