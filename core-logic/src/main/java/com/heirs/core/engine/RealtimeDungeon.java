package com.heirs.core.engine;

import com.heirs.core.combat.Combat;
import com.heirs.core.combat.DamageRoll;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.BossType;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.pathfinding.Pathfinder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Режим подземелья в реальном времени (Soul Knight-like): игрок движется непрерывно,
 * атакует по ЛКМ в сторону курсора, враги преследуют и используют разные атаки
 * (рывок, костяной снаряд, кислотная колба).
 *
 * <p>Пошаговый {@link TurnProcessor} остаётся для replay/тестов и юнитов; этот класс —
 * отдельный слой реального времени. Он работает поверх {@link RunState}: HP, золото,
 * предметы, опыт и смерти обновляются в том же состоянии.
 */
public final class RealtimeDungeon {

    public static final float HERO_SPEED = 3.4f;
    public static final float ENEMY_SPEED = 1.55f;
    public static final float BODY_RADIUS = 0.28f;
    /** Половина стороны спрайтового хитбокса: тело персонажа занимает 1 клетку (16×16). */
    public static final float HITBOX_HALF_SIZE = 0.5f;
    public static final float HERO_ATTACK_RANGE = 1.35f;
    public static final float HERO_ATTACK_COOLDOWN = 0.45f;
    public static final float ARCHER_ATTACK_COOLDOWN = 0.55f;
    public static final float MAGE_ATTACK_COOLDOWN = 0.75f;
    public static final float ENEMY_ATTACK_RANGE = 1.15f;
    public static final float ENEMY_ATTACK_COOLDOWN = 1.05f;
    public static final float HERO_ATTACK_ANIMATION = 0.28f;
    public static final float ENEMY_ATTACK_ANIMATION = 0.34f;
    public static final float PROJECTILE_RADIUS = 0.12f;
    public static final float MAGE_AOE_RADIUS = 1.2f;
    public static final float GOBLIN_AOE_RADIUS = 0.9f;
    public static final float SKELETON_ATTACK_RANGE = 5.0f;
    public static final float GOBLIN_ATTACK_RANGE = 4.0f;
    private static final float PATH_REFRESH = 0.30f;
    private static final float MAX_STEP = 0.18f;
    private static final float ARROW_SPEED = 9.0f;
    private static final float MAGIC_BOLT_SPEED = 6.5f;
    private static final float BONE_SPEED = 5.5f;
    private static final float FLASK_SPEED = 4.2f;
    private static final float HERO_PROJECTILE_LIFE = 1.5f;
    private static final float ENEMY_PROJECTILE_LIFE = 1.8f;

    private final RunState state;
    private final BalanceConfig balance;
    private final FloorTransition factory;
    private final Map<Integer, Position> enemies = new HashMap<>();
    private final Map<Integer, List<Point>> paths = new HashMap<>();
    private final Map<Integer, Float> enemyCooldowns = new HashMap<>();
    private final Map<Integer, Float> enemyAttackTimers = new HashMap<>();
    private final Map<Integer, Integer> bossAttackCounter = new HashMap<>();
    private final List<Projectile> projectiles = new ArrayList<>();
    private final List<GameEvent> events = new ArrayList<>();

    private float heroX;
    private float heroY;
    private float attackCooldown;
    private float abilityCooldown;
    private float heroAttackTimer;
    private float pathTimer;
    private int nextProjectileId = 1;
    private Direction facing = Direction.EAST;
    private boolean facingLeft;

    public RealtimeDungeon(RunState state, BalanceConfig balance) {
        this(state, balance, new RunFactory());
    }

    /** Realtime-слой с явной фабрикой этажей (нужна для шаблонов Tiled и тестов спуска). */
    public RealtimeDungeon(RunState state, BalanceConfig balance, FloorTransition factory) {
        this.state = Objects.requireNonNull(state, "state");
        this.balance = Objects.requireNonNull(balance, "balance");
        this.factory = Objects.requireNonNull(factory, "factory");
        resetActors();
    }

    public RunState state() {
        return state;
    }

    public float heroX() {
        return heroX;
    }

    public float heroY() {
        return heroY;
    }

    public float enemyX(Enemy enemy) {
        return position(enemy).x;
    }

    public float enemyY(Enemy enemy) {
        return position(enemy).y;
    }

    public float attackCooldown() {
        return attackCooldown;
    }

