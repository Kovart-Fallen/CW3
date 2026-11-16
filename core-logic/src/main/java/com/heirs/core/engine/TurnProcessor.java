package com.heirs.core.engine;

import com.heirs.core.combat.Combat;
import com.heirs.core.combat.DamageRoll;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.BalanceConfig;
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
 * врага герой получает опыт и может повысить уровень (раздел 6.6). Враги пока только атакуют
 * с соседней клетки, их перемещение и поведение по типам — этап 4.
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
        } else if (command instanceof Command.UseAbility) {
            // Способности реализуются на этапе 5; пока команда допустима синтаксически,
            // но не исполняется и ход не тратит.
            consumed = false;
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

        Optional<GoldPile> gold = state.goldAt(target);
        if (gold.isPresent()) {
            GoldPile pile = gold.get();
            state.removeGoldPile(pile);
            state.addGold(pile.amount());
            events.add(new GameEvent.GoldPicked(pile.position(), pile.amount()));
        }
        return true;
    }

    private void attackEnemy(
            RunState state, Hero hero, Enemy enemy, List<GameEvent> events) {
        DamageRoll roll = Combat.roll(hero.atk(), enemy.def(), state.random(), balance);
        events.add(new GameEvent.Attacked(hero.id(), enemy.id()));
        enemy.damage(roll.damage());
        events.add(new GameEvent.Damaged(enemy.id(), roll.damage(), enemy.hp()));
        if (!enemy.isAlive()) {
            state.removeEnemy(enemy);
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
            if (enemy.position().manhattan(hero.position()) != 1) {
                continue;
            }
            DamageRoll roll = Combat.roll(enemy.atk(), hero.def(), state.random(), balance);
            events.add(new GameEvent.Attacked(enemy.id(), hero.id()));
            hero.damage(roll.damage());
            events.add(new GameEvent.Damaged(hero.id(), roll.damage(), hero.hp()));
            if (!hero.isAlive()) {
                events.add(new GameEvent.Died(hero.id()));
                events.add(new GameEvent.PlayerDied());
                state.markFinished();
                break;
            }
        }
    }
}
