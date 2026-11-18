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
import com.heirs.core.dialogue.DialogueChoice;
import com.heirs.core.dialogue.DialogueSession;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.dungeon.Point;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.hub.HubWorld;
import com.heirs.game.HeirsGame;
import com.heirs.game.hub.FreeMovement;
import com.heirs.game.ui.GameAssets;
import com.heirs.game.ui.Labels;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Хаб (FR-HUB-02..06): карта Tiled, клеточное движение по collision, NPC-препятствия,
 * диалог по E (стрелки/цифры/Enter, Esc) и вход в портал с запуском забега.
 */
public final class HubScreen extends BaseScreen {

    private static final String MAP_PATH = "maps/hub.tmx";
    private static final float VIEW_W = 20 * 16;
    private static final float VIEW_H = 15 * 16;
    private static final int TILE = 16;
    private static final float MOVE_SPEED = 4.0f;

    private final HubWorld world;
    private final FreeMovement movement;
    private final TiledMap tiledMap;
    private final OrthogonalTiledMapRenderer mapRenderer;
    private final Texture actors;
    private final TextureRegion heroRegion;
    private final TextureRegion portalRegion;

    private String error;
    private String notice;
    private DialogueSession dialogue;
    private int dialogueIndex;

    public HubScreen(HeirsGame game) {
        super(game, VIEW_W, VIEW_H);
        HubWorld loadedWorld = null;
        FreeMovement loadedMovement = null;
        TiledMap loadedMap = null;
        OrthogonalTiledMapRenderer loadedRenderer = null;
        Texture loadedActors = null;
        try {
            loadedWorld = GameAssets.loadHub(Gdx.files.internal(MAP_PATH));
            loadedMovement = new FreeMovement(
                    loadedWorld.map(), new HashSet<>(loadedWorld.npcs().keySet()),
                    loadedWorld.spawn());
            loadedMap = new TmxMapLoader().load(MAP_PATH);
            loadedRenderer = new OrthogonalTiledMapRenderer(loadedMap, ctx.batch);
            loadedActors = new Texture(Gdx.files.internal("sprites/actors.png"));
            loadedActors.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        } catch (RuntimeException e) {
            error = e.getMessage();
        }
        world = loadedWorld;
        movement = loadedMovement;
        tiledMap = loadedMap;
        mapRenderer = loadedRenderer;
        actors = loadedActors;
        heroRegion = actors == null ? null : new TextureRegion(actors, 0, 0, 16, 16);
        portalRegion = actors == null ? null : new TextureRegion(actors, 80, 0, 16, 16);
    }

    @Override
    public void render(float delta) {
        if (error != null) {
            renderError();
            return;
        }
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

        clear(0.04f, 0.04f, 0.07f);
        drawWorld();
        drawHud();
        if (dialogue != null) {
            drawDialogue();
        }
    }

    /** Движение удержанием клавиш; позиция непрерывна, стены и NPC скользят по осям. */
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
            return;
        }
        movement.move(dx, dy, MOVE_SPEED * Math.min(delta, 0.05f));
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
                dialogueIndex = 0;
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
            dialogue = null;
            return;
        }
        List<DialogueChoice> choices = dialogue.availableChoices();
        if (choices.isEmpty()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                dialogue = null;
            }
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            dialogueIndex = (dialogueIndex + choices.size() - 1) % choices.size();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            dialogueIndex = (dialogueIndex + 1) % choices.size();
        }
        for (int i = 0; i < 9 && i < choices.size(); i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                dialogue.choose(i);
                ctx.save();
                dialogueIndex = 0;
                return;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            dialogue.choose(dialogueIndex);
            ctx.save();
            dialogueIndex = 0;
        }
    }

    private void drawWorld() {
        worldViewport.apply();
        mapRenderer.setView(worldCamera);
        mapRenderer.render();

        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        drawHero();
        for (Map.Entry<Point, String> npc : world.npcs().entrySet()) {
            drawActor(heroRegion, npc.getKey(), npcColor(npc.getValue()));
        }
        drawActor(portalRegion, world.portalPosition(), Color.WHITE);
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.end();
    }

    private void drawHero() {
        if (heroRegion == null) {
            return;
        }
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.draw(heroRegion,
                movement.x() * TILE - TILE / 2f,
                (world.map().height() - movement.y()) * TILE - TILE / 2f,
                TILE, TILE);
    }

    private void drawActor(TextureRegion region, Point cell, Color color) {
        if (region == null) {
            return;
        }
        ctx.batch.setColor(color);
        ctx.batch.draw(region, cell.x() * TILE, (world.map().height() - 1 - cell.y()) * TILE,
                TILE, TILE);
    }

    private static Color npcColor(String npcId) {
        return switch (npcId) {
            case "blacksmith" -> Color.valueOf("e08b4f");
            case "alchemist" -> Color.valueOf("7fd18a");
            case "keeper" -> Color.valueOf("7fa8e8");
            default -> Color.WHITE;
        };
    }

    private void drawHud() {
        var meta = ctx.session.meta();
        var heir = meta.heir();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            String who = heir == null ? "—" : heir.name() + " (" + Labels.heroClass(heir.heroClass())
                    + ", " + Labels.ability(heir.ability())
                    + ", " + Labels.trait(heir.trait()) + ")";
            ctx.font.draw(ctx.batch, "Наследник: " + who, 12, uiViewport.getWorldHeight() - 10);
            ctx.font.draw(ctx.batch, "Поколение: " + meta.generation() + "   Казна: " + meta.gold()
                    + "   Лучшая глубина: " + meta.bestDepth(), 12, uiViewport.getWorldHeight() - 34);
            ctx.font.draw(ctx.batch,
                    "Стрелки/WASD — движение (удерживайте), E — диалог, Esc — меню", 12, 28);
            if (notice != null) {
                ctx.font.setColor(Color.SALMON);
                ctx.font.draw(ctx.batch, notice, 12, 50);
            }
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawDialogue() {
        float width = uiViewport.getWorldWidth();
        ctx.shapes.setProjectionMatrix(uiViewport.getCamera().combined);
        ctx.shapes.begin(ShapeType.Filled);
        ctx.shapes.setColor(0f, 0f, 0f, 0.85f);
        ctx.shapes.rect(20, 20, width - 40, 150);
        ctx.shapes.end();

        var node = dialogue.currentNode();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            if (node.isPresent()) {
                ctx.font.draw(ctx.batch, node.get().speaker(), 32, 150);
                ctx.font.draw(ctx.batch, dialogue.text(), 32, 126);
            }
            List<String> choices = dialogue.availableChoiceTexts();
            if (choices.isEmpty()) {
                ctx.font.draw(ctx.batch, "Enter — закрыть", 32, 46);
                return;
            }
            for (int i = 0; i < choices.size(); i++) {
                String prefix = i == dialogueIndex ? "> " : "  ";
                ctx.font.setColor(i == dialogueIndex ? Color.GOLD : Color.WHITE);
                ctx.font.draw(ctx.batch, prefix + (i + 1) + ". " + choices.get(i), 32, 100 - i * 20);
            }
        });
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

    @Override
    public void dispose() {
        if (mapRenderer != null) {
            mapRenderer.dispose();
        }
        if (tiledMap != null) {
            tiledMap.dispose();
        }
        if (actors != null) {
            actors.dispose();
        }
    }
}