    public float abilityCooldown() {
        return abilityCooldown;
    }

    /** Оставшееся время анимации атаки героя; 0 — герой не атакует. */
    public float heroAttackTimer() {
        return heroAttackTimer;
    }

    /** Оставшееся время анимации атаки врага; 0 — враг не атакует. */
    public float enemyAttackTimer(Enemy enemy) {
        Objects.requireNonNull(enemy, "enemy");
        return enemyAttackTimers.getOrDefault(enemy.id(), 0f);
    }

    public boolean heroFacingLeft() {
        return facingLeft;
    }

    /** Дальность текущей атаки врага — для debug-хитбоксов. */
    public float enemyAttackRange(Enemy enemy) {
        Objects.requireNonNull(enemy, "enemy");
        return attackRange(enemy);
    }

    /** Снаряды в полёте; список только для чтения, элементы обновляются движком. */
    public List<Projectile> projectiles() {
        return List.copyOf(projectiles);
    }

    public boolean onStairs() {
        Point cell = heroCell();
        return state.grid().inBounds(cell)
                && state.grid().get(cell) == Tile.STAIRS_DOWN;
    }

    public boolean isFinished() {
        return state.isFinished();
    }

    /** События, произошедшие с предыдущего вызова; список очищается. */
    public List<GameEvent> drainEvents() {
        List<GameEvent> result = List.copyOf(events);
        events.clear();
        return result;
    }

    /**
     * Один кадр реального времени.
     *
     * @param delta секунды с прошлого кадра (ограничивается 0.1 с)
     * @param moveX -1/0/+1 по X
     * @param moveY -1/0/+1 по Y
     */
    public void update(float delta, float moveX, float moveY) {
        if (state.isFinished() || delta <= 0f) {
            return;
        }
        float dt = Math.min(delta, 0.1f);
        if ((moveX != 0f || moveY != 0f) && heroAttackTimer <= 0f) {
            facing = Math.abs(moveX) >= Math.abs(moveY)
                    ? (moveX >= 0 ? Direction.EAST : Direction.WEST)
                    : (moveY >= 0 ? Direction.SOUTH : Direction.NORTH);
            if (moveX < 0f) {
                facingLeft = true;
            } else if (moveX > 0f) {
                facingLeft = false;
            }
        }
        moveHero(moveX, moveY, dt);
        pickUpAtHero();
        attackCooldown = Math.max(0f, attackCooldown - dt);
        abilityCooldown = Math.max(0f, abilityCooldown - dt);
        heroAttackTimer = Math.max(0f, heroAttackTimer - dt);
        updateEnemies(dt);
        updateProjectiles(dt);
        state.updateFov();
    }

    /** Спуск на следующий этаж с клетки лестницы. */
    public boolean descend() {
        if (!onStairs() || state.isFinished()) {
            return false;
        }
        int from = state.depth();
        factory.enterFloor(state, from + 1);
        events.add(new GameEvent.Descended(from, from + 1));
        resetActors();
        return true;
    }

    private void resetActors() {
        heroX = state.hero().position().x() + 0.5f;
        heroY = state.hero().position().y() + 0.5f;
        enemies.clear();
        paths.clear();
        enemyCooldowns.clear();
        enemyAttackTimers.clear();
        bossAttackCounter.clear();
        projectiles.clear();
        for (Enemy enemy : state.enemies()) {
            enemies.put(enemy.id(), center(enemy.position()));
            enemyCooldowns.put(enemy.id(), 0f);
        }
        pathTimer = 0f;
        attackCooldown = 0f;
        abilityCooldown = 0f;
        heroAttackTimer = 0f;
        nextProjectileId = 1;
        facingLeft = false;
        state.updateFov();
    }

    private void moveHero(float moveX, float moveY, float delta) {
        if (moveX == 0f && moveY == 0f) {
            return;
        }
        Position position = new Position(heroX, heroY);
        moveWithCollision(position, moveX, moveY, HERO_SPEED * delta, BODY_RADIUS);
        heroX = position.x;
        heroY = position.y;
        state.hero().moveTo(heroCell());
    }

