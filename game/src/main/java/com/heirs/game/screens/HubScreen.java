package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.map.HubMapValidator;
import com.heirs.core.map.MapData;
import com.heirs.core.map.MapObject;
import com.heirs.core.map.TmxMapParser;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.Labels;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Хаб: карта рисуется libGDX из maps/hub.tmx, а объекты (spawn, npc, portal) читаются логикой
 * из того же файла через TmxMapParser. Пока это «витрина»: движение героя, диалоги и портал — этап 8–9.
 */
public final class HubScreen extends BaseScreen {

    private static final String MAP_PATH = "maps/hub.tmx";
    private static final float VIEW_W = 20 * 16;     // 20 тайлов по 16 px
    private static final float VIEW_H = 15 * 16;

    private final TiledMap tiledMap;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final MapData data;

    public HubScreen(HeirsGame game) {
        super(game, VIEW_W, VIEW_H);
        data = loadMapData();
        List<String> errors = HubMapValidator.validate(data);
        if (!errors.isEmpty()) {
            throw new IllegalStateException("Некорректная карта хаба: " + errors);   // TODO этап 9: показать в UI
        }
        tiledMap = new TmxMapLoader().load(MAP_PATH);
        mapRenderer = new OrthogonalTiledMapRenderer(tiledMap, ctx.batch);
    }

    private static MapData loadMapData() {
        try (InputStream in = Gdx.files.internal(MAP_PATH).read()) {
            return TmxMapParser.parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.goTo(GamePhase.MAIN_MENU);                  // TODO: автосохранение (этап 7)
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {  // временно: вместо входа в портал
            ctx.session.startRun();
            game.goTo(GamePhase.DUNGEON);
            return;
        }

        clear(0.04f, 0.04f, 0.07f);
        worldViewport.apply();
        mapRenderer.setView(worldCamera);
        mapRenderer.render();
        drawMarkers();

        var meta = ctx.session.meta();
        var heir = meta.heir();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            String who = heir == null ? "—" : heir.name() + " (" + Labels.heroClass(heir.heroClass())
                    + ", " + Labels.ability(heir.ability()) + ")";
            ctx.font.draw(ctx.batch, "Наследник: " + who, 12, uiViewport.getWorldHeight() - 10);
            ctx.font.draw(ctx.batch, "Поколение: " + meta.generation() + "   Казна: " + meta.gold()
                    + "   Лучшая глубина: " + meta.bestDepth(), 12, uiViewport.getWorldHeight() - 34);
            ctx.font.draw(ctx.batch, "Enter — в подземелье (временно), Esc — в меню", 12, 28);
        });
    }

    /** Цветные маркеры объектов карты. В Tiled ось Y вниз, в libGDX — вверх. */
    private void drawMarkers() {
        float mapHeightPx = data.height() * data.tileHeight();
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Filled);
        for (MapObject o : data.objects()) {
            ctx.shapes.setColor(switch (o.type()) {
                case "spawn" -> Color.GREEN;
                case "npc" -> Color.CYAN;
                case "portal" -> Color.GOLD;
                default -> Color.MAGENTA;
            });
            ctx.shapes.circle((float) o.x(), mapHeightPx - (float) o.y(), 5f);
        }
        ctx.shapes.end();
    }

    @Override
    public void dispose() {
        mapRenderer.dispose();
        tiledMap.dispose();
    }
}
