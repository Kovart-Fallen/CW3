package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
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
import com.heirs.game.ui.PropSprites;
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
    private static final float MOVE_SPEED = 3.2f;
    private static final float ACTOR_FEET_OFFSET = 8f;
    private static final float NPC_DRAW_SIZE = 24f;
    private static final int TORCH_GID = 30;
    private static final float WALL_SHADOW_DEPTH = 14f;
    private static final Color NPC_HINT = Color.valueOf("9be36b");
    private static final Color WALL_SHADOW = new Color(0f, 0f, 0f, 0.24f);
    private static final Color CLEAR = new Color(0f, 0f, 0f, 0f);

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
    private final Texture warmGlow;
    private final Texture coolGlow;
    private final DialogueOverlay dialogue;

    private String error;
    private String notice;
    private int heroFacing = 1;
    private boolean heroMoving;
    private float stateTime;

    public InteriorScreen(HeirsGame game) {
        super(game, requireShop(game).worldWidth(), requireShop(game).worldHeight());
        shop = requireShop(game);

        InteriorMap loadedInterior = null;
        FreeMovement loadedMovement = null;
        TiledMap loadedMap = null;
        OrthogonalTiledMapRenderer loadedRenderer = null;
        ActorSprite loadedHero = null;
        Texture loadedNpcSheet = null;
        Texture loadedPropSheet = null;
        Texture loadedWarmGlow = null;
        Texture loadedCoolGlow = null;
        Map<String, TextureRegion> loadedNpcRegions = Map.of();
        Map<String, TextureRegion> loadedPropRegions = Map.of();
        try {
            loadedInterior = new InteriorMap(
                    GameAssets.loadMap(Gdx.files.internal(shop.mapPath())));
            Set<Point> blocked = new HashSet<>();
            blocked.add(loadedInterior.npcCell());
            for (var prop : loadedInterior.props()) {
                blocked.add(new Point(
                        loadedInterior.map().tileX(prop),
                        loadedInterior.map().tileY(prop)));
            }
            loadedMovement = new FreeMovement(
                    loadedInterior.map(), blocked, loadedInterior.spawn());
            loadedMap = new TmxMapLoader().load(shop.mapPath());
            loadedRenderer = new OrthogonalTiledMapRenderer(loadedMap, ctx.batch);

            HeroClass heroClass = ctx.session.meta().heir() == null
                    ? HeroClass.WARRIOR
                    : ctx.session.meta().heir().heroClass();
            loadedHero = new ActorSprite(heroSheet(heroClass));
            loadedNpcSheet = new Texture(Gdx.files.internal("sprites/hub_npcs.png"));
            loadedNpcSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            loadedPropSheet = new Texture(Gdx.files.internal("sprites/hub_props.png"));
            loadedPropSheet.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            loadedWarmGlow = new Texture(Gdx.files.internal("sprites/glow_warm.png"));
            loadedWarmGlow.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            loadedCoolGlow = new Texture(Gdx.files.internal("sprites/glow_cool.png"));
            loadedCoolGlow.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            loadedNpcRegions = Map.of(
                    "blacksmith", new TextureRegion(loadedNpcSheet, 0, 0, 32, 32),
                    "alchemist", new TextureRegion(loadedNpcSheet, 32, 0, 32, 32),
                    "keeper", new TextureRegion(loadedNpcSheet, 64, 0, 32, 32));
            loadedPropRegions = PropSprites.regions(loadedPropSheet);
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
        warmGlow = loadedWarmGlow;
        coolGlow = loadedCoolGlow;
        dialogue = new DialogueOverlay(ctx, loadedNpcRegions);
    }

    private static ShopType requireShop(HeirsGame game) {
        ShopType shop = game.ctx().interiorTarget;
        if (shop == null) {
            throw new IllegalStateException("interior target is not selected");
        }
        return shop;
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
        x = Math.max(halfW, Math.min(mapW - halfW, x));
        y = Math.max(halfH, Math.min(mapH - halfH, y));
        worldCamera.position.set(x, y, 0f);
        worldCamera.update();
    }

    private void drawWorld() {
        worldViewport.apply();
        mapRenderer.setView(worldCamera);
        mapRenderer.render();
        drawWallShadows();

        List<Drawable> drawables = drawables();
        drawShadows(drawables);

        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        ctx.batch.setColor(Color.WHITE);
        for (Drawable drawable : drawables) {
            ctx.batch.draw(drawable.region(), drawable.drawX(), drawable.drawY(),
                    drawable.size(), drawable.size());
        }
        ctx.batch.end();
        drawGlows();
    }

    /** Тёплые пятна факелов и горна, холодное свечение кристалла. */
    private void drawGlows() {
        if (warmGlow == null || coolGlow == null) {
            return;
        }
        var map = interior.map();
        float mapHeight = map.height();
        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        ctx.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (map.hasLayer("decor")) {
            for (int y = 0; y < map.height(); y++) {
                for (int x = 0; x < map.width(); x++) {
                    if (map.gid("decor", x, y) == TORCH_GID) {
                        drawGlow(warmGlow, x + 0.5f, mapHeight - y - 0.5f, 32f, 0.20f);
                    }
                }
            }
        }
        for (var prop : interior.props()) {
            String kind = prop.property(InteriorMap.PROP_KIND);
            int x = map.tileX(prop);
            int y = map.tileY(prop);
            if ("forge".equals(kind)) {
                drawGlow(warmGlow, x + 0.5f, mapHeight - y - 0.5f, 56f, 0.30f);
            } else if ("crystal_ball".equals(kind)) {
                drawGlow(coolGlow, x + 0.5f, mapHeight - y - 0.5f, 32f, 0.20f);
            }
        }
        ctx.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.end();
    }

    private void drawGlow(Texture texture, float centerX, float centerY,
                          float size, float alpha) {
        ctx.batch.setColor(1f, 1f, 1f, alpha);
        ctx.batch.draw(texture,
                centerX * TILE - size / 2f,
                centerY * TILE - size / 2f,
                size, size);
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

    /** Мягкая тень от верхней и боковых стен: пол не выглядит плоским. */
    private void drawWallShadows() {
        var map = interior.map();
        float mapW = map.width() * TILE;
        float mapH = map.height() * TILE;
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Filled);
        ctx.shapes.rect(TILE, mapH - TILE - WALL_SHADOW_DEPTH,
                mapW - TILE * 2f, WALL_SHADOW_DEPTH,
                CLEAR, CLEAR, WALL_SHADOW, WALL_SHADOW);
        ctx.shapes.rect(TILE, TILE, WALL_SHADOW_DEPTH, mapH - TILE * 2f,
                WALL_SHADOW, CLEAR, CLEAR, WALL_SHADOW);
        ctx.shapes.rect(mapW - TILE - WALL_SHADOW_DEPTH, TILE,
                WALL_SHADOW_DEPTH, mapH - TILE * 2f,
                CLEAR, WALL_SHADOW, WALL_SHADOW, CLEAR);
        ctx.shapes.end();
        ctx.shapes.setColor(Color.WHITE);
    }

    private void drawShadows(List<Drawable> drawables) {
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Filled);
        for (Drawable drawable : drawables) {
            float centerX = drawable.drawX() + drawable.size() / 2f;
            if (drawable.actor()) {
                ctx.shapes.setColor(0f, 0f, 0f, 0.35f);
                ctx.shapes.ellipse(centerX - 8f, drawable.drawY() - 1f, 16f, 4f);
            } else {
                ctx.shapes.setColor(0f, 0f, 0f, 0.22f);
                ctx.shapes.ellipse(centerX - 6f, drawable.drawY() - 1f, 12f, 3f);
            }
        }
        ctx.shapes.end();
        ctx.shapes.setColor(Color.WHITE);
    }

    private void drawHud() {
        var meta = ctx.session.meta();
        var heir = meta.heir();
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        // Карточка героя справа: слева остаётся видимой рабочая зона (горн, стол алхимика).
        float heroX = width - 450f;
        float shopX = 10f;
        drawUi(() -> {
            ctx.ui.panel(ctx.batch, heroX, height - 130f, 440f, 122f);
            String heroClass = heir == null ? "—" : Labels.heroClass(heir.heroClass());
            String ability = heir == null ? "—" : Labels.ability(heir.ability());
            ctx.ui.slot(ctx.batch, heroX + 6f, height - 112f, 54f);
            ctx.ui.icon(ctx.batch,
                    heir == null ? "sword" : switch (heir.heroClass()) {
                        case WARRIOR -> "sword";
                        case ARCHER -> "bow";
                        case MAGE -> "staff";
                    },
                    heroX + 13f, height - 105f, 40f);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, heir == null ? "Наследник" : heir.name(),
                    heroX + 66f, height - 24f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, heroClass + " · " + ability,
                    heroX + 66f, height - 46f);
            ctx.smallFont.draw(ctx.batch,
                    "Черта: " + (heir == null ? "—" : Labels.trait(heir.trait())),
                    heroX + 66f, height - 64f);
            drawMeta("coin", String.valueOf(meta.gold()), heroX + 66f, height - 96f);
            drawMeta("gem", "поколение " + meta.generation(), heroX + 168f, height - 96f);
            drawMeta("stairs", "глубина " + meta.bestDepth(), heroX + 320f, height - 96f);

            ctx.ui.panel(ctx.batch, shopX, height - 54f, 330f, 40f);
            ctx.font.setColor(UiSkin.GOLD);
            ctx.font.draw(ctx.batch, shop.displayName(),
                    shopX, height - 27f, 330f, Align.center, false);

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
        if (warmGlow != null) {
            warmGlow.dispose();
        }
        if (coolGlow != null) {
            coolGlow.dispose();
        }
    }

    private record Drawable(TextureRegion region, float drawX, float drawY,
                            float size, float sortY, boolean actor) {
    }
}