    private void pickUpAtHero() {
        Point cell = heroCell();
        Optional<GoldPile> gold = state.goldAt(cell);
        if (gold.isPresent()) {
            GoldPile pile = gold.get();
            int amount = state.hero().trait().applyGold(pile.amount());
            state.removeGoldPile(pile);
            state.addGold(amount);
            events.add(new GameEvent.GoldPicked(pile.position(), amount));
        }
        Optional<FloorItem> item = state.itemAt(cell);
        if (item.isPresent() && state.inventory().add(item.get().item())) {
            state.removeFloorItem(item.get());
            events.add(new GameEvent.ItemPicked(cell, item.get().item()));
        }
    }

    /**
     * Базовая атака по ЛКМ: направление задаётся вектором от героя к курсору.
     * Воин бьёт в конусе, лучник выпускает стрелу, маг — взрывной снаряд.
     *
     * @return true, если атака началась; false на кулдауне или после смерти
     */
    public boolean attack(float aimX, float aimY) {
        if (state.isFinished() || attackCooldown > 0f) {
            return false;
        }
        Hero hero = state.hero();
        float length = (float) Math.hypot(aimX, aimY);
        float nx;
        float ny;
        if (length < 1e-4f) {
            nx = facing.dx();
            ny = facing.dy();
        } else {
            nx = aimX / length;
            ny = aimY / length;
        }
        facing = Math.abs(nx) >= Math.abs(ny)
                ? (nx >= 0f ? Direction.EAST : Direction.WEST)
                : (ny >= 0f ? Direction.SOUTH : Direction.NORTH);
        if (nx < -1e-4f) {
            facingLeft = true;
        } else if (nx > 1e-4f) {
            facingLeft = false;
        }

        heroAttackTimer = HERO_ATTACK_ANIMATION;
        switch (hero.heroClass()) {
            case WARRIOR -> {
                meleeAttack(nx, ny);
                attackCooldown = HERO_ATTACK_COOLDOWN;
            }
            case ARCHER -> {
                spawnProjectile(ProjectileType.ARROW, hero.atk(), ARROW_SPEED, 0f,
                        nx, ny, HERO_PROJECTILE_LIFE);
                attackCooldown = ARCHER_ATTACK_COOLDOWN;
            }
            case MAGE -> {
                spawnProjectile(ProjectileType.MAGIC_BOLT, hero.atk(), MAGIC_BOLT_SPEED,
                        MAGE_AOE_RADIUS, nx, ny, HERO_PROJECTILE_LIFE);
                attackCooldown = MAGE_ATTACK_COOLDOWN;
            }
        }
        state.updateFov();
        return true;
    }

    private void meleeAttack(float nx, float ny) {
        for (Enemy enemy : List.copyOf(state.enemies())) {
            Position position = position(enemy);
            float dx = position.x - heroX;
            float dy = position.y - heroY;
            float distance = (float) Math.hypot(dx, dy);
            if (distance < 1e-5f
                    || distanceToHitbox(heroX, heroY, position.x, position.y)
                            > HERO_ATTACK_RANGE) {
                continue;
            }
            float dot = (dx * nx + dy * ny) / distance;
            if (dot >= 0.35f && lineOfSight(heroX, heroY, position.x, position.y)) {
                damageEnemy(enemy, state.hero().atk());
            }
        }
    }

    private void spawnProjectile(
            ProjectileType type,
            int damage,
            float speed,
            float aoeRadius,
            float nx,
            float ny,
            float life) {
        projectiles.add(new Projectile(
                nextProjectileId++,
                type,
                state.hero().id(),
                damage,
                PROJECTILE_RADIUS,
                aoeRadius,
                heroX + nx * 0.35f,
                heroY + ny * 0.35f,
                nx * speed,
                ny * speed,
                life));
    }

