package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class TurnProcessorTest {

    private static RunState combatState(List<Enemy> enemies, List<GoldPile> gold) {
        Point start = new Point(2, 2);
        return TestStates.state(
                TestStates.level(1, start, TestStates.STAIRS),
                TestStates.warrior(start),
                enemies,
                gold);
    }

    @Test
    void moveToFreeCell_movesHeroAndConsumesTurn() {
        RunState state = combatState(List.of(), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.Moved(0, new Point(2, 2), new Point(3, 2)));
        assertThat(state.hero().position()).isEqualTo(new Point(3, 2));
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void moveIntoWall_isRejectedAndConsumesNothing() {
        RunState state = combatState(List.of(), List.of());
        state.grid().set(2, 3, Tile.WALL);

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.SOUTH));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.hero().position()).isEqualTo(new Point(2, 2));
        assertThat(state.turn()).isZero();
    }

    @Test
    void moveOutsideGrid_isRejected() {
        RunState state = TestStates.state(
                TestStates.level(1, new Point(0, 0), TestStates.STAIRS),
                TestStates.warrior(new Point(0, 0)),
                List.of(),
                List.of());

        TurnResult north = TestStates.processor().apply(state, new Command.Move(Direction.NORTH));
        TurnResult west = TestStates.processor().apply(state, new Command.Move(Direction.WEST));

        assertThat(north.turnConsumed()).isFalse();
        assertThat(west.turnConsumed()).isFalse();
        assertThat(state.hero().position()).isEqualTo(new Point(0, 0));
        assertThat(state.turn()).isZero();
    }

    @Test
    void moveIntoEnemy_attacksWithoutMoving_andThenEnemyRetaliates() {
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = combatState(List.of(rat), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(0, 1),
                new GameEvent.Damaged(1, 5, 1),
                new GameEvent.Attacked(1, 0),
                new GameEvent.Damaged(0, 1, 29));
        assertThat(state.hero().position()).isEqualTo(new Point(2, 2));
        assertThat(rat.hp()).isEqualTo(1);
        assertThat(state.hero().hp()).isEqualTo(29);
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void attackThatKillsEnemy_emitsDied_removesEnemy_andSkipsItsTurn() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 10, 2);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(rat), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(0, 1),
                new GameEvent.Damaged(1, 10, 0),
                new GameEvent.Died(1));
        assertThat(state.enemies()).isEmpty();
        assertThat(state.hero().hp()).isEqualTo(30);
    }

    @Test
    void enemyDeath_awardsXp_andEmitsLevelUpAfterDied() {
        Hero hero = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(2, 2),
                30, 30, 10, 2, 1, 9, 0);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(rat), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(0, 1),
                new GameEvent.Damaged(1, 10, 0),
                new GameEvent.Died(1),
                new GameEvent.LevelUp(0, 2));
        assertThat(hero.level()).isEqualTo(2);
        assertThat(hero.xp()).isEqualTo(3);
        assertThat(state.kills()).isEqualTo(1);
        assertThat(hero.maxHp()).isEqualTo(35);
        assertThat(hero.hp()).isEqualTo(35);
        assertThat(hero.atk()).isEqualTo(11);
        assertThat(hero.def()).isEqualTo(3);
    }

    @Test
    void enemyDeath_belowThreshold_awardsXpWithoutLevelUp() {
        Hero hero = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(2, 2),
                30, 30, 10, 2, 1, 5, 0);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(rat), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events()).noneMatch(GameEvent.LevelUp.class::isInstance);
        assertThat(hero.level()).isEqualTo(1);
        assertThat(hero.xp()).isEqualTo(9);
    }

    @Test
    void playerAttack_withGuaranteedCrit_dealsDoubleDamage() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 10, 2);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 3, 0);
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(rat), List.of());
        BalanceConfig alwaysCrit = new BalanceConfig(1.0, 3, 1.0, 2, 0);
        TurnProcessor processor = TestStates.processor(
                (s, depth) -> {
                    throw new AssertionError("unexpected descend");
                },
                alwaysCrit);

        TurnResult result = processor.apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events().get(1)).isEqualTo(new GameEvent.Damaged(1, 20, 80));
        assertThat(result.events().get(3)).isEqualTo(new GameEvent.Damaged(0, 2, 28));
    }

    @Test
    void playerAttack_withVariance_staysWithinPlusMinusOne() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 10, 2);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 3, 0);
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(rat), List.of());
        BalanceConfig noCritWithVariance = new BalanceConfig(1.0, 3, 0.0, 2, 1);

        TurnResult result = TestStates.processor(
                        (s, depth) -> {
                            throw new AssertionError("unexpected descend");
                        },
                        noCritWithVariance)
                .apply(state, new Command.Move(Direction.EAST));

        GameEvent.Damaged enemyDamage = (GameEvent.Damaged) result.events().get(1);
        assertThat(enemyDamage.amount()).isBetween(9, 11);
        assertThat(enemyDamage.remainingHp()).isEqualTo(100 - enemyDamage.amount());
    }

    @Test
    void damage_hasMinimumOne_evenAgainstHighDefence() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 0, 2);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(3, 2), 10, 10, 0, 100);
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS), hero, List.of(enemy), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events().get(1)).isEqualTo(new GameEvent.Damaged(1, 1, 9));
    }

    @Test
    void movingOntoGold_picksItUpAutomatically() {
        GoldPile pile = new GoldPile(new Point(3, 2), 7);
        RunState state = combatState(List.of(), List.of(pile));

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(result.events()).containsExactly(
                new GameEvent.Moved(0, new Point(2, 2), new Point(3, 2)),
                new GameEvent.GoldPicked(new Point(3, 2), 7));
        assertThat(state.gold()).isEqualTo(7);
        assertThat(state.goldPiles()).isEmpty();
    }

    @Test
    void wait_consumesTurn_withoutEvents() {
        RunState state = combatState(List.of(), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).isEmpty();
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void invalidMove_doesNotGiveAdjacentEnemiesATurn() {
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = combatState(List.of(rat), List.of());
        state.grid().set(2, 3, Tile.WALL);

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.SOUTH));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.hero().hp()).isEqualTo(30);
        assertThat(state.turn()).isZero();
    }

    @Test
    void enemyTurns_runInAscendingIdOrder() {
        Enemy high = new Enemy(9, EnemyType.RAT, new Point(2, 1));
        Enemy low = new Enemy(4, EnemyType.RAT, new Point(3, 2));
        RunState state = combatState(List.of(high, low), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(4, 0),
                new GameEvent.Damaged(0, 1, 29),
                new GameEvent.Attacked(9, 0),
                new GameEvent.Damaged(0, 1, 28));
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void enemiesOutsideAggroRange_doNotAct() {
        Enemy far = new Enemy(1, EnemyType.RAT, new Point(8, 6));
        RunState state = combatState(List.of(far), List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(result.events()).isEmpty();
        assertThat(far.position()).isEqualTo(new Point(8, 6));
        assertThat(state.hero().hp()).isEqualTo(30);
    }

    @Test
    void heroDeath_endsRun_andLaterEnemiesDoNotAct() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 1, 5, 2);
        Enemy killer = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 99, 0);
        Enemy later = new Enemy(2, EnemyType.RAT, new Point(2, 1), 6, 6, 99, 0);
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS),
                hero,
                List.of(killer, later),
                List.of());

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(1, 0),
                new GameEvent.Damaged(0, 97, 0),
                new GameEvent.Died(0),
                new GameEvent.PlayerDied());
        assertThat(state.isFinished()).isTrue();
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void heroDies_whenHpReachesExactlyZero_andSurvivesAtOne() {
        Hero atTwo = TestStates.hero(new Point(2, 2), 30, 2, 5, 2);
        Enemy exact = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 4, 0);
        RunState dies = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS),
                atTwo,
                List.of(exact),
                List.of());

        TurnResult deathResult = TestStates.processor().apply(dies, new Command.Wait());

        assertThat(dies.hero().hp()).isZero();
        assertThat(dies.isFinished()).isTrue();
        assertThat(deathResult.events()).containsExactly(
                new GameEvent.Attacked(1, 0),
                new GameEvent.Damaged(0, 2, 0),
                new GameEvent.Died(0),
                new GameEvent.PlayerDied());

        Hero atThree = TestStates.hero(new Point(2, 2), 30, 3, 5, 2);
        Enemy almost = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 4, 0);
        RunState survives = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS),
                atThree,
                List.of(almost),
                List.of());

        TurnResult surviveResult = TestStates.processor().apply(survives, new Command.Wait());

        assertThat(survives.hero().hp()).isEqualTo(1);
        assertThat(survives.isFinished()).isFalse();
        assertThat(surviveResult.events()).noneMatch(GameEvent.PlayerDied.class::isInstance);
    }

    @Test
    void finishedRun_rejectsEveryCommandWithoutChangingState() {
        RunState state = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), List.of(), List.of(),
                5L, 10, true);

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.turn()).isEqualTo(5);
    }

    @Test
    void useAbility_onCooldown_isRejected_withoutConsumingTurn() {
        RunState state = combatState(List.of(), List.of());
        state.hero().startCooldown();

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.turn()).isZero();
        assertThat(state.hero().abilityCooldown()).isEqualTo(state.hero().ability().cooldown());
    }

    @Test
    void cooldown_ticksOnlyOnConsumedTurns() {
        RunState state = combatState(List.of(), List.of());
        state.hero().startCooldown();
        state.grid().set(2, 3, Tile.WALL);

        TestStates.processor().apply(state, new Command.Move(Direction.SOUTH));
        assertThat(state.hero().abilityCooldown()).isEqualTo(5);

        TestStates.processor().apply(state, new Command.Wait());
        assertThat(state.hero().abilityCooldown()).isEqualTo(4);
    }

    @Test
    void descend_offStairs_isRejected_withoutTransition() {
        AtomicInteger enteredDepth = new AtomicInteger();
        RunState state = combatState(List.of(), List.of());
        TurnProcessor processor = TestStates.processor((s, depth) -> enteredDepth.set(depth));

        TurnResult result = processor.apply(state, new Command.Descend());

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(enteredDepth).hasValue(0);
        assertThat(state.turn()).isZero();
    }

    @Test
    void descend_onStairs_callsTransitionAndSkipsEnemyTurns() {
        Point stairs = TestStates.STAIRS;
        Hero hero = TestStates.warrior(stairs);
        Enemy adjacent = new Enemy(1, EnemyType.RAT, new Point(stairs.x() - 1, stairs.y()));
        RunState state = TestStates.state(
                TestStates.level(1, stairs, stairs), hero, List.of(adjacent), List.of());
        AtomicInteger enteredDepth = new AtomicInteger();
        TurnProcessor processor = TestStates.processor((s, depth) -> enteredDepth.set(depth));

        TurnResult result = processor.apply(state, new Command.Descend());

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(new GameEvent.Descended(1, 2));
        assertThat(enteredDepth).hasValue(2);
        assertThat(state.hero().hp()).isEqualTo(30);
        assertThat(state.turn()).isEqualTo(1);
    }
}
