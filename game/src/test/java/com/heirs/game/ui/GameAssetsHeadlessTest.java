package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.loaders.resolvers.ClasspathFileHandleResolver;
import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.dungeon.Point;
import com.heirs.core.hub.HubWorld;
import com.heirs.core.hub.InteriorMap;
import com.heirs.game.hub.FreeMovement;
import com.heirs.game.hub.ShopType;
import java.util.HashSet;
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

        assertThat(hub.spawn().x()).isEqualTo(20);
        assertThat(hub.spawn().y()).isEqualTo(15);
        assertThat(hub.npcs()).hasSize(3);
    }

    @Test
    void hubSpawnPath_toPortal_isWalkable() {
        HubWorld hub = GameAssets.loadHub(Gdx.files.classpath("maps/hub.tmx"));
        FreeMovement movement = new FreeMovement(
                hub.map(), new HashSet<>(hub.npcs().keySet()), hub.spawn());

        for (int i = 0; i < 320; i++) {
            movement.move(1f, 0f, 0.05f);
        }
        for (int i = 0; i < 140; i++) {
            movement.move(0f, -1f, 0.05f);
        }

        assertThat(movement.cell()).isEqualTo(new Point(36, 10));
        assertThat(hub.portalTargetAt(movement.cell())).contains("dungeon");
    }

    @Test
    void shopInteriorsLoadFromClasspath_andMatchShopTypes() {
        for (ShopType shop : ShopType.values()) {
            InteriorMap interior = new InteriorMap(
                    GameAssets.loadMap(Gdx.files.classpath(shop.mapPath())));

            assertThat(interior.npcId()).as(shop.id()).isEqualTo(shop.id());
            assertThat(interior.map().width()).as(shop.id()).isEqualTo(shop.mapWidth());
            assertThat(interior.map().height()).as(shop.id()).isEqualTo(shop.mapHeight());
            assertThat(interior.props()).as(shop.id()).isNotEmpty();
        }
    }

    @Test
    void shopTmx_isReadableByLibGdxWithTileset() {
        TmxMapLoader loader = new TmxMapLoader(new ClasspathFileHandleResolver());
        for (ShopType shop : ShopType.values()) {
            TiledMap map = loader.load(shop.mapPath());
            try {
                assertThat(map.getProperties().get("width", Integer.class))
                        .as(shop.id()).isEqualTo(shop.mapWidth());
                assertThat(map.getLayers().get("ground")).as(shop.id()).isNotNull();
                assertThat(map.getLayers().get("collision").isVisible())
                        .as(shop.id() + ": collision не должен рисоваться").isFalse();
            } finally {
                map.dispose();
            }
        }
    }

    @Test
    void propSheetHasAllInteriorFurnitureSprites() {
        Texture sheet = new Texture(Gdx.files.classpath("sprites/hub_props.png"));
        try {
            var regions = PropSprites.regions(sheet);

            assertThat(regions).hasSize(PropSprites.KINDS.size());
            assertThat(regions.keySet()).contains(
                    "anvil", "cauldron", "counter", "table", "stool", "barrel",
                    "chest", "armor", "weapon_rack", "crystal_ball",
                    "bookshelf2", "bookshelf3", "bookshelf4", "table_cloth", "forge");
        } finally {
            sheet.dispose();
        }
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
            assertThat(font.getData().getGlyph('↑')).isNotNull();
            assertThat(font.getData().getGlyph('→')).isNotNull();
            assertThat(font.getData().scaleX).isEqualTo(1f / FontFactory.SUPERSAMPLE);
        } finally {
            font.dispose();
        }
    }
}