    /**
     * Применяет способность героя: HEAL/SHIELD срабатывают сразу, DASH — в последнем
     * направлении, ARROW_VOLLEY/FIREBALL выбирают ближайшего врага в радиусе 5.
     */
    public boolean useAbility() {
        if (state.isFinished() || abilityCooldown > 0f) {
            return false;
        }
        Hero hero = state.hero();
        Ability ability = hero.ability();
        boolean used = switch (ability) {
            case HEAL -> {
                if (hero.hp() >= hero.maxHp()) {
                    yield false;
                }
                int before = hero.hp();
                hero.heal((3 * hero.maxHp() + 9) / 10);
                events.add(new GameEvent.AbilityUsed(hero.id(), ability));
                events.add(new GameEvent.Healed(hero.id(), hero.hp() - before, hero.hp()));
                yield true;
            }
            case SHIELD -> {
                hero.activateShield();
                events.add(new GameEvent.AbilityUsed(hero.id(), ability));
                events.add(new GameEvent.ShieldActivated(
                        hero.id(), Hero.SHIELD_ABSORPTION, Hero.SHIELD_TURNS));
                yield true;
            }
            case DASH -> dash();
            case ARROW_VOLLEY -> {
                Enemy target = nearestEnemy(5f);
                if (target == null) {
                    yield false;
                }
                events.add(new GameEvent.AbilityUsed(hero.id(), ability));
                damageEnemy(target, hero.atk() * 3 / 2);
                yield true;
            }
            case FIREBALL -> {
                Enemy target = nearestEnemy(5f);
                if (target == null) {
                    yield false;
                }
                events.add(new GameEvent.AbilityUsed(hero.id(), ability));
                damageEnemy(target, hero.atk() * 2);
                yield true;
            }
        };
        if (used) {
            abilityCooldown = Math.max(1, ability.cooldown());
            state.updateFov();
        }
        return used;
    }

    private boolean dash() {
        Position to = new Position(heroX, heroY);
        moveWithCollision(to, facing.dx(), facing.dy(), 3f, BODY_RADIUS);
        heroX = to.x;
        heroY = to.y;
        state.hero().moveTo(heroCell());
        events.add(new GameEvent.AbilityUsed(state.hero().id(), Ability.DASH));
        return true;
    }

    private Enemy nearestEnemy(float range) {
        Enemy target = null;
        float best = Float.MAX_VALUE;
        for (Enemy enemy : state.enemies()) {
            if (!enemy.isAlive()) {
                continue;
            }
            Position position = position(enemy);
            float distance = distance(heroX, heroY, position.x, position.y);
            if (distance <= range && distance < best) {
                best = distance;
                target = enemy;
            }
        }
        return target;
    }

    private void damageEnemy(Enemy target, int attack) {
        DamageRoll roll = Combat.roll(attack, target.def(), state.random(), balance);
        events.add(new GameEvent.Attacked(state.hero().id(), target.id()));
        target.damage(roll.damage());
        events.add(new GameEvent.Damaged(target.id(), roll.damage(), target.hp()));
        if (!target.isAlive()) {
            state.removeEnemy(target);
            state.recordKill();
            enemies.remove(target.id());
            paths.remove(target.id());
            enemyCooldowns.remove(target.id());
            enemyAttackTimers.remove(target.id());
            bossAttackCounter.remove(target.id());
            events.add(new GameEvent.Died(target.id()));
            for (int level : state.hero().gainXp(target.xpReward())) {
                events.add(new GameEvent.LevelUp(state.hero().id(), level));
            }
        }
    }

    private void updateEnemies(float delta) {
        pathTimer -= delta;
        if (pathTimer <= 0f) {
            pathTimer = PATH_REFRESH;
            recomputePaths();
        }
        for (Enemy enemy : state.enemies()) {
            if (!enemy.isAlive()) {
                continue;
            }
            float attackTimer = enemyAttackTimers.getOrDefault(enemy.id(), 0f) - delta;
            if (attackTimer > 0f) {
                enemyAttackTimers.put(enemy.id(), attackTimer);
            } else {
                enemyAttackTimers.remove(enemy.id());
            }
            Position position = position(enemy);
            float range = attackRange(enemy);
            if (distanceToHitbox(position.x, position.y, heroX, heroY) <= range
                    && lineOfSight(position.x, position.y, heroX, heroY)) {
                float cooldown = enemyCooldowns.getOrDefault(enemy.id(), 0f) - delta;
                if (cooldown <= 0f) {
                    attackEnemy(enemy);
                    cooldown = attackCooldown(enemy);
                }
                enemyCooldowns.put(enemy.id(), cooldown);
                if (state.isFinished()) {
                    return;
                }
                continue;
            }
            List<Point> path = paths.get(enemy.id());
            if (path == null || path.isEmpty()) {
                continue;
            }
            Point next = path.get(0);
            Position target = center(next);
            float step = ENEMY_SPEED * speedFactor(enemy) * delta;
            Position moved = new Position(position.x, position.y);
            moveWithCollision(moved, target.x - moved.x, target.y - moved.y, step, BODY_RADIUS);
            position.x = moved.x;
            position.y = moved.y;
            enemy.moveTo(new Point((int) Math.floor(position.x), (int) Math.floor(position.y)));
            if (distance(position.x, position.y, target.x, target.y) < 0.1f) {
                path.remove(0);
            }
            if (state.isFinished()) {
                return;
            }
        }
    }

