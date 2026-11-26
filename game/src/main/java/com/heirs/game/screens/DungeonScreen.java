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
import com.heirs.core.dungeon.Tile;
import com.heirs.core.engine.Projectile;
import com.heirs.core.engine.ProjectileType;
import com.heirs.core.engine.RealtimeDungeon;
import com.heirs.core.engine.RunState;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.BossType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.HeroClass;
import com.heirs.game.HeirsGame;
import com.heirs.game.dungeon.DungeonFog;
import com.heirs.game.settings.GameSettings;
import com.heirs.game.sprites.ActorSprite;
import com.heirs.game.ui.EventLog;
import com.heirs.game.ui.Labels;
import com.heirs.game.ui.SettingsOverlay;
import com.heirs.game.ui.UiLayout;
import com.heirs.game.ui.UiSkin;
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
    private static final float JOURNAL_WIDTH = 338f;
    private static final float JOURNAL_HEIGHT = 144f;
    private static final float JOURNAL_BOTTOM = 38f;
    private static final float JOURNAL_TAB_VISIBLE = 30f;
    private static final float JOURNAL_ANIMATION = 0.22f;

    private final RunState run;
    private final RealtimeDungeon dungeon;
    private final EventLog log = new EventLog();
    private final SettingsOverlay settings;
    private final DungeonFog fog = new DungeonFog(MAP_TILES_W, MAP_TILES_H);

    private final Texture dungeonTiles;
    private final Texture actors;
    private final Texture projectiles;
    private final TextureRegion[] floors = new TextureRegion[8];
    private final TextureRegion[] wallTops = new TextureRegion[3];
    private final TextureRegion[] wallMids = new TextureRegion[3];
    private final TextureRegion[] banners = new TextureRegion[4];
    private final TextureRegion wallGoo;
    private final TextureRegion wallGooBase;
    private final TextureRegion stairsTile;
    private final TextureRegion skullTile;
    private final TextureRegion holeTile;
    private final TextureRegion goldSprite;
    private final TextureRegion potionSprite;
    private final TextureRegion[] projectileFrames;
    private final ActorSprite warriorSprite;
    private final ActorSprite archerSprite;
    private final ActorSprite mageSprite;
    private final ActorSprite ratSprite;
    private final ActorSprite skeletonSprite;
    private final ActorSprite goblinSprite;
    private final Map<BossType, ActorSprite> bossSprites = new HashMap<>();
    private final Map<Integer, Vector2> lastEnemyPositions = new HashMap<>();

    private boolean paused;
    private int pauseSelection;
    private boolean debugHitboxes;
    private boolean journalOpen = true;
    private float journalProgress = 1f;

    public DungeonScreen(HeirsGame game) {
        super(game, VIEW_TILES_W * TILE, VIEW_TILES_H * TILE);
        run = ctx.session.run().orElseThrow(
                () -> new IllegalStateException("dungeon screen requires an active run"));
        dungeon = new RealtimeDungeon(run, ctx.session.balance(), ctx.session.runFactory());
        settings = new SettingsOverlay(ctx);
        dungeonTiles = texture("tilesets/dungeon.png");
        actors = texture("sprites/actors.png");
        projectiles = texture("sprites/projectiles.png");
        for (int i = 0; i < floors.length; i++) {
            floors[i] = region(dungeonTiles, i, 0);
        }
        for (int i = 0; i < wallTops.length; i++) {
            wallTops[i] = region(dungeonTiles, i, 1);
            wallMids[i] = region(dungeonTiles, i + 3, 1);
        }
        wallGoo = region(dungeonTiles, 6, 1);
        wallGooBase = region(dungeonTiles, 7, 1);
        for (int i = 0; i < banners.length; i++) {
            banners[i] = region(dungeonTiles, i, 2);
        }
        stairsTile = region(dungeonTiles, 4, 2);
        skullTile = region(dungeonTiles, 6, 2);
        holeTile = region(dungeonTiles, 7, 2);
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
        bossSprites.put(BossType.BONE_WARDEN,
                new ActorSprite("sprites/bosses/bone_warden.png", 64));
        bossSprites.put(BossType.PLAGUE_BRUTE,
                new ActorSprite("sprites/bosses/plague_brute.png", 64));
        bossSprites.put(BossType.ABYSS_SORCERER,
                new ActorSprite("sprites/bosses/abyss_sorcerer.png", 64));
    }

    private static Texture texture(String path) {
        Texture texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        return texture;
    }

    private static TextureRegion region(Texture texture, int index) {
        return new TextureRegion(texture, index * 16, 0, 16, 16);
    }

    private static TextureRegion region(Texture texture, int column, int row) {
        return new TextureRegion(texture, column * 16, row * 16, 16, 16);
    }

    @Override
    public void render(float delta) {
        float wheel = game.consumeScroll();
        if (!settings.isOpen() && wheel != 0f) {
            ctx.settings.adjustCameraZoom(wheel > 0f
                    ? -GameSettings.CAMERA_ZOOM_STEP
                    : GameSettings.CAMERA_ZOOM_STEP);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            debugHitboxes = !debugHitboxes;
        }
        updateJournalAnimation(delta);
        if (paused) {
            if (settings.isOpen()) {
                var mouse = pointerUi();
                settings.handleInput(
                        uiViewport.getWorldWidth(), uiViewport.getWorldHeight(),
                        mouse.x, mouse.y);
            } else {
                handlePause();
            }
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
            if (Gdx.input.isKeyJustPressed(Input.Keys.J)) {
                journalOpen = !journalOpen;
            }
            boolean journalClick = handleJournalClick();
            if (!journalClick && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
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
        fog.update(run, dungeon, worldCamera.position.x, worldCamera.position.y,
                worldViewport.getWorldWidth() * worldCamera.zoom,
                worldViewport.getWorldHeight() * worldCamera.zoom);
        clear(0.02f, 0.02f, 0.03f);
        drawWorld();
        if (debugHitboxes) {
            drawDebugHitboxes();
        }
        drawHud();
        if (paused) {
            if (settings.isOpen()) {
                drawSettings();
            } else {
                drawPause();
            }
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
        bossSprites.values().forEach(sprite -> sprite.update(delta));
    }

    private ActorSprite heroSprite() {
        return switch (run.hero().heroClass()) {
            case WARRIOR -> warriorSprite;
            case ARCHER -> archerSprite;
            case MAGE -> mageSprite;
        };
    }

    private ActorSprite enemySprite(Enemy enemy) {
        if (enemy.isBoss()) {
            return bossSprites.get(enemy.bossType());
        }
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
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            pauseSelection = (pauseSelection + 2) % 3;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            pauseSelection = (pauseSelection + 1) % 3;
        }

        float width = uiViewport.getWorldWidth();
        var mouse = pointerUi();
        for (int i = 0; i < 3; i++) {
            if (pauseContains(i, mouse.x, mouse.y)) {
                pauseSelection = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    activatePause(i);
                    return;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            activatePause(pauseSelection);
        }
    }

    private float pauseTop(int index) {
        return uiViewport.getWorldHeight() * (0.54f - index * 0.08f);
    }

    private boolean pauseContains(int index, float x, float y) {
        return UiLayout.contains(x, y, uiViewport.getWorldWidth() / 2f - 180f,
                pauseTop(index) - 44f, 360f, 44f);
    }

    private void activatePause(int index) {
        switch (index) {
            case 0 -> paused = false;
            case 1 -> settings.open();
            default -> {
                ctx.session.finishRun();
                ctx.save();
                game.goTo(GamePhase.RUN_SUMMARY);
            }
        }
    }

    private void drawSettings() {
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        settings.drawBackdrop(ctx.shapes, uiViewport.getCamera().combined, width, height);
        drawUi(() -> settings.draw(
                ctx.batch, ctx.font, ctx.smallFont, ctx.titleFont, width, height));
    }

    private void updateCamera() {
        float zoom = ctx.settings.cameraZoom();
        worldCamera.zoom = zoom;
        float halfW = worldViewport.getWorldWidth() * zoom / 2f;
        float halfH = worldViewport.getWorldHeight() * zoom / 2f;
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
                drawTerrainTile(grid, x, y);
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
            ActorSprite sprite = enemySprite(enemy);
            TextureRegion frame = sprite.frame(
                    moving, timer > 0f, progress, enemyX > dungeon.heroX());
            drawActor(frame, enemyX, enemyY, sprite.frameSize());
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
        fog.draw(ctx.batch, worldCamera.combined);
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
        drawActor(frame, tileX, tileY, ActorSprite.FRAME_SIZE);
    }

    private void drawActor(TextureRegion frame, float tileX, float tileY, float size) {
        ctx.batch.setColor(Color.WHITE);
        float feetOffset = size / 4f;
        ctx.batch.draw(frame,
                tileX * TILE - size / 2f,
                (MAP_TILES_H - tileY) * TILE - feetOffset,
                size, size);
    }

    private void drawTerrainTile(Grid grid, int x, int y) {
        int hash = tileHash(x, y);
        ctx.batch.setColor(Color.WHITE);
        if (grid.get(x, y) == Tile.WALL) {
            TextureRegion body = hash % 211 == 0 ? wallGoo : wallMids[1];
            drawTileAt(body, x, y);
            if (isFloorBelow(grid, x, y)) {
                drawTileAt(wallTops[wallTopIndex(grid, x, y)], x, y);
                if (hash % 11 == 0) {
                    drawTileAt(banners[hash % banners.length], x, y);
                }
            }
            return;
        }
        drawTileAt(floors[hash % floors.length], x, y);
        if (grid.get(x, y) == Tile.STAIRS_DOWN) {
            drawTileAt(stairsTile, x, y);
        } else if (hash % 97 == 0) {
            drawTileAt(skullTile, x, y);
        } else if (hash % 149 == 0) {
            drawTileAt(holeTile, x, y);
        } else if (hash % 233 == 0) {
            drawTileAt(wallGooBase, x, y);
        }
    }

    private static int wallTopIndex(Grid grid, int x, int y) {
        boolean leftWall = x > 0 && grid.get(x - 1, y) == Tile.WALL;
        boolean rightWall = x + 1 < grid.width() && grid.get(x + 1, y) == Tile.WALL;
        if (!leftWall && rightWall) {
            return 0;
        }
        if (leftWall && !rightWall) {
            return 2;
        }
        return 1;
    }

    private static boolean isFloorBelow(Grid grid, int x, int y) {
        return y + 1 < grid.height() && grid.get(x, y + 1) != Tile.WALL;
    }

    private static int tileHash(int x, int y) {
        return (x * 73856093 ^ y * 19349663) & 0x7fffffff;
    }

    private void drawTileAt(TextureRegion region, int x, int y) {
        ctx.batch.draw(region, x * TILE, (MAP_TILES_H - 1 - y) * TILE, TILE, TILE);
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
        drawHitbox(dungeon.heroX(), dungeon.heroY());
        ctx.shapes.circle(heroPixelX, heroPixelY,
                RealtimeDungeon.BODY_RADIUS * TILE, 24);

        ctx.shapes.setColor(Color.LIME);
        if (run.hero().heroClass() == HeroClass.WARRIOR) {
            ctx.shapes.circle(heroPixelX, heroPixelY,
                    (RealtimeDungeon.HERO_ATTACK_RANGE + RealtimeDungeon.HITBOX_HALF_SIZE) * TILE,
                    32);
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
            drawHitbox(dungeon.enemyX(enemy), dungeon.enemyY(enemy));
            ctx.shapes.circle(x, y, RealtimeDungeon.BODY_RADIUS * TILE, 20);
            ctx.shapes.setColor(new Color(1f, 0.4f, 0.2f, 0.6f));
            ctx.shapes.circle(x, y,
                    (dungeon.enemyAttackRange(enemy) + RealtimeDungeon.HITBOX_HALF_SIZE) * TILE,
                    32);
        }

        ctx.shapes.setColor(Color.YELLOW);
        for (Projectile projectile : dungeon.projectiles()) {
            ctx.shapes.circle(projectile.x() * TILE,
                    (MAP_TILES_H - projectile.y()) * TILE,
                    projectile.radius() * TILE, 12);
        }
        ctx.shapes.end();
    }

    /** Квадратный боевой хитбокс спрайта: 1 клетка вокруг непрерывной позиции. */
    private void drawHitbox(float tileX, float tileY) {
        float centerX = tileX * TILE;
        float centerY = (MAP_TILES_H - tileY) * TILE;
        float half = RealtimeDungeon.HITBOX_HALF_SIZE * TILE;
        ctx.shapes.rect(centerX - half, centerY - half, half * 2f, half * 2f);
    }

    private void drawHud() {
        var hero = run.hero();
        float width = uiViewport.getWorldWidth();
        float height = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.ui.panel(ctx.batch, 10f, height - 120f, 370f, 112f);
            ctx.ui.slot(ctx.batch, 18f, height - 110f, 54f);
            ctx.ui.icon(ctx.batch, classIcon(hero.heroClass()), 25f, height - 103f, 40f);
            ctx.smallFont.setColor(UiSkin.GOLD);
            ctx.smallFont.draw(ctx.batch,
                    Labels.heroClass(hero.heroClass()) + " · ур. " + hero.level()
                            + " · XP " + hero.xp() + "/" + hero.xpToNext(),
                    80f, height - 26f);
            ctx.ui.bar(ctx.batch, 80f, height - 76f, 278f, 22f,
                    UiLayout.fraction(hero.hp(), hero.maxHp()), UiSkin.HP);
            ctx.smallFont.setColor(Color.WHITE);
            ctx.smallFont.draw(ctx.batch, "HP " + hero.hp() + "/" + hero.maxHp(),
                    80f, height - 59f, 270f, Align.right, false);
            ctx.ui.barSmall(ctx.batch, 80f, height - 94f, 278f, 8f,
                    UiLayout.fraction(hero.xp(), hero.xpToNext()), UiSkin.XP);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Способность: " + Labels.ability(hero.ability()),
                    80f, height - 104f);

            ctx.ui.panel(ctx.batch, width - 240f, height - 104f, 228f, 96f);
            drawResource("coin", "Золото " + run.gold(), width - 226f, height - 30f);
            drawResource("skull", "Убийства " + run.kills(), width - 226f, height - 54f);
            drawResource("stairs", "Глубина " + run.depth(), width - 226f, height - 78f);

            drawBossBar(width, height);
            drawAbilityPanel();
            drawInventoryPanel(width);
            drawLogPanel(width, height);
            drawHintBar(width);

            ctx.smallFont.setColor(Color.WHITE);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawResource(String icon, String text, float x, float topY) {
        ctx.ui.icon(ctx.batch, icon, x, topY - 16f, 18f);
        ctx.smallFont.setColor(UiSkin.MUTED);
        ctx.smallFont.draw(ctx.batch, text, x + 24f, topY);
    }

    private void drawBossBar(float width, float height) {
        Enemy boss = null;
        for (Enemy enemy : run.enemies()) {
            if (enemy.isBoss()) {
                boss = enemy;
                break;
            }
        }
        if (boss == null) {
            return;
        }
        float left = 390f;
        float right = width - 250f;
        float w = Math.min(460f, Math.max(260f, right - left));
        float x = left + Math.max(0f, (right - left - w) / 2f);
        float top = height - 112f;
        ctx.ui.icon(ctx.batch, bossIcon(boss.bossType()), x, top + 8f, 34f);
        ctx.smallFont.setColor(0f, 0f, 0f, 0.7f);
        ctx.smallFont.draw(ctx.batch, boss.bossType().displayName(), x + 47f, top + 51f);
        ctx.smallFont.setColor(UiSkin.GOLD);
        ctx.smallFont.draw(ctx.batch, boss.bossType().displayName(), x + 46f, top + 52f);
        ctx.ui.bar(ctx.batch, x + 46f, top + 12f, w - 56f, 22f,
                UiLayout.fraction(boss.hp(), boss.maxHp()), UiSkin.HP);
        ctx.smallFont.setColor(Color.WHITE);
        ctx.smallFont.draw(ctx.batch, boss.hp() + "/" + boss.maxHp(),
                x + 46f, top + 29f, w - 66f, Align.right, false);
    }

    private static String bossIcon(BossType type) {
        return switch (type) {
            case BONE_WARDEN -> "skull";
            case PLAGUE_BRUTE -> "flame";
            case ABYSS_SORCERER -> "orb";
        };
    }

    private void drawAbilityPanel() {
        float x = 10f;
        float y = 38f;
        ctx.ui.panel(ctx.batch, x, y, 210f, 56f);
        ctx.ui.icon(ctx.batch, abilityIcon(run.hero().ability()), x + 10f, y + 12f, 32f);
        ctx.smallFont.setColor(Color.WHITE);
        ctx.smallFont.draw(ctx.batch, Labels.ability(run.hero().ability()), x + 50f, y + 46f);
        float cooldown = dungeon.abilityCooldown();
        ctx.smallFont.setColor(cooldown <= 0f ? UiSkin.READY : UiSkin.GOLD);
        ctx.smallFont.draw(ctx.batch,
                cooldown <= 0f ? "Готово · Space" : String.format("Перезарядка %.1f с", cooldown),
                x + 50f, y + 28f);
    }

    private void drawInventoryPanel(float width) {
        float x = width / 2f - 160f;
        float y = 38f;
        ctx.ui.panel(ctx.batch, x, y, 320f, 56f);
        var items = run.inventory();
        for (int i = 0; i < com.heirs.core.item.Inventory.CAPACITY; i++) {
            float slotX = x + 10f + i * 50f;
            float slotY = y + 11f;
            ctx.ui.slot(ctx.batch, slotX, slotY, 34f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, String.valueOf(i + 1), slotX + 3f, slotY + 32f);
            if (i < items.size()) {
                ctx.ui.icon(ctx.batch, "potion", slotX + 5f, slotY + 4f, 24f);
            }
        }
    }

    private void drawLogPanel(float width, float height) {
        float x = journalX(width);
        float slide = journalSlide();
        float left = Math.max(0f, x);
        float right = Math.min(width, x + JOURNAL_WIDTH);
        boolean hovered = UiLayout.contains(pointerUi().x, pointerUi().y,
                left, JOURNAL_BOTTOM, right - left, JOURNAL_HEIGHT);
        if (slide < 0.5f) {
            ctx.ui.button(ctx.batch, x, JOURNAL_BOTTOM, JOURNAL_WIDTH, JOURNAL_HEIGHT,
                    hovered ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
            ctx.ui.icon(ctx.batch, "scroll", x + 4f,
                    JOURNAL_BOTTOM + JOURNAL_HEIGHT - 40f, 22f);
            ctx.smallFont.setColor(hovered ? UiSkin.GOLD : Color.WHITE);
            ctx.smallFont.draw(ctx.batch, "Ж", x, JOURNAL_BOTTOM + 60f,
                    JOURNAL_TAB_VISIBLE, Align.center, false);
        } else {
            ctx.ui.panel(ctx.batch, x, JOURNAL_BOTTOM, JOURNAL_WIDTH, JOURNAL_HEIGHT);
        }

        float alpha = Math.max(0f, Math.min(1f, (slide - 0.35f) / 0.65f));
        if (alpha <= 0f) {
            return;
        }
        ctx.smallFont.setColor(UiSkin.GOLD.r, UiSkin.GOLD.g, UiSkin.GOLD.b, alpha);
        ctx.smallFont.draw(ctx.batch, "Журнал", x + 12f, JOURNAL_BOTTOM + 134f);
        ctx.smallFont.setColor(UiSkin.MUTED.r, UiSkin.MUTED.g, UiSkin.MUTED.b, alpha);
        ctx.smallFont.draw(ctx.batch, "J / ЛКМ — свернуть", x, JOURNAL_BOTTOM + 134f,
                JOURNAL_WIDTH - 12f, Align.right, false);
        List<String> lines = log.lines();
        if (lines.isEmpty()) {
            ctx.smallFont.draw(ctx.batch, "Пока тихо", x + 12f, JOURNAL_BOTTOM + 112f);
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            if (i == lines.size() - 1) {
                ctx.smallFont.setColor(1f, 1f, 1f, alpha);
            } else {
                ctx.smallFont.setColor(UiSkin.MUTED.r, UiSkin.MUTED.g, UiSkin.MUTED.b, alpha);
            }
            ctx.smallFont.draw(ctx.batch, lines.get(i), x + 12f,
                    JOURNAL_BOTTOM + 112f - i * 18f);
        }
        ctx.smallFont.setColor(Color.WHITE);
    }

    private boolean handleJournalClick() {
        if (!Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            return false;
        }
        float width = uiViewport.getWorldWidth();
        var mouse = pointerUi();
        float x = journalX(width);
        float left = Math.max(0f, x);
        float right = Math.min(width, x + JOURNAL_WIDTH);
        if (right > left && UiLayout.contains(mouse.x, mouse.y, left, JOURNAL_BOTTOM,
                right - left, JOURNAL_HEIGHT)) {
            journalOpen = !journalOpen;
            return true;
        }
        return false;
    }

    private void updateJournalAnimation(float delta) {
        float target = journalOpen ? 1f : 0f;
        float step = Math.min(delta, 0.1f) / JOURNAL_ANIMATION;
        if (journalProgress < target) {
            journalProgress = Math.min(target, journalProgress + step);
        } else if (journalProgress > target) {
            journalProgress = Math.max(target, journalProgress - step);
        }
    }

    private float journalSlide() {
        float t = Math.max(0f, Math.min(1f, journalProgress));
        return t * t * (3f - 2f * t);
    }

    private float journalX(float width) {
        float closed = width - JOURNAL_TAB_VISIBLE;
        float open = width - JOURNAL_WIDTH - 12f;
        return closed + (open - closed) * journalSlide();
    }

    private void drawHintBar(float width) {
        ctx.ui.panel(ctx.batch, 10f, 8f, width - 20f, 24f);
        ctx.smallFont.setColor(UiSkin.MUTED);
        ctx.smallFont.draw(ctx.batch,
                "ЛКМ — атака · WASD — движение · Space — способность · H — хитбоксы · J — журнал · Enter — спуск · Esc — пауза",
                0f, 25f, width, Align.center, false);
    }

    private static String classIcon(HeroClass heroClass) {
        return switch (heroClass) {
            case WARRIOR -> "sword";
            case ARCHER -> "bow";
            case MAGE -> "staff";
        };
    }

    private static String abilityIcon(com.heirs.core.meta.Ability ability) {
        return switch (ability) {
            case DASH -> "boots";
            case SHIELD -> "shield";
            case ARROW_VOLLEY -> "bow";
            case FIREBALL -> "flame";
            case HEAL -> "heart";
        };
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
            ctx.ui.panel(ctx.batch, width / 2f - 220f, height / 2f - 190f, 440f, 380f);
            ctx.titleFont.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Пауза", 0, height * 0.70f, width, Align.center, false);
            drawPauseButton(0, "Продолжить", "play");
            drawPauseButton(1, "Настройки", "gear");
            drawPauseButton(2, "Выйти из забега", "door");
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch,
                    "Стрелки/мышь — выбор, Enter/ЛКМ — подтвердить, Esc — продолжить",
                    0, height * 0.30f, width, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawPauseButton(int index, String label, String icon) {
        boolean active = pauseSelection == index;
        ctx.ui.button(ctx.batch, ctx.font, uiViewport.getWorldWidth() / 2f - 180f,
                pauseTop(index) - 44f, 360f, 44f, label, icon,
                active ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
    }

    @Override
    public void dispose() {
        fog.dispose();
        warriorSprite.dispose();
        archerSprite.dispose();
        mageSprite.dispose();
        ratSprite.dispose();
        skeletonSprite.dispose();
        goblinSprite.dispose();
        bossSprites.values().forEach(ActorSprite::dispose);
        projectiles.dispose();
        dungeonTiles.dispose();
        actors.dispose();
    }
}
