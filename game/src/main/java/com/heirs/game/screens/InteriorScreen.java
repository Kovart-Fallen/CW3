package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.dungeon.Point;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.hub.InteriorMap;
import com.heirs.core.meta.HeroClass;
import com.heirs.game.HeirsGame;
import com.heirs.game.hub.FreeMovement;
import com.heirs.game.hub.ShopType;
import com.heirs.game.sprites.ActorSprite;
import com.heirs.game.ui.DialogueOverlay;
import com.heirs.game.ui.GameAssets;
import com.heirs.game.ui.Labels;
import com.heirs.game.ui.UiSkin;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Интерьер лавки (отдельная локация): тайловая комната, NPC за прилавком, мебель,
 * диалог по E и выход через дверь внизу или Esc. Возврат — в хаб к той же двери.
 */
public final class InteriorScreen extends BaseScreen {

    private static final int TILE = 16;
    private static final float VIEW_W = 22 * 16;
    private static final float VIEW_H = 13 * 16;
    private static final float MOVE_SPEED = 3.2f;
    private static final float ACTOR_FEET_OFFSET = 8f;
    private static final float NPC_DRAW_SIZE = 24f;
    private static final Color NPC_HINT = Color.valueOf("9be36b");

    private final ShopType shop;
    private final InteriorMap interior;
    private final FreeMovement movement;
    private final TiledMap tiledMap;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final ActorSprite heroSprite;
    private final Map<String, TextureRegion> npcRegions;
    private final Texture npcSheet;
    private final Map<String, TextureRegion> propRegions;
    private final Texture propSheet;
    private final DialogueOverlay dialogue;

    private String error;
    private String notice;
    private int heroFacing = 1;
    private boolean heroMoving;
    private float stateTime;

    public InteriorScreen(HeirsGame game) {
        super(game, VIEW_W, VIEW_H);
        ShopType selected = ctx.interiorTarget;
        if (selected == null) {
            throw new IllegalStateException("interior target is not selected");
        }
        shop = selected;

        InteriorMap loadedInterior = null;
        FreeMovement loadedMovement = null;
        TiledMap loadedMap = null;
        OrthogonalTiledMapRenderer loadedRenderer = null;
        ActorSprite loadedHero = null;
        Texture loadedNpcSheet = null;
        Texture loadedPropSheet = null;
        Map<String, TextureRegion> loadedNpcRegions = Map.of();
        Map<String, TextureRegion> loadedPropRegions = Map.of();
        try {
            loadedInterior = new InteriorMap(
                    GameAssets.loadMap(Gdx.files.internal(selected.mapPath())));
            Set<Point> blocked = new HashSet<>();
            blocked.add(loadedInterior.npcCell());
            for (var prop : loadedInterior.props()) {
                blocked.add(new Point(
                        loadedInterior.map().tileX(prop),
                        loadedInterior.map().tileY(prop)));
            }
            loadedMovement = new FreeMovement(
                    loadedInterior.map(), blocked, loadedInterior.spawn());
            loadedMap = new TmxMapLoader().load(selected.mapPath());
            loadedRenderer = new OrthogonalTiledMapRenderer(loadedMap, ctx.batch);

            HeroClass heroClass = ctx.session.meta().heir() == null
                    ? HeroClass.WARRIOR
                    : ctx.session.meta().heir().heroClass();
            loadedHero = new ActorSprite(heroSheet(heroClass));
            loadedNpcSheet = new Texture(Gdx.files.internal("sprites/hub_npcs.png"));
            loadedNpcSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            loadedPropSheet = new Texture(Gdx.files.internal("sprites/hub_props.png"));
            loadedPropSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            loadedNpcRegions = Map.of(
                    "blacksmith", new TextureRegion(loadedNpcSheet, 0, 0, 32, 32),
                    "alchemist", new TextureRegion(loadedNpcSheet, 32, 0, 32, 32),
                    "keeper", new TextureRegion(loadedNpcSheet, 64, 0, 32, 32));
            loadedPropRegions = Map.of(
                    "anvil", new TextureRegion(loadedPropSheet, 0, 0, 16, 16),
                    "cauldron", new TextureRegion(loadedPropSheet, 16, 0, 16, 16),
                    "potion_shelf", new TextureRegion(loadedPropSheet, 32, 0, 16, 16),
                    "bookshelf", new TextureRegion(loadedPropSheet, 48, 0, 16, 16),
                    "cabinet", new TextureRegion(loadedPropSheet, 64, 0, 16, 16),
                    "counter", new TextureRegion(loadedPropSheet, 80, 0, 16, 16));
        } catch (RuntimeException e) {
            error = e.getMessage();
        }
        interior = loadedInterior;
        movement = loadedMovement;
        tiledMap = loadedMap;
        mapRenderer = loadedRenderer;
        heroSprite = loadedHero;
        npcRegions = loadedNpcRegions;
        npcSheet = loadedNpcSheet;
        propRegions = loadedPropRegions;
        propSheet = loadedPropSheet;
        dialogue = new DialogueOverlay(ctx, loadedNpcRegions);
    }