    private static float attackRange(Enemy enemy) {
        if (enemy.bossType() != null) {
            return enemy.bossType().attackRange();
        }
        return switch (enemy.type()) {
            case RAT -> ENEMY_ATTACK_RANGE;
            case SKELETON -> SKELETON_ATTACK_RANGE;
            case GOBLIN -> GOBLIN_ATTACK_RANGE;
        };
    }

    private static float attackCooldown(Enemy enemy) {
        if (enemy.bossType() != null) {
            return enemy.bossType().attackCooldown();
        }
        return switch (enemy.type()) {
            case RAT -> ENEMY_ATTACK_COOLDOWN;
            case SKELETON -> 1.8f;
            case GOBLIN -> 2.2f;
        };
    }

    private static float speedFactor(Enemy enemy) {
        return enemy.bossType() == null ? 1f : enemy.bossType().speedFactor();
    }

    private void attackEnemy(Enemy enemy) {
        if (enemy.bossType() != null) {
            bossAttack(enemy, enemy.bossType());
            enemyAttackTimers.put(enemy.id(), ENEMY_ATTACK_ANIMATION);
            return;
        }
        switch (enemy.type()) {
            case RAT -> ratLunge(enemy);
            case SKELETON -> spawnEnemyProjectile(
                    enemy, ProjectileType.BONE, BONE_SPEED, 0f);
            case GOBLIN -> spawnEnemyProjectile(
                    enemy, ProjectileType.ACID_FLASK, FLASK_SPEED, GOBLIN_AOE_RADIUS);
        }
        enemyAttackTimers.put(enemy.id(), ENEMY_ATTACK_ANIMATION);
    }

    private void bossAttack(Enemy enemy, BossType boss) {
        int count = bossAttackCounter.merge(enemy.id(), 1, Integer::sum) - 1;
        switch (boss) {
            case BONE_WARDEN -> {
                spawnBossFan(enemy, ProjectileType.BONE, BONE_SPEED, 0f, 5, 0.32f);
                if (distanceToHitbox(position(enemy).x, position(enemy).y, heroX, heroY)
                        <= 2.2f) {
                    damageHero(enemy.id(), enemy.atk());
                }
            }
            case PLAGUE_BRUTE -> {
                if (count % 2 == 0) {
                    bossLunge(enemy, 1.2f);
                } else {
                    spawnBossFan(enemy, ProjectileType.ACID_FLASK, FLASK_SPEED,
                            GOBLIN_AOE_RADIUS, 3, 0.45f);
                }
                if (distanceToHitbox(position(enemy).x, position(enemy).y, heroX, heroY)
                        <= 2.2f) {
                    damageHero(enemy.id(), enemy.atk());
                }
            }
            case ABYSS_SORCERER -> {
                if (count % 3 == 2) {
                    teleportBoss(enemy);
                }
                spawnBossFan(enemy, ProjectileType.MAGIC_BOLT, MAGIC_BOLT_SPEED,
                        1.0f, 3, 0.35f);
            }
        }
    }

    private void bossLunge(Enemy enemy, float distance) {
        Position position = position(enemy);
        Position moved = new Position(position.x, position.y);
        moveWithCollision(moved, heroX - moved.x, heroY - moved.y, distance, BODY_RADIUS);
        position.x = moved.x;
        position.y = moved.y;
        enemy.moveTo(new Point((int) Math.floor(position.x), (int) Math.floor(position.y)));
    }

    private void spawnBossFan(
            Enemy enemy, ProjectileType type, float speed, float aoeRadius,
            int count, float spread) {
        Position position = position(enemy);
        float baseAngle = (float) Math.atan2(heroY - position.y, heroX - position.x);
        for (int i = 0; i < count; i++) {
            float angle = baseAngle + (i - (count - 1) / 2f) * spread;
            spawnEnemyProjectile(enemy, type, speed, aoeRadius,
                    (float) Math.cos(angle), (float) Math.sin(angle));
        }
    }

