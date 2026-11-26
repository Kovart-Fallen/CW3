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
import com.heirs.core.dialogue.DialogueChoice;
import com.heirs.core.dialogue.DialogueSession;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.dungeon.Point;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.hub.HubWorld;
import com.heirs.core.hub.HubZone;
import com.heirs.core.meta.HeroClass;
import com.heirs.game.HeirsGame;
import com.heirs.game.hub.FreeMovement;
import com.heirs.game.sprites.ActorSprite;
import com.heirs.game.ui.GameAssets;
import com.heirs.game.ui.Labels;
import com.heirs.game.ui.UiLayout;
import com.heirs.game.ui.UiSkin;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Хаб (FR-HUB-02..06): карта Tiled, свободное движение, NPC-зоны, диалог по E и портал.
 * Герой рисуется спрайтом своего класса из подземелья, NPC — отдельным листом hub_npcs.png.
 */
public final class HubScreen extends BaseScreen {

    private static final String MAP_PATH = "maps/hub.tmx";
    private static final float VIEW_W = 20 * 16;
    private static final float VIEW_H = 15 * 16;
    private static final int TILE = 16;
    private static final float MOVE_SPEED = 4.0f;
    private static final float ACTOR_FEET_OFFSET = 8f;
    private static final float NPC_DRAW_SIZE = 24f;
    private static final float DIALOGUE_PANEL_Y = 20f;
    private static final float DIALOGUE_PANEL_HEIGHT = 240f;
    private static final float CHOICE_HEIGHT = 30f;
    private static final float CHOICE_GAP = 8f;
    private static final Color NPC_HINT = Color.valueOf("9be36b");

    private static final Map<String, String> NPC_NAMES = Map.of(
            "blacksmith", "Кузнец",
            "alchemist", "Алхимик",
            "keeper", "Хранитель рода");

    private final HubWorld world;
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

    private String error;
    private String notice;
    private DialogueSession dialogue;
    private String activeNpcId;
    private int dialogueIndex;
    private int heroFacing = 1;
    private boolean heroMoving;
    private float stateTime;

    public HubScreen(HeirsGame game) {
        super(game, VIEW_W, VIEW_H);
        HubWorld loadedWorld = null;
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
            loadedWorld = GameAssets.loadHub(Gdx.files.internal(MAP_PATH));
            loadedMovement = new FreeMovement(
                    loadedWorld.map(), new HashSet<>(loadedWorld.npcs().keySet()),
                    loadedWorld.spawn());
            loadedMap = new TmxMapLoader().load(MAP_PATH);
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
        world = loadedWorld;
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
    }

    @Override
    public void render(float delta) {
        if (error != null) {
            renderError();
            return;
        }
        stateTime += delta;
        if (dialogue != null) {
            handleDialogueInput();
        } else {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                ctx.save();
                game.goTo(GamePhase.MAIN_MENU);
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
        clear(0.02f, 0.02f, 0.04f);
        drawWorld();
        drawHud();
        if (dialogue != null) {
            drawDialogue();
        }
    }

    /** Движение удержанием клавиш; стены, мебель и NPC скользят по осям. */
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
        if (world.portalTargetAt(movement.cell()).isPresent()) {
            ctx.save();
            ctx.session.startRun();
            game.goTo(GamePhase.DUNGEON);
        }
    }

    private void openNearbyDialogue() {
        nearbyNpc().ifPresent(npcId -> {
            try {
                DialogueTree tree = GameAssets.loadDialogue(
                        Gdx.files.internal("dialogues/" + npcId + ".json"));
                dialogue = new DialogueSession(tree, ctx.session.meta());
                activeNpcId = npcId;
                dialogueIndex = 0;
                heroMoving = false;
                notice = null;
            } catch (RuntimeException e) {
                notice = "Не удалось открыть диалог: " + e.getMessage();
            }
        });
    }

    private Optional<String> nearbyNpc() {
        for (Point neighbour : movement.cell().neighbors4()) {
            Optional<String> id = world.npcAt(neighbour);
            if (id.isPresent()) {
                return id;
            }
        }
        return Optional.empty();
    }