    @Override
    public void render(float delta) {
        if (error != null) {
            renderError();
            return;
        }
        stateTime += delta;
        if (dialogue.isOpen()) {
            var mouse = pointerUi();
            dialogue.handleInput(uiViewport.getWorldWidth(), mouse.x, mouse.y);
        } else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                leaveInterior();
                return;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
                openNearbyDialogue();
            } else {
                moveHero(delta);
                if (game.getScreen() != this) {
                    return;
                }
            }
        }

        heroSprite.update(delta);
        updateCamera();
        clear(0.04f, 0.03f, 0.02f);
        drawWorld();
        drawHud();
        if (dialogue.isOpen()) {
            float width = uiViewport.getWorldWidth();
            drawUi(() -> dialogue.draw(width));
        }
    }

    private void moveHero(float delta) {
        float dx = 0f;
        float dy = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            dx -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            dx += 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            dy -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            dy += 1f;
        }
        if (dx == 0f && dy == 0f) {
            heroMoving = false;
            return;
        }
        float previousX = movement.x();
        float previousY = movement.y();
        movement.move(dx, dy, MOVE_SPEED * Math.min(delta, 0.05f));
        heroMoving = Math.abs(movement.x() - previousX) > 0.0001f
                || Math.abs(movement.y() - previousY) > 0.0001f;
        if (dx < 0f) {
            heroFacing = -1;
        } else if (dx > 0f) {
            heroFacing = 1;
        }
        if (interior.isExit(movement.cell())) {
            leaveInterior();
        }
    }

    private void openNearbyDialogue() {
        if (!nearNpc()) {
            return;
        }
        try {
            DialogueTree tree = GameAssets.loadDialogue(
                    Gdx.files.internal("dialogues/" + interior.npcId() + ".json"));
            dialogue.open(tree, interior.npcId(), ctx.session.meta());
            heroMoving = false;
            notice = null;
        } catch (RuntimeException e) {
            notice = "Не удалось открыть диалог: " + e.getMessage();
        }
    }

    private boolean nearNpc() {
        for (Point neighbour : movement.cell().neighbors4()) {
            if (neighbour.equals(interior.npcCell())) {
                return true;
            }
        }
        return false;
    }

    private void leaveInterior() {
        ctx.interiorTarget = null;
        game.goTo(GamePhase.HUB);
    }

    private void updateCamera() {
        float halfW = worldViewport.getWorldWidth() / 2f;
        float halfH = worldViewport.getWorldHeight() / 2f;
        float mapW = interior.map().width() * TILE;
        float mapH = interior.map().height() * TILE;
        float x = movement.x() * TILE;
        float y = (interior.map().height() - movement.y()) * TILE;
        worldCamera.position.set(clampAxis(x, halfW, mapW), clampAxis(y, halfH, mapH), 0f);
        worldCamera.update();
    }

    /** Меньшая комната целиком центрируется в окне; большая следует за героем, не выходя за край. */
    private static float clampAxis(float position, float half, float mapSize) {
        if (mapSize <= 2f * half) {
            return mapSize / 2f;
        }
        return Math.max(half, Math.min(mapSize - half, position));
    }

    private void drawWorld() {
        worldViewport.apply();
        mapRenderer.setView(worldCamera);
        mapRenderer.render();

        List<Drawable> drawables = drawables();
        drawActorShadows(drawables);

        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        ctx.batch.setColor(Color.WHITE);
        for (Drawable drawable : drawables) {
            ctx.batch.draw(drawable.region(), drawable.drawX(), drawable.drawY(),
                    drawable.size(), drawable.size());
        }
        ctx.batch.end();
    }

    private List<Drawable> drawables() {
        List<Drawable> drawables = new ArrayList<>();
        float mapHeight = interior.map().height();
        TextureRegion npcRegion = npcRegions.get(interior.npcId());
        if (npcRegion != null) {
            float x = interior.npcCell().x() + 0.5f;
            float y = interior.npcCell().y() + 0.5f;
            drawables.add(new Drawable(npcRegion, x * TILE - NPC_DRAW_SIZE / 2f,
                    (mapHeight - y) * TILE - ACTOR_FEET_OFFSET, NPC_DRAW_SIZE, y, true));
        }
        TextureRegion heroFrame = heroSprite.frame(
                heroMoving, false, 0f, heroFacing < 0);
        drawables.add(new Drawable(heroFrame, movement.x() * TILE - 16f,
                (mapHeight - movement.y()) * TILE - ACTOR_FEET_OFFSET,
                32f, movement.y(), true));
        for (var prop : interior.props()) {
            String kind = prop.property(InteriorMap.PROP_KIND);
            TextureRegion region = kind == null ? null : propRegions.get(kind);
            if (region == null) {
                continue;
            }
            int x = interior.map().tileX(prop);
            int y = interior.map().tileY(prop);
            drawables.add(new Drawable(region, x * TILE, (mapHeight - 1 - y) * TILE,
                    16f, y + 0.5f, false));
        }
        drawables.sort(Comparator.comparingDouble(Drawable::sortY));
        return drawables;
    }

    private void drawActorShadows(List<Drawable> drawables) {
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Filled);
        ctx.shapes.setColor(0f, 0f, 0f, 0.35f);
        for (Drawable drawable : drawables) {
            if (!drawable.actor()) {
                continue;
            }
            float centerX = drawable.drawX() + drawable.size() / 2f;
            ctx.shapes.ellipse(centerX - 8f, drawable.drawY() - 1f, 16f, 4f);
        }
        ctx.shapes.end();
        ctx.shapes.setColor(Color.WHITE);
    }

    private void drawHud() {
        var meta = ctx.session.meta();
        var heir = meta.heir();
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.ui.panel(ctx.batch, 10f, height - 130f, 440f, 122f);
            String heroClass = heir == null ? "—" : Labels.heroClass(heir.heroClass());
            String ability = heir == null ? "—" : Labels.ability(heir.ability());
            ctx.ui.slot(ctx.batch, 16f, height - 112f, 54f);
            ctx.ui.icon(ctx.batch,
                    heir == null ? "sword" : switch (heir.heroClass()) {
                        case WARRIOR -> "sword";
                        case ARCHER -> "bow";
                        case MAGE -> "staff";
                    },
                    23f, height - 105f, 40f);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, heir == null ? "Наследник" : heir.name(), 76f, height - 24f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, heroClass + " · " + ability, 76f, height - 46f);
            ctx.smallFont.draw(ctx.batch,
                    "Черта: " + (heir == null ? "—" : Labels.trait(heir.trait())),
                    76f, height - 64f);
            drawMeta("coin", String.valueOf(meta.gold()), 76f, height - 96f);
            drawMeta("gem", "поколение " + meta.generation(), 178f, height - 96f);
            drawMeta("stairs", "глубина " + meta.bestDepth(), 330f, height - 96f);

            ctx.ui.panel(ctx.batch, width - 340f, height - 54f, 330f, 40f);
            ctx.font.setColor(UiSkin.GOLD);
            ctx.font.draw(ctx.batch, shop.displayName(),
                    width - 340f, height - 27f, 330f, Align.center, false);

            if (!dialogue.isOpen() && nearNpc()) {
                ctx.ui.panel(ctx.batch, width / 2f - 220f, 42f, 440f, 34f);
                ctx.smallFont.setColor(NPC_HINT);
                ctx.smallFont.draw(ctx.batch, "E — поговорить: " + shop.npcName(),
                        0, 65f, width, Align.center, false);
            }
            if (notice != null) {
                ctx.ui.panel(ctx.batch, width / 2f - 230f, 84f, 460f, 32f);
                ctx.smallFont.setColor(UiSkin.DANGER);
                ctx.smallFont.draw(ctx.batch, notice, 0, 106f, width, Align.center, false);
            }

            if (!dialogue.isOpen()) {
                ctx.ui.panel(ctx.batch, 10f, 8f, width - 20f, 24f);
                ctx.smallFont.setColor(UiSkin.MUTED);
                ctx.smallFont.draw(ctx.batch,
                        "WASD/стрелки — движение · E — диалог · Esc/дверь — выйти",
                        0, 25f, width, Align.center, false);
            }
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawMeta(String icon, String value, float x, float topY) {
        ctx.ui.icon(ctx.batch, icon, x, topY - 17f, 18f);
        ctx.smallFont.setColor(UiSkin.MUTED);
        ctx.smallFont.draw(ctx.batch, value, x + 23f, topY);
    }

    private void renderError() {
        clear(0.12f, 0.03f, 0.03f);
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Ошибка интерьера " + shop.displayName() + ":",
                    32, uiViewport.getWorldHeight() - 40);
            ctx.font.draw(ctx.batch, String.valueOf(error), 32, uiViewport.getWorldHeight() - 70);
            ctx.font.draw(ctx.batch, "Esc — вернуться в хаб", 32, 40);
        });
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            leaveInterior();
        }
    }

    private static String heroSheet(HeroClass heroClass) {
        return switch (heroClass) {
            case WARRIOR -> "sprites/characters/warrior.png";
            case ARCHER -> "sprites/characters/archer.png";
            case MAGE -> "sprites/characters/mage.png";
        };
    }

    @Override
    public void dispose() {
        if (mapRenderer != null) {
            mapRenderer.dispose();
        }
        if (tiledMap != null) {
            tiledMap.dispose();
        }
        if (heroSprite != null) {
            heroSprite.dispose();
        }
        if (npcSheet != null) {
            npcSheet.dispose();
        }
        if (propSheet != null) {
            propSheet.dispose();
        }
    }

    private record Drawable(TextureRegion region, float drawX, float drawY,
                            float size, float sortY, boolean actor) {
    }
}
