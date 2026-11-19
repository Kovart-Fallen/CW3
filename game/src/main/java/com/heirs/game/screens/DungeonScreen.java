package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.Projectile;
import com.heirs.core.engine.ProjectileType;
import com.heirs.core.engine.RealtimeDungeon;
import com.heirs.core.engine.RunState;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.HeroClass;
import com.heirs.game.HeirsGame;
import com.heirs.game.sprites.ActorSprite;
import com.heirs.game.ui.EventLog;
import com.heirs.game.ui.Labels;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Подземелье в реальном времени (Soul Knight-like): свободное движение удержанием клавиш,
 * атака по ЛКМ в сторону курсора, классовые снаряды, разнообразные атаки врагов,
 * следящая камера, анимации ходьбы/атаки и HUD с журналом событий.
 */
public final class DungeonScreen extends BaseScreen {

    private static final int TILE = 16;
    private static final int MAP_TILES_W = 64;
    private static final int MAP_TILES_H = 40;
    private static final int VIEW_TILES_W = 40;
    private static final int VIEW_TILES_H = 25;
    private static final float ACTOR_FEET_OFFSET = 8f;
    private static final Color EXPLORED_TINT = new Color(0.30f, 0.30f, 0.36f, 1f);

    private final RunState run;
    private final RealtimeDungeon dungeon;
    private final EventLog log = new EventLog();

    private final Texture tiles;
    private final Texture actors;
    private final Texture projectiles;
    private final TextureRegion wall;
    private final TextureRegion floor;
    private final TextureRegion stairs;
    private final TextureRegion goldSprite;
    private final TextureRegion potionSprite;
    private final TextureRegion[] projectileFrames;
    private final ActorSprite warriorSprite;
    private final ActorSprite archerSprite;
    private final ActorSprite mageSprite;
    private final ActorSprite ratSprite;
    private final ActorSprite skeletonSprite;
    private final ActorSprite goblinSprite;
    private final Map<Integer, Vector2> lastEnemyPositions = new HashMap<>();

    private boolean paused;
    private int pauseSelection;
    private boolean debugHitboxes;

    public DungeonScreen(HeirsGame game) {
        super(game, VIEW_TILES_W * TILE, VIEW_TILES_H * TILE);
        run = ctx.session.run().orElseThrow(
                () -> new IllegalStateException("dungeon screen requires an active run"));
        dungeon = new RealtimeDungeon(run, ctx.session.balance(), ctx.session.runFactory());
        tiles = texture("tilesets/tiles.png");
        actors = texture("sprites/actors.png");
        projectiles = texture("sprites/projectiles.png");
        wall = region(tiles, 0);
        floor = region(tiles, 1);
        stairs = region(tiles, 2);
        goldSprite = region(actors, 4);
        potionSprite = region(actors, 6);
        projectileFrames = new TextureRegion[4];
        for (int i = 0; i < projectileFrames.length; i++) {
            projectileFrames[i] = new TextureRegion(projectiles, i * 16, 0, 16, 16);
        }
        warriorSprite = new ActorSprite("sprites/characters/warrior.png");
        archerSprite = new ActorSprite("sprites/characters/archer.png");
        mageSprite = new ActorSprite("sprites/characters/mage.png");
        ratSprite = new ActorSprite("sprites/characters/rat.png");
        skeletonSprite = new ActorSprite("sprites/characters/skeleton.png");
        goblinSprite = new ActorSprite("sprites/characters/goblin.png");
    }