    private void teleportBoss(Enemy enemy) {
        for (int radius = 6; radius >= 4; radius--) {
            for (int step = 0; step < 16; step++) {
                double angle = Math.PI * 2.0 * step / 16.0;
                int cellX = (int) Math.floor(heroX + Math.cos(angle) * radius);
                int cellY = (int) Math.floor(heroY + Math.sin(angle) * radius);
                float x = cellX + 0.5f;
                float y = cellY + 0.5f;
                if (walkable(x, y) && lineOfSight(x, y, heroX, heroY)) {
                    Position position = position(enemy);
                    position.x = x;
                    position.y = y;
                    enemy.moveTo(new Point(cellX, cellY));
                    return;
                }
            }
        }
    }

    private void ratLunge(Enemy enemy) {
        Position position = position(enemy);
        Position moved = new Position(position.x, position.y);
        moveWithCollision(moved, heroX - moved.x, heroY - moved.y, 0.45f, BODY_RADIUS);
        position.x = moved.x;
        position.y = moved.y;
        enemy.moveTo(new Point((int) Math.floor(position.x), (int) Math.floor(position.y)));
        if (distanceToHitbox(position.x, position.y, heroX, heroY)
                <= ENEMY_ATTACK_RANGE) {
            attackHero(enemy);
        }
    }

    private void spawnEnemyProjectile(
            Enemy enemy, ProjectileType type, float speed, float aoeRadius) {
        Position position = position(enemy);
        float dx = heroX - position.x;
        float dy = heroY - position.y;
        float length = (float) Math.hypot(dx, dy);
        float nx = length < 1e-4f ? 1f : dx / length;
        float ny = length < 1e-4f ? 0f : dy / length;
        spawnEnemyProjectile(enemy, type, speed, aoeRadius, nx, ny);
    }

    private void spawnEnemyProjectile(
            Enemy enemy, ProjectileType type, float speed, float aoeRadius,
            float nx, float ny) {
        Position position = position(enemy);
        projectiles.add(new Projectile(
                nextProjectileId++,
                type,
                enemy.id(),
                enemy.atk(),
                PROJECTILE_RADIUS,
                aoeRadius,
                position.x + nx * 0.3f,
                position.y + ny * 0.3f,
                nx * speed,
                ny * speed,
                ENEMY_PROJECTILE_LIFE));
    }

    private void updateProjectiles(float delta) {
        if (state.isFinished()) {
            return;
        }
        Iterator<Projectile> iterator = projectiles.iterator();
        while (iterator.hasNext()) {
            Projectile projectile = iterator.next();
            projectile.advance(delta);
            if (projectile.life() <= 0f || !walkable(projectile.x(), projectile.y())) {
                if (projectile.aoeRadius() > 0f) {
                    if (projectile.ownerId() == Hero.ID) {
                        explodeHeroProjectile(projectile);
                    } else {
                        explodeEnemyProjectile(projectile);
                    }
                }
                iterator.remove();
                continue;
            }
            if (projectile.ownerId() == Hero.ID) {
                Enemy hit = enemyAt(projectile.x(), projectile.y(), projectile.radius());
                if (hit != null) {
                    if (projectile.aoeRadius() > 0f) {
                        explodeHeroProjectile(projectile);
                    } else {
                        damageEnemy(hit, projectile.damage());
                    }
                    iterator.remove();
                }
            } else if (hitsHitbox(projectile.x(), projectile.y(), projectile.radius(),
                    heroX, heroY)) {
                damageHero(projectile.ownerId(), projectile.damage());
                iterator.remove();
            }
        }
    }

    private void explodeHeroProjectile(Projectile projectile) {
        for (Enemy enemy : List.copyOf(state.enemies())) {
            Position position = position(enemy);
            if (hitsHitbox(projectile.x(), projectile.y(), projectile.aoeRadius(),
                    position.x, position.y)) {
                damageEnemy(enemy, projectile.damage());
            }
        }
    }

    private void explodeEnemyProjectile(Projectile projectile) {
        if (hitsHitbox(projectile.x(), projectile.y(), projectile.aoeRadius(),
                heroX, heroY)) {
            damageHero(projectile.ownerId(), projectile.damage());
        }
    }

    private Enemy enemyAt(float x, float y, float radius) {
        for (Enemy enemy : state.enemies()) {
            if (!enemy.isAlive()) {
                continue;
            }
            Position position = position(enemy);
            if (hitsHitbox(x, y, radius, position.x, position.y)) {
                return enemy;
            }
        }
        return null;
    }

    private boolean walkable(float x, float y) {
        return state.grid().isWalkable((int) Math.floor(x), (int) Math.floor(y));
    }