    private void handleDialogueInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            closeDialogue();
            return;
        }
        List<DialogueChoice> choices = dialogue.availableChoices();
        if (choices.isEmpty()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                    || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                closeDialogue();
            }
            return;
        }
        float width = uiViewport.getWorldWidth();
        var mouse = pointerUi();
        float choicesX = choiceX(width);
        float choicesWidth = choiceWidth(width);
        for (int i = 0; i < choices.size(); i++) {
            if (UiLayout.contains(mouse.x, mouse.y, choicesX, choiceY(i),
                    choicesWidth, CHOICE_HEIGHT)) {
                dialogueIndex = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    chooseDialogue(i);
                    return;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            dialogueIndex = (dialogueIndex + choices.size() - 1) % choices.size();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            dialogueIndex = (dialogueIndex + 1) % choices.size();
        }
        for (int i = 0; i < 9 && i < choices.size(); i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                chooseDialogue(i);
                return;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            chooseDialogue(dialogueIndex);
        }
    }

    /** Камера следует за героем и не выходит за границы карты. */
    private void updateCamera() {
        float halfW = worldViewport.getWorldWidth() / 2f;
        float halfH = worldViewport.getWorldHeight() / 2f;
        float mapW = world.map().width() * TILE;
        float mapH = world.map().height() * TILE;
        float x = movement.x() * TILE;
        float y = (world.map().height() - movement.y()) * TILE;
        x = Math.max(halfW, Math.min(mapW - halfW, x));
        y = Math.max(halfH, Math.min(mapH - halfH, y));
        worldCamera.position.set(x, y, 0f);
        worldCamera.update();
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
        drawGlows();
    }

    /** Тёплые пятна фонарей и пульсирующее свечение портала (аддитивное смешивание). */
    private void drawGlows() {
        if (warmGlow == null || coolGlow == null) {
            return;
        }
        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        ctx.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        float mapHeight = world.map().height();
        for (var lamp : world.map().objectsOfType("lamp")) {
            float cx = (world.map().tileX(lamp) + 0.5f) * TILE;
            float cy = (mapHeight - world.map().tileY(lamp) - 0.5f) * TILE;
            float size = 72f;
            ctx.batch.setColor(1f, 1f, 1f, 0.6f);
            ctx.batch.draw(warmGlow, cx - size / 2f, cy - size / 2f, size, size);
        }
        float pulse = 0.9f + 0.1f * (float) Math.sin(stateTime * 2.5f);
        float portalX = (world.portalPosition().x() + 0.5f) * TILE;
        float portalY = (mapHeight - world.portalPosition().y() - 0.5f) * TILE + TILE * 2f;
        float portalSize = 96f * pulse;
        ctx.batch.setColor(1f, 1f, 1f, 0.38f);
        ctx.batch.draw(coolGlow, portalX - portalSize / 2f, portalY - portalSize / 2f,
                portalSize, portalSize);
        ctx.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.end();
    }

    private List<Drawable> drawables() {
        List<Drawable> drawables = new ArrayList<>();
        float mapHeight = world.map().height();
        for (Map.Entry<Point, String> npc : world.npcs().entrySet()) {
            TextureRegion region = npcRegions.get(npc.getValue());
            if (region == null) {
                continue;
            }
            float x = npc.getKey().x() + 0.5f;
            float y = npc.getKey().y() + 0.5f;
            drawables.add(new Drawable(region, x * TILE - NPC_DRAW_SIZE / 2f,
                    (mapHeight - y) * TILE - ACTOR_FEET_OFFSET, NPC_DRAW_SIZE, y, true));
        }
        TextureRegion heroFrame = heroSprite.frame(
                heroMoving, false, 0f, heroFacing < 0);
        drawables.add(new Drawable(heroFrame, movement.x() * TILE - 16f,
                (mapHeight - movement.y()) * TILE - ACTOR_FEET_OFFSET,
                32f, movement.y(), true));
        for (var prop : world.map().objectsOfType("prop")) {
            String kind = prop.property("kind");
            TextureRegion region = kind == null ? null : propRegions.get(kind);
            if (region == null) {
                continue;
            }
            int x = world.map().tileX(prop);
            int y = world.map().tileY(prop);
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

            String zone = world.zoneAt(movement.cell()).map(HubZone::name).orElse("Хаб");
            ctx.ui.panel(ctx.batch, width - 340f, height - 54f, 330f, 40f);
            ctx.font.setColor(UiSkin.GOLD);
            ctx.font.draw(ctx.batch, zone, width - 340f, height - 27f, 330f, Align.center, false);

            if (dialogue == null) {
                nearbyNpc().ifPresent(npcId -> {
                    ctx.ui.panel(ctx.batch, width / 2f - 180f, 42f, 360f, 34f);
                    ctx.smallFont.setColor(NPC_HINT);
                    ctx.smallFont.draw(ctx.batch,
                            "E — поговорить: " + NPC_NAMES.getOrDefault(npcId, npcId),
                            0, 65f, width, Align.center, false);
                });
            }
            if (notice != null) {
                ctx.ui.panel(ctx.batch, width / 2f - 230f, 84f, 460f, 32f);
                ctx.smallFont.setColor(UiSkin.DANGER);
                ctx.smallFont.draw(ctx.batch, notice, 0, 106f, width, Align.center, false);
            }

            if (dialogue == null) {
                ctx.ui.panel(ctx.batch, 10f, 8f, width - 20f, 24f);
                ctx.smallFont.setColor(UiSkin.MUTED);
                ctx.smallFont.draw(ctx.batch,
                        "WASD/стрелки — движение · E — диалог · Esc — меню",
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

    private void drawDialogue() {
        float width = uiViewport.getWorldWidth();
        var node = dialogue.currentNode();
        float panelY = DIALOGUE_PANEL_Y;
        float panelHeight = DIALOGUE_PANEL_HEIGHT;
        float portraitSize = dialoguePortraitSize(width);
        float portraitX = 34f;
        float portraitY = panelY + panelHeight - portraitSize - 18f;
        float textX = dialogueTextX(width);
        float choicesX = choiceX(width);
        float choicesWidth = choiceWidth(width);
        float textWidth = choicesX - textX - 24f;
        drawUi(() -> {
            ctx.ui.panel(ctx.batch, 20f, panelY, width - 40f, panelHeight);
            ctx.ui.slot(ctx.batch, portraitX, portraitY, portraitSize);
            TextureRegion portrait = activeNpcId == null ? null : npcRegions.get(activeNpcId);
            if (portrait != null) {
                ctx.batch.setColor(Color.WHITE);
                ctx.batch.draw(portrait, portraitX + 10f, portraitY + 10f,
                        portraitSize - 20f, portraitSize - 20f);
            } else {
                ctx.ui.icon(ctx.batch, "talk", portraitX + 16f, portraitY + 16f,
                        portraitSize - 32f);
            }
            if (node.isPresent()) {
                ctx.font.setColor(UiSkin.GOLD);
                ctx.font.draw(ctx.batch, node.get().speaker(), textX, panelY + panelHeight - 28f);
                ctx.font.setColor(Color.WHITE);
                ctx.font.draw(ctx.batch, dialogue.text(), textX, panelY + panelHeight - 58f,
                        textWidth, Align.left, true);
            }
            List<String> choices = dialogue.availableChoiceTexts();
            if (choices.isEmpty()) {
                ctx.smallFont.setColor(UiSkin.MUTED);
                ctx.smallFont.draw(ctx.batch, "Enter/ЛКМ — закрыть",
                        0, panelY + 22f, width, Align.center, false);
                return;
            }
            for (int i = 0; i < choices.size(); i++) {
                boolean active = i == dialogueIndex;
                ctx.ui.button(ctx.batch, ctx.font, choicesX, choiceY(i),
                        choicesWidth, CHOICE_HEIGHT,
                        (i + 1) + ". " + choices.get(i), null,
                        active ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
            }
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Esc — закрыть · цифры или мышь — выбрать",
                    0, panelY + 22f, width, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private static float dialoguePortraitSize(float width) {
        return Math.min(112f, Math.max(76f, width * 0.09f));
    }

    private static float dialogueTextX(float width) {
        return 34f + dialoguePortraitSize(width) + 20f;
    }

    private static float choiceWidth(float width) {
        return Math.min(560f, Math.max(280f, (width - 40f) * 0.40f));
    }

    private static float choiceX(float width) {
        return width - 44f - choiceWidth(width);
    }

    private static float choiceTop(int index) {
        return DIALOGUE_PANEL_Y + DIALOGUE_PANEL_HEIGHT - 28f
                - index * (CHOICE_HEIGHT + CHOICE_GAP);
    }

    private float choiceY(int index) {
        return choiceTop(index) - CHOICE_HEIGHT;
    }

    private void closeDialogue() {
        dialogue = null;
        activeNpcId = null;
    }

    private void chooseDialogue(int index) {
        dialogue.choose(index);
        ctx.save();
        dialogueIndex = 0;
    }

    private void renderError() {
        clear(0.12f, 0.03f, 0.03f);
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, "Ошибка карты хаба:", 32, uiViewport.getWorldHeight() - 40);
            ctx.font.draw(ctx.batch, String.valueOf(error), 32, uiViewport.getWorldHeight() - 70);
            ctx.font.draw(ctx.batch, "Esc — в главное меню", 32, 40);
        });
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.goTo(GamePhase.MAIN_MENU);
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
