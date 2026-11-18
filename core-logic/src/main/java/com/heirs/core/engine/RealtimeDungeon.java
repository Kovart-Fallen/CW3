package com.heirs.core.engine;

import com.heirs.core.combat.Combat;
import com.heirs.core.combat.DamageRoll;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Ability;
import com.heirs.core.pathfinding.Pathfinder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Режим подземелья в реальном времени (Soul Knight-like): игрок движется непрерывно,
 * автоматически атакует ближайшего врага, враги преследуют и атакуют по кулдауну.
 *
 * <p>Пошаговый {@link TurnProcessor} остаётся для replay/тестов и юнитов; этот класс —
 * отдельный слой реального времени. Он работает поверх {@link RunState}: HP, золото,
 * предметы, опыт и смерти обновляются в том же состоянии.
 */
public final class RealtimeDungeon {

    public static final float HERO_SPEED = 3.4f;
    public static final float ENEMY_SPEED = 1.55f;
    public static final float BODY_RADIUS = 0.28f;
    public static final float HERO_ATTACK_RANGE = 1.35f;
    public static final float HERO_ATTACK_COOLDOWN = 0.55f;
    public static final float ENEMY_ATTACK_RANGE = 1.15f;
    public static final float ENEMY_ATTACK_COOLDOWN = 1.05f;
    private static final float PATH_REFRESH = 0.30f;
    private static final float MAX_STEP = 0.18f;

    private final RunState state;
    private final BalanceConfig balance;
    private final FloorTransition factory;
    private final Map<Integer, Position> enemies = new HashMap<>();
    private final Map<Integer, List<Point>> paths = new HashMap<>();
    private final Map<Integer, Float> enemyCooldowns = new HashMap<>();
    private final List<GameEvent> events = new ArrayList<>();

    private float heroX;
    private float heroY;
    private float attackCooldown;
    private float abilityCooldown;
    private float pathTimer;
    private Direction facing = Direction.EAST;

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
        if (moveX != 0f || moveY != 0f) {
            facing = Math.abs(moveX) >= Math.abs(moveY)
                    ? (moveX >= 0 ? Direction.EAST : Direction.WEST)
                    : (moveY >= 0 ? Direction.SOUTH : Direction.NORTH);
        }
        moveHero(moveX, moveY, dt);
        pickUpAtHero();
        attackCooldown = Math.max(0f, attackCooldown - dt);
        abilityCooldown = Math.max(0f, abilityCooldown - dt);
        if (attackCooldown <= 0f) {
            attackNearestEnemy();
        }
        updateEnemies(dt);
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
        for (Enemy enemy : state.enemies()) {
            enemies.put(enemy.id(), center(enemy.position()));
            enemyCooldowns.put(enemy.id(), 0f);
        }
        pathTimer = 0f;
        attackCooldown = 0f;
        abilityCooldown = 0f;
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

    private void attackNearestEnemy() {
        Enemy target = nearestEnemy(HERO_ATTACK_RANGE);
        if (target == null) {
            return;
        }
        damageEnemy(target, state.hero().atk());
        attackCooldown = HERO_ATTACK_COOLDOWN;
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
        if (Math.abs(to.x - heroX) < 1e-4 && Math.abs(to.y - heroY) < 1e-4) {
            return false;
        }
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
            events.add(new GameEvent.Died(target.id()));
            for (int level : state.hero().gainXp(target.type().baseXp())) {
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
            Position position = position(enemy);
            float distance = distance(heroX, heroY, position.x, position.y);
            if (distance <= ENEMY_ATTACK_RANGE) {
                float cooldown = enemyCooldowns.getOrDefault(enemy.id(), 0f) - delta;
                if (cooldown <= 0f) {
                    attackHero(enemy);
                    cooldown = ENEMY_ATTACK_COOLDOWN;
                }
                enemyCooldowns.put(enemy.id(), cooldown);
                continue;
            }
            List<Point> path = paths.get(enemy.id());
            if (path == null || path.isEmpty()) {
                continue;
            }
            Point next = path.get(0);
            Position target = center(next);
            float step = ENEMY_SPEED * delta;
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

    private void attackHero(Enemy enemy) {
        Hero hero = state.hero();
        DamageRoll roll = Combat.roll(enemy.atk(), hero.def(), state.random(), balance);
        int absorbed = hero.absorbWithShield(roll.damage());
        int damage = roll.damage() - absorbed;
        events.add(new GameEvent.Attacked(enemy.id(), hero.id()));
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
        return enemies.computeIfAbsent(enemy.id(), id -> center(enemy.position()));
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

    private static final class Position {
        float x;
        float y;

        Position(float x, float y) {
            this.x = x;
            this.y = y;
        }
    }
}