    private void attackHero(Enemy enemy) {
        damageHero(enemy.id(), enemy.atk());
    }

    private void damageHero(int attackerId, int attack) {
        Hero hero = state.hero();
        DamageRoll roll = Combat.roll(attack, hero.def(), state.random(), balance);
        int absorbed = hero.absorbWithShield(roll.damage());
        int damage = roll.damage() - absorbed;
        events.add(new GameEvent.Attacked(attackerId, hero.id()));
        if (absorbed > 0) {
            events.add(new GameEvent.ShieldAbsorbed(hero.id(), absorbed));
        }
        hero.damage(damage);
        events.add(new GameEvent.Damaged(hero.id(), damage, hero.hp()));
        if (!hero.isAlive()) {
            events.add(new GameEvent.Died(hero.id()));
            events.add(new GameEvent.PlayerDied());
            state.markFinished();
        }
    }

    private void recomputePaths() {
        Point heroCell = heroCell();
        for (Enemy enemy : state.enemies()) {
            Position position = position(enemy);
            Point cell = new Point((int) Math.floor(position.x), (int) Math.floor(position.y));
            paths.put(enemy.id(), new ArrayList<>(Pathfinder.findPath(
                            state.grid(), cell, heroCell)
                    .orElse(List.of())));
        }
    }

    private void moveWithCollision(
            Position position, float dx, float dy, float distance, float radius) {
        double length = Math.hypot(dx, dy);
        if (length == 0 || distance <= 0) {
            return;
        }
        float stepX = (float) (dx / length * distance);
        float stepY = (float) (dy / length * distance);
        int parts = Math.max(1, (int) Math.ceil(distance / MAX_STEP));
        float partX = stepX / parts;
        float partY = stepY / parts;
        for (int i = 0; i < parts; i++) {
            if (canStand(state.grid(), position.x + partX, position.y + partY, radius)) {
                position.x += partX;
                position.y += partY;
            } else if (canStand(state.grid(), position.x + partX, position.y, radius)) {
                position.x += partX;
            } else if (canStand(state.grid(), position.x, position.y + partY, radius)) {
                position.y += partY;
            } else {
                break;
            }
        }
    }

    private static boolean canStand(Grid grid, float x, float y, float radius) {
        for (float px : new float[] {x - radius, x + radius}) {
            for (float py : new float[] {y - radius, y + radius}) {
                if (!grid.isWalkable((int) Math.floor(px), (int) Math.floor(py))) {
                    return false;
                }
            }
        }
        return true;
    }

    private Position position(Enemy enemy) {
        return enemies.get(enemy.id());
    }

    private Point heroCell() {
        return new Point((int) Math.floor(heroX), (int) Math.floor(heroY));
    }

    private static Position center(Point cell) {
        return new Position(cell.x() + 0.5f, cell.y() + 0.5f);
    }

    private static float distance(float x1, float y1, float x2, float y2) {
        return (float) Math.hypot(x2 - x1, y2 - y1);
    }

    /**
     * Расстояние от точки до квадратного хитбокса тела с центром в непрерывной
     * позиции спрайта. Внутри тела и на его границе расстояние равно нулю.
     */
    static float distanceToHitbox(float x, float y, float centerX, float centerY) {
        float dx = Math.max(0f, Math.abs(x - centerX) - HITBOX_HALF_SIZE);
        float dy = Math.max(0f, Math.abs(y - centerY) - HITBOX_HALF_SIZE);
        return (float) Math.hypot(dx, dy);
    }

    /** Пересекается ли круг (x, y, radius) с квадратным хитбоксом тела. */
    static boolean hitsHitbox(float x, float y, float radius, float centerX, float centerY) {
        return distanceToHitbox(x, y, centerX, centerY) <= radius;
    }

    /** Проверка прямой видимости по сетке; стены блокируют атаки и выстрелы. */
    private boolean lineOfSight(float x1, float y1, float x2, float y2) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.hypot(dx, dy);
        int steps = Math.max(1, (int) Math.ceil(length / 0.2f));
        for (int i = 1; i < steps; i++) {
            float t = i / (float) steps;
            int cellX = (int) Math.floor(x1 + dx * t);
            int cellY = (int) Math.floor(y1 + dy * t);
            if (!state.grid().isWalkable(cellX, cellY)) {
                return false;
            }
        }
        return true;
    }

    private static final class Position {
        float x;
        float y;

        Position(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }
}