    private static Texture texture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static TextureRegion region(Texture texture, int index) {
        return new TextureRegion(texture, index * 16, 0, 16, 16);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            debugHitboxes = !debugHitboxes;
        }
        if (paused) {
            handlePause();
            if (game.getScreen() != this) {
                return;
            }
        } else {
            updateCamera();
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                paused = true;
                pauseSelection = 0;
                return;
            }
            if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                attackWithMouse();
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) && dungeon.onStairs()) {
                if (dungeon.descend()) {
                    lastEnemyPositions.clear();
                    log.accept(dungeon.drainEvents());
                }
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
                dungeon.useAbility();
                log.accept(dungeon.drainEvents());
            }
            dungeon.update(delta, heldX(), heldY());
            updateActorAnimations(delta);
            log.accept(dungeon.drainEvents());
            if (dungeon.isFinished()) {
                ctx.session.finishRun();
                ctx.save();
                game.goTo(GamePhase.RUN_SUMMARY);
                return;
            }
        }

        updateCamera();
        clear(0.02f, 0.02f, 0.03f);
        drawWorld();
        if (debugHitboxes) {
            drawDebugHitboxes();
        }
        drawHud();
        if (paused) {
            drawPause();
        }
    }

    private static float heldX() {
        float x = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.LEFT) || Gdx.input.isKeyPressed(Input.Keys.A)) {
            x -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.RIGHT) || Gdx.input.isKeyPressed(Input.Keys.D)) {
            x += 1f;
        }
        return x;
    }

    private static float heldY() {
        float y = 0f;
        if (Gdx.input.isKeyPressed(Input.Keys.UP) || Gdx.input.isKeyPressed(Input.Keys.W)) {
            y -= 1f;
        }
        if (Gdx.input.isKeyPressed(Input.Keys.DOWN) || Gdx.input.isKeyPressed(Input.Keys.S)) {
            y += 1f;
        }
        return y;
    }

    private void attackWithMouse() {
        Vector2 aim = new Vector2(Gdx.input.getX(), Gdx.input.getY());
        worldViewport.unproject(aim);
        float heroWorldX = dungeon.heroX() * TILE;
        float heroWorldY = (MAP_TILES_H - dungeon.heroY()) * TILE;
        dungeon.attack(aim.x - heroWorldX, heroWorldY - aim.y);
    }

    private void updateActorAnimations(float delta) {
        warriorSprite.update(delta);
        archerSprite.update(delta);
        mageSprite.update(delta);
        ratSprite.update(delta);
        skeletonSprite.update(delta);
        goblinSprite.update(delta);
    }

    private ActorSprite heroSprite() {
        return switch (run.hero().heroClass()) {
            case WARRIOR -> warriorSprite;
            case ARCHER -> archerSprite;
            case MAGE -> mageSprite;
        };
    }

    private ActorSprite enemySprite(Enemy enemy) {
        return switch (enemy.type()) {
            case RAT -> ratSprite;
            case SKELETON -> skeletonSprite;
            case GOBLIN -> goblinSprite;
        };
    }

    private float attackProgress(float remaining, float duration) {
        return Math.min(1f, Math.max(0f, 1f - remaining / duration));
    }

    private void handlePause() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            paused = false;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            pauseSelection = 1 - pauseSelection;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            if (pauseSelection == 0) {
                paused = false;
            } else {
                ctx.session.finishRun();
                ctx.save();
                game.goTo(GamePhase.RUN_SUMMARY);
            }
        }
    }

    private void updateCamera() {
        float halfW = VIEW_TILES_W * TILE / 2f;
        float halfH = VIEW_TILES_H * TILE / 2f;
        float mapW = MAP_TILES_W * TILE;
        float mapH = MAP_TILES_H * TILE;
        float x = dungeon.heroX() * TILE;
        float y = (MAP_TILES_H - dungeon.heroY()) * TILE;
        x = Math.max(halfW, Math.min(mapW - halfW, x));
        y = Math.max(halfH, Math.min(mapH - halfH, y));
        worldCamera.position.set(x, y, 0f);
        worldCamera.update();
    }

    private void drawWorld() {
        Grid grid = run.level().grid();
        worldViewport.apply();
        ctx.batch.setProjectionMatrix(worldCamera.combined);
        ctx.batch.begin();
        for (int y = 0; y < grid.height(); y++) {
            for (int x = 0; x < grid.width(); x++) {
                Point point = new Point(x, y);
                boolean visible = run.fov().isVisible(point);
                if (!visible && !run.fov().isExplored(point)) {
                    continue;
                }
                TextureRegion tile = switch (grid.get(x, y)) {
                    case WALL -> wall;
                    case FLOOR -> floor;
                    case STAIRS_DOWN -> stairs;
                };
                ctx.batch.setColor(visible ? Color.WHITE : EXPLORED_TINT);
                ctx.batch.draw(tile, x * TILE, (MAP_TILES_H - 1 - y) * TILE, TILE, TILE);
            }
        }
        ctx.batch.setColor(Color.WHITE);
        for (GoldPile gold : run.goldPiles()) {
            if (run.fov().isVisible(gold.position())) {
                drawAt(goldSprite, gold.position().x() + 0.5f, gold.position().y() + 0.5f);
            }
        }
        run.floorItems().stream()
                .filter(item -> run.fov().isVisible(item.position()))
                .forEach(item -> drawAt(
                        potionSprite, item.position().x() + 0.5f, item.position().y() + 0.5f));
        for (Enemy enemy : run.enemies()) {
            if (!run.fov().isVisible(enemy.position())) {
                continue;
            }
            float enemyX = dungeon.enemyX(enemy);
            float enemyY = dungeon.enemyY(enemy);
            Vector2 previous = lastEnemyPositions.get(enemy.id());
            boolean moving = previous != null
                    && previous.dst2(enemyX, enemyY) > 0.0001f;
            lastEnemyPositions.put(enemy.id(), new Vector2(enemyX, enemyY));
            float timer = dungeon.enemyAttackTimer(enemy);
            float progress = attackProgress(timer, RealtimeDungeon.ENEMY_ATTACK_ANIMATION);
            TextureRegion frame = enemySprite(enemy).frame(
                    moving, timer > 0f, progress, enemyX > dungeon.heroX());
            drawActor(frame, enemyX, enemyY);
        }
        float heroAttackTimer = dungeon.heroAttackTimer();
        TextureRegion heroFrame = heroSprite().frame(
                heldX() != 0f || heldY() != 0f,
                heroAttackTimer > 0f,
                attackProgress(heroAttackTimer, RealtimeDungeon.HERO_ATTACK_ANIMATION),
                dungeon.heroFacingLeft());
        drawActor(heroFrame, dungeon.heroX(), dungeon.heroY());
        drawProjectiles();
        ctx.batch.end();
    }

    private void drawProjectiles() {
        for (Projectile projectile : dungeon.projectiles()) {
            Point cell = new Point(
                    (int) Math.floor(projectile.x()), (int) Math.floor(projectile.y()));
            if (!run.fov().isVisible(cell)) {
                continue;
            }
            TextureRegion frame = projectileFrames[projectileFrame(projectile.type())];
            float x = projectile.x() * TILE;
            float y = (MAP_TILES_H - projectile.y()) * TILE;
            float angle = (float) Math.toDegrees(Math.atan2(-projectile.vy(), projectile.vx()));
            if (projectile.type() == ProjectileType.ARROW) {
                angle -= 90f;
            } else if (projectile.type() == ProjectileType.BONE) {
                angle += 45f;
            } else {
                angle = 0f;
            }
            ctx.batch.setColor(Color.WHITE);
            ctx.batch.draw(frame, x - 8f, y - 8f, 8f, 8f, 16f, 16f, 1f, 1f, angle);
        }
    }

    private static int projectileFrame(ProjectileType type) {
        return switch (type) {
            case ARROW -> 0;
            case BONE -> 1;
            case ACID_FLASK -> 2;
            case MAGIC_BOLT -> 3;
        };
    }

    private void drawActor(TextureRegion frame, float tileX, float tileY) {
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.draw(frame,
                tileX * TILE - ActorSprite.FRAME_SIZE / 2f,
                (MAP_TILES_H - tileY) * TILE - ACTOR_FEET_OFFSET,
                ActorSprite.FRAME_SIZE, ActorSprite.FRAME_SIZE);
    }

    private void drawAt(TextureRegion region, float tileX, float tileY) {
        ctx.batch.setColor(Color.WHITE);
        ctx.batch.draw(region,
                tileX * TILE - TILE / 2f,
                (MAP_TILES_H - tileY) * TILE - TILE / 2f,
                TILE, TILE);
    }

    private void drawDebugHitboxes() {
        float heroPixelX = dungeon.heroX() * TILE;
        float heroPixelY = (MAP_TILES_H - dungeon.heroY()) * TILE;
        ctx.shapes.setProjectionMatrix(worldCamera.combined);
        ctx.shapes.begin(ShapeType.Line);

        ctx.shapes.setColor(Color.CYAN);
        drawCellBox(dungeon.heroX(), dungeon.heroY());
        ctx.shapes.circle(heroPixelX, heroPixelY,
                RealtimeDungeon.BODY_RADIUS * TILE, 24);

        ctx.shapes.setColor(Color.LIME);
        if (run.hero().heroClass() == HeroClass.WARRIOR) {
            ctx.shapes.circle(heroPixelX, heroPixelY,
                    RealtimeDungeon.HERO_ATTACK_RANGE * TILE, 32);
        }

        Vector2 aim = new Vector2(Gdx.input.getX(), Gdx.input.getY());
        worldViewport.unproject(aim);
        ctx.shapes.setColor(new Color(1f, 1f, 1f, 0.7f));
        ctx.shapes.line(heroPixelX, heroPixelY, aim.x, aim.y);

        for (Enemy enemy : run.enemies()) {
            if (!run.fov().isVisible(enemy.position())) {
                continue;
            }
            float x = dungeon.enemyX(enemy) * TILE;
            float y = (MAP_TILES_H - dungeon.enemyY(enemy)) * TILE;
            ctx.shapes.setColor(switch (enemy.type()) {
                case RAT -> Color.RED;
                case SKELETON -> Color.ORANGE;
                case GOBLIN -> Color.GREEN;
            });
            drawCellBox(dungeon.enemyX(enemy), dungeon.enemyY(enemy));
            ctx.shapes.circle(x, y, RealtimeDungeon.BODY_RADIUS * TILE, 20);
            ctx.shapes.setColor(new Color(1f, 0.4f, 0.2f, 0.6f));
            ctx.shapes.circle(x, y, dungeon.enemyAttackRange(enemy) * TILE, 32);
        }

        ctx.shapes.setColor(Color.YELLOW);
        for (Projectile projectile : dungeon.projectiles()) {
            ctx.shapes.circle(projectile.x() * TILE,
                    (MAP_TILES_H - projectile.y()) * TILE,
                    projectile.radius() * TILE, 12);
        }
        ctx.shapes.end();
    }

    private void drawCellBox(float tileX, float tileY) {
        int cellX = (int) Math.floor(tileX);
        int cellY = (int) Math.floor(tileY);
        ctx.shapes.rect(cellX * TILE, (MAP_TILES_H - 1 - cellY) * TILE, TILE, TILE);
    }

    private void drawHud() {
        var hero = run.hero();
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch,
                    "HP " + hero.hp() + "/" + hero.maxHp()
                            + "   Уровень " + hero.level()
                            + "   XP " + hero.xp() + "/" + hero.xpToNext(),
                    12, height - 12);
            ctx.font.draw(ctx.batch,
                    "Золото " + run.gold() + "   Глубина " + run.depth()
                            + "   Убийства " + run.kills(),
                    12, height - 34);
            ctx.font.draw(ctx.batch,
                    "Класс: " + Labels.heroClass(hero.heroClass())
                            + "   Атака: ЛКМ   Способность: " + Labels.ability(hero.ability())
                            + " (готовность " + String.format("%.1f", dungeon.abilityCooldown()) + " с)"
                            + "   Инвентарь: " + inventoryLine(run),
                    12, height - 56);

            ctx.font.setColor(Color.LIGHT_GRAY);
            List<String> lines = log.lines();
            for (int i = 0; i < lines.size(); i++) {
                ctx.font.draw(ctx.batch, lines.get(i), 12, 150 - i * 20);
            }
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch,
                    "ЛКМ — атака, стрелки/WASD — движение, Space — способность, H — хитбоксы, Enter — спуск, Esc — пауза",
                    12, 26, width - 24, Align.left, true);
        });
    }

    private static String inventoryLine(RunState run) {
        var items = run.inventory();
        if (items.isEmpty()) {
            return "0/" + com.heirs.core.item.Inventory.CAPACITY;
        }
        StringBuilder text = new StringBuilder(items.size() + "/"
                + com.heirs.core.item.Inventory.CAPACITY + " [");
        for (int i = 0; i < items.size(); i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(i + 1).append(' ').append(Labels.item(items.get(i)));
        }
        return text.append(']').toString();
    }

    private void drawPause() {
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        ctx.shapes.setProjectionMatrix(uiViewport.getCamera().combined);
        ctx.shapes.begin(ShapeType.Filled);
        ctx.shapes.setColor(0f, 0f, 0f, 0.75f);
        ctx.shapes.rect(0, 0, width, height);
        ctx.shapes.end();
        drawUi(() -> {
            ctx.titleFont.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Пауза", 0, height * 0.7f, width, Align.center, false);
            ctx.font.setColor(pauseSelection == 0 ? Color.GOLD : Color.WHITE);
            ctx.font.draw(ctx.batch, (pauseSelection == 0 ? "> " : "  ") + "Продолжить",
                    0, height * 0.5f, width, Align.center, false);
            ctx.font.setColor(pauseSelection == 1 ? Color.GOLD : Color.WHITE);
            ctx.font.draw(ctx.batch, (pauseSelection == 1 ? "> " : "  ")
                            + "Выйти из забега (поражение)",
                    0, height * 0.44f, width, Align.center, false);
            ctx.font.setColor(Color.LIGHT_GRAY);
            ctx.font.draw(ctx.batch, "Стрелки — выбор, Enter — подтвердить, Esc — продолжить",
                    0, height * 0.2f, width, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    @Override
    public void dispose() {
        warriorSprite.dispose();
        archerSprite.dispose();
        mageSprite.dispose();
        ratSprite.dispose();
        skeletonSprite.dispose();
        goblinSprite.dispose();
        projectiles.dispose();
        tiles.dispose();
        actors.dispose();
    }
}
