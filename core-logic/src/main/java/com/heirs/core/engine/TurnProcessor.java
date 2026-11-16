package com.heirs.core.engine;

import com.heirs.core.combat.Combat;
import com.heirs.core.combat.DamageRoll;
import com.heirs.core.dungeon.GridPaths;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.pathfinding.Pathfinder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Обработчик одного хода (ТЗ, FR-TRN-01..03): сначала действует игрок, затем по возрастанию id
 * действуют враги. Недопустимая команда не тратит ход и не даёт врагам хода.
 *
 * <p>Урон считается по формуле раздела 6.1 с разбросом и критом ({@link Combat}); за убитого
 * врага герой получает опыт и может повысить уровень (раздел 6.6). Враги действуют по типу
 * (раздел 6.4): RAT преследует в радиусе агро, SKELETON патрулирует вне радиуса, GOBLIN
 * убегает при HP ниже 30% и преследует иначе. Шаг делается по A*, занятые клетки и стены
 * недоступны; за ход враг либо перемещается, либо атакует.
 *
 * <p>Способности (раздел 6.3) применяются командой {@link Command.UseAbility}: DASH и SHIELD
 * реализованы на этом шаге, остальные — в следующих коммитах этапа. Успешное применение
 * запускает перезарядку и не уменьшает её в тот же ход; недопустимое — не тратит ход.
 */
public final class TurnProcessor {

    private final FloorTransition floorTransition;
    private final BalanceConfig balance;

    /** Рабочий обработчик: спуск загружает настоящий следующий этаж через {@link RunFactory}. */
    public TurnProcessor() {
        this(new RunFactory(), BalanceConfig.defaults());
    }

    public TurnProcessor(FloorTransition floorTransition) {
        this(floorTransition, BalanceConfig.defaults());
    }

    /** Обработчик с явными параметрами боя; используется тестами граничных значений. */
    public TurnProcessor(FloorTransition floorTransition, BalanceConfig balance) {
        this.floorTransition = Objects.requireNonNull(floorTransition, "floorTransition");
        this.balance = Objects.requireNonNull(balance, "balance");
    }

    /**
     * Применяет команду к состоянию. Состояние меняется на месте; события возвращаются в
     * порядке возникновения. Для завершённого забега любая команда отвергается.
     */
    public TurnResult apply(RunState state, Command command) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(command, "command");
        if (state.isFinished()) {
            return TurnResult.rejected();
        }

        List<GameEvent> events = new ArrayList<>();
        boolean consumed;
        boolean descended = false;

        if (command instanceof Command.Wait) {
            consumed = true;
        } else if (command instanceof Command.Move move) {
            consumed = applyMove(state, move.direction(), events);
        } else if (command instanceof Command.Descend) {
            consumed = applyDescend(state, events);
            descended = consumed;
        } else if (command instanceof Command.UseAbility useAbility) {
            consumed = applyAbility(state, useAbility.direction(), events);
        } else if (command instanceof Command.UseItem useItem) {
            consumed = applyItem(state, useItem.slot(), events);
        } else {
            throw new IllegalStateException("unknown command: " + command);
        }

        if (!consumed) {
            return new TurnResult(events, false);
        }

        state.incrementTurn();
        if (!descended && !state.isFinished()) {
            enemyTurns(state, events);
        }
        if (!(command instanceof Command.UseAbility)) {
            state.hero().tickCooldown();
        }
        state.hero().tickShield();
        state.updateFov();
        return new TurnResult(events, true);
    }

    private boolean applyMove(RunState state, Direction direction, List<GameEvent> events) {
        Hero hero = state.hero();
        Point target = direction.apply(hero.position());
        if (!state.grid().inBounds(target) || !state.grid().isWalkable(target)) {
            return false;
        }

        Optional<Enemy> enemy = state.enemyAt(target);
        if (enemy.isPresent()) {
            attackEnemy(state, hero, enemy.get(), events);
            return true;
        }

        Point from = hero.position();
        hero.moveTo(target);
        events.add(new GameEvent.Moved(hero.id(), from, target));
        pickUpGold(state, hero, target, events);
        pickUpItem(state, hero, target, events);
        return true;
    }

    private static void pickUpGold(
            RunState state, Hero hero, Point target, List<GameEvent> events) {
        Optional<GoldPile> gold = state.goldAt(target);
        if (gold.isPresent()) {
            GoldPile pile = gold.get();
            int amount = hero.trait().applyGold(pile.amount());
            state.removeGoldPile(pile);
            state.addGold(amount);
            events.add(new GameEvent.GoldPicked(pile.position(), amount));
        }
    }

    private static void pickUpItem(
            RunState state, Hero hero, Point target, List<GameEvent> events) {
        Optional<FloorItem> found = state.itemAt(target);
        if (found.isPresent() && state.inventory().add(found.get().item())) {
            state.removeFloorItem(found.get());
            events.add(new GameEvent.ItemPicked(target, found.get().item()));
        }
    }

    private static boolean applyItem(RunState state, int slot, List<GameEvent> events) {
        Hero hero = state.hero();
        if (slot < 0 || slot >= state.inventory().size()) {
            return false;
        }
        ItemType item = state.inventory().remove(slot);
        int before = hero.hp();
        hero.heal(item.healAmount());
        events.add(new GameEvent.ItemUsed(hero.id(), item, hero.hp() - before, hero.hp()));
        return true;
    }

    private boolean applyAbility(RunState state, Direction direction, List<GameEvent> events) {
        Hero hero = state.hero();
        if (hero.abilityCooldown() > 0) {
            return false;
        }
        boolean used = switch (hero.ability()) {
            case DASH -> dash(state, direction, events);
            case SHIELD -> activateShield(hero, events);
            case ARROW_VOLLEY -> arrowVolley(state, direction, events);
            case FIREBALL -> fireball(state, direction, events);
            case HEAL -> heal(hero, events);
        };
        if (used) {
            hero.startCooldown();
            events.add(0, new GameEvent.AbilityUsed(hero.id(), hero.ability()));
        }
        return used;
    }

    /** Рывок до 3 клеток по свободным клеткам; стена или враг останавливают движение. */
    private static boolean dash(RunState state, Direction direction, List<GameEvent> events) {
        Hero hero = state.hero();
        Point current = hero.position();
        int steps = 0;
        for (int i = 0; i < 3; i++) {
            Point next = direction.apply(current);
            if (!state.grid().isWalkable(next) || state.enemyAt(next).isPresent()) {
                break;
            }
            hero.moveTo(next);
            events.add(new GameEvent.Moved(hero.id(), current, next));
            pickUpGold(state, hero, next, events);
            pickUpItem(state, hero, next, events);
            current = next;
            steps++;
        }
        return steps > 0;
    }

    private static boolean activateShield(Hero hero, List<GameEvent> events) {
        hero.activateShield();
        events.add(new GameEvent.ShieldActivated(
                hero.id(), Hero.SHIELD_ABSORPTION, Hero.SHIELD_TURNS));
        return true;
    }

    /** Залп бьёт первого врага на линии до 5 клеток; стена закрывает линию. */
    private boolean arrowVolley(
            RunState state, Direction direction, List<GameEvent> events) {
        Hero hero = state.hero();
        Enemy target = null;
        Point point = hero.position();
        for (int step = 0; step < 5; step++) {
            point = direction.apply(point);
            if (!state.grid().isWalkable(point)) {
                break;
            }
            Optional<Enemy> enemy = state.enemyAt(point);
            if (enemy.isPresent()) {
                target = enemy.get();
                break;
            }
        }
        if (target == null) {
            return false;
        }
        int attack = hero.atk() * 3 / 2;
        DamageRoll roll = Combat.roll(attack, target.def(), state.random(), balance);
        hitEnemy(state, hero, target, roll.damage(), events);
        return true;
    }

    /** Лечение на {@code ceil(0.3 × maxHP)}, но не выше максимума (ТЗ, 6.3). */
    private static boolean heal(Hero hero, List<GameEvent> events) {
        if (hero.hp() >= hero.maxHp()) {
            return false;
        }
        int nominal = (3 * hero.maxHp() + 9) / 10;
        int amount = Math.min(nominal, hero.maxHp() - hero.hp());
        hero.heal(amount);
        events.add(new GameEvent.Healed(hero.id(), amount, hero.hp()));
        return true;
    }

    /**
     * Огненный шар летит до 5 клеток и взрывается на первом враге или последней клетке.
     * Цель получает удвоенный ATK, соседи — обычный (ТЗ, 6.3).
     */
    private boolean fireball(RunState state, Direction direction, List<GameEvent> events) {
        Hero hero = state.hero();
        Point center = null;
        Enemy direct = null;
        Point point = hero.position();
        for (int step = 0; step < 5; step++) {
            Point next = direction.apply(point);
            if (!state.grid().isWalkable(next)) {
                break;
            }
            point = next;
            center = point;
            Optional<Enemy> enemy = state.enemyAt(point);
            if (enemy.isPresent()) {
                direct = enemy.get();
                break;
            }
        }
        if (center == null) {
            return false;
        }

        List<Enemy> affected = new ArrayList<>();
        if (direct != null) {
            affected.add(direct);
        }
        for (Point neighbour : center.neighbors4()) {
            Optional<Enemy> enemy = state.enemyAt(neighbour);
            if (enemy.isPresent() && enemy.get() != direct) {
                affected.add(enemy.get());
            }
        }
        affected.sort(Comparator.comparingInt(Enemy::id));
        int normalAttack = hero.atk();
        for (Enemy enemy : affected) {
            int attack = enemy == direct ? normalAttack * 2 : normalAttack;
            DamageRoll roll = Combat.roll(attack, enemy.def(), state.random(), balance);
            hitEnemy(state, hero, enemy, roll.damage(), events);
        }
        return true;
    }

    private void attackEnemy(
            RunState state, Hero hero, Enemy enemy, List<GameEvent> events) {
        DamageRoll roll = Combat.roll(hero.atk(), enemy.def(), state.random(), balance);
        hitEnemy(state, hero, enemy, roll.damage(), events);
    }

    /** Применяет уже рассчитанный урон, события и опыт за убийство. */
    private static void hitEnemy(
            RunState state, Hero hero, Enemy enemy, int damage, List<GameEvent> events) {
        events.add(new GameEvent.Attacked(hero.id(), enemy.id()));
        enemy.damage(damage);
        events.add(new GameEvent.Damaged(enemy.id(), damage, enemy.hp()));
        if (!enemy.isAlive()) {
            state.removeEnemy(enemy);
            state.recordKill();
            events.add(new GameEvent.Died(enemy.id()));
            for (int newLevel : hero.gainXp(enemy.type().baseXp())) {
                events.add(new GameEvent.LevelUp(hero.id(), newLevel));
            }
        }
    }

    private boolean applyDescend(RunState state, List<GameEvent> events) {
        Hero hero = state.hero();
        if (!state.grid().inBounds(hero.position())
                || state.grid().get(hero.position()) != Tile.STAIRS_DOWN) {
            return false;
        }
        int fromDepth = state.depth();
        int toDepth = fromDepth + 1;
        floorTransition.enterFloor(state, toDepth);
        events.add(new GameEvent.Descended(fromDepth, toDepth));
        return true;
    }

    private void enemyTurns(RunState state, List<GameEvent> events) {
        Hero hero = state.hero();
        List<Enemy> order = state.enemies().stream()
                .filter(Enemy::isAlive)
                .sorted(Comparator.comparingInt(Enemy::id))
                .toList();

        for (Enemy enemy : order) {
            if (state.isFinished()) {
                break;
            }
            takeEnemyTurn(state, enemy, events);
        }
    }

    private void takeEnemyTurn(RunState state, Enemy enemy, List<GameEvent> events) {
        Hero hero = state.hero();
        if (enemy.type() == EnemyType.GOBLIN && isFleeing(enemy)) {
            flee(state, enemy, events);
            return;
        }
        if (enemy.position().manhattan(hero.position()) == 1) {
            attackHero(state, enemy, events);
            return;
        }
        Optional<List<Point>> path =
                Pathfinder.findPath(state.grid(), enemy.position(), hero.position());
        boolean inAggro = path.isPresent()
                && path.get().size() <= enemy.type().aggroRange();
        if (enemy.type() == EnemyType.SKELETON && !inAggro) {
            patrol(state, enemy, events);
        } else if (inAggro) {
            step(state, enemy, path.get().get(0), events);
        }
    }

    private void attackHero(RunState state, Enemy enemy, List<GameEvent> events) {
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

    /** Трус бежит при HP строго ниже 30% максимума (ТЗ, 6.4). */
    private static boolean isFleeing(Enemy enemy) {
        return (long) enemy.hp() * 10 < (long) enemy.maxHp() * 3;
    }

    /** Патруль: случайный свободный соседний шаг, если герой вне радиуса агро. */
    private void patrol(RunState state, Enemy enemy, List<GameEvent> events) {
        List<Point> candidates = freeNeighbours(state, enemy);
        if (!candidates.isEmpty()) {
            step(state, enemy, state.random().pick(candidates), events);
        }
    }

    /** Отступление: свободный сосед с наибольшим расстоянием BFS до героя; при равенстве — первый. */
    private static void flee(RunState state, Enemy enemy, List<GameEvent> events) {
        int[][] distance = GridPaths.bfsDistances(state.grid(), state.hero().position());
        Point best = null;
        int bestDistance = Integer.MIN_VALUE;
        for (Point candidate : enemy.position().neighbors4()) {
            if (!isFreeForEnemy(state, enemy, candidate)) {
                continue;
            }
            int value = distance[candidate.y()][candidate.x()];
            if (best == null || value > bestDistance) {
                best = candidate;
                bestDistance = value;
            }
        }
        if (best != null) {
            step(state, enemy, best, events);
        }
    }

    private static List<Point> freeNeighbours(RunState state, Enemy enemy) {
        List<Point> candidates = new ArrayList<>(4);
        for (Point neighbour : enemy.position().neighbors4()) {
            if (isFreeForEnemy(state, enemy, neighbour)) {
                candidates.add(neighbour);
            }
        }
        return candidates;
    }

    private static void step(RunState state, Enemy enemy, Point target, List<GameEvent> events) {
        if (!isFreeForEnemy(state, enemy, target)) {
            return;
        }
        Point from = enemy.position();
        enemy.moveTo(target);
        events.add(new GameEvent.Moved(enemy.id(), from, target));
    }

    /** Клетка проходима и не занята живым героем или другим живым врагом (FR-AI-05). */
    private static boolean isFreeForEnemy(RunState state, Enemy moving, Point target) {
        if (!state.grid().isWalkable(target)) {
            return false;
        }
        Hero hero = state.hero();
        if (hero.isAlive() && hero.position().equals(target)) {
            return false;
        }
        return state.enemies().stream()
                .filter(other -> other != moving && other.isAlive())
                .noneMatch(other -> other.position().equals(target));
    }
}
