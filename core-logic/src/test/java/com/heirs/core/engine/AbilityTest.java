package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import org.junit.jupiter.api.Test;

class AbilityTest {

    private static Hero hero(
            Ability ability, HeroClass heroClass, Point position, int maxHp, int atk, int def) {
        return new Hero(
                "Тест", heroClass, ability, position, maxHp, maxHp, atk, def, 1, 0, 0);
    }

    private static RunState state(Hero hero, List<Enemy> enemies, List<GoldPile> gold) {
        return TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS), hero, enemies, gold);
    }

    @Test
    void dash_movesUpToThreeCells_andStartsCooldown() {
        Hero hero = hero(Ability.DASH, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        RunState state = state(hero, List.of(), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.AbilityUsed(0, Ability.DASH),
                new GameEvent.Moved(0, new Point(2, 2), new Point(3, 2)),
                new GameEvent.Moved(0, new Point(3, 2), new Point(4, 2)),
                new GameEvent.Moved(0, new Point(4, 2), new Point(5, 2)));
        assertThat(hero.position()).isEqualTo(new Point(5, 2));
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.DASH.cooldown());
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void dash_stopsBeforeEnemy_withoutAttackingIt() {
        Hero hero = hero(Ability.DASH, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(4, 2));
        RunState state = state(hero, List.of(rat), List.of());

        TestStates.processor().apply(state, new Command.UseAbility(Direction.EAST));

        assertThat(hero.position()).isEqualTo(new Point(3, 2));
        assertThat(rat.hp()).isEqualTo(rat.maxHp());
        assertThat(state.enemies()).contains(rat);
    }

    @Test
    void dash_withWallAdjacent_isInvalid_andConsumesNothing() {
        Hero hero = hero(Ability.DASH, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        RunState state = state(hero, List.of(), List.of());
        state.grid().set(3, 2, Tile.WALL);

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(hero.position()).isEqualTo(new Point(2, 2));
        assertThat(hero.abilityCooldown()).isZero();
        assertThat(state.turn()).isZero();
    }

    @Test
    void dash_picksUpGoldOnEveryCrossedCell() {
        Hero hero = hero(Ability.DASH, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        RunState state = state(
                hero,
                List.of(),
                List.of(new GoldPile(new Point(3, 2), 5), new GoldPile(new Point(4, 2), 7)));

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(state.gold()).isEqualTo(12);
        assertThat(state.goldPiles()).isEmpty();
        assertThat(result.events()).contains(
                new GameEvent.GoldPicked(new Point(3, 2), 5),
                new GameEvent.GoldPicked(new Point(4, 2), 7));
    }

    @Test
    void ability_cooldownLastsExactlyNInterveningTurns() {
        Hero hero = hero(Ability.DASH, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        RunState state = state(hero, List.of(), List.of());
        TurnProcessor processor = TestStates.processor();

        assertThat(processor.apply(state, new Command.UseAbility(Direction.EAST)).turnConsumed())
                .isTrue();
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.DASH.cooldown());
        assertThat(processor.apply(state, new Command.UseAbility(Direction.WEST)).turnConsumed())
                .as("способность недоступна на том же ходу")
                .isFalse();
        assertThat(state.turn()).isEqualTo(1);

        for (int i = 0; i < Ability.DASH.cooldown(); i++) {
            assertThat(processor.apply(state, new Command.Wait()).turnConsumed()).isTrue();
            if (i < Ability.DASH.cooldown() - 1) {
                assertThat(hero.abilityCooldown()).isEqualTo(Ability.DASH.cooldown() - i - 1);
            }
        }
        assertThat(hero.abilityCooldown()).isZero();
        assertThat(processor.apply(state, new Command.UseAbility(Direction.WEST)).turnConsumed())
                .as("после ровно N ходов способность снова доступна")
                .isTrue();
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.DASH.cooldown());
    }

    @Test
    void shield_absorbsFirstEnemyHit_andLastsFiveTurnPhases() {
        Hero hero = hero(Ability.SHIELD, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 5, 0);
        RunState state = state(hero, List.of(rat), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.AbilityUsed(0, Ability.SHIELD),
                new GameEvent.ShieldActivated(0, 10, 5),
                new GameEvent.Attacked(1, 0),
                new GameEvent.ShieldAbsorbed(0, 3),
                new GameEvent.Damaged(0, 0, 30));
        assertThat(hero.hp()).isEqualTo(30);
        assertThat(hero.shieldAbsorb()).isEqualTo(7);
        assertThat(hero.shieldTurns()).isEqualTo(4);
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.SHIELD.cooldown());
    }

    @Test
    void shield_expiresAfterFiveTurnPhases() {
        Hero hero = hero(Ability.SHIELD, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        RunState state = state(hero, List.of(), List.of());
        TurnProcessor processor = TestStates.processor();

        processor.apply(state, new Command.UseAbility(Direction.NORTH));
        assertThat(hero.shieldTurns()).isEqualTo(4);

        for (int i = 0; i < 4; i++) {
            processor.apply(state, new Command.Wait());
        }

        assertThat(hero.shieldTurns()).isZero();
        assertThat(hero.shieldAbsorb()).isZero();
    }

    @Test
    void arrowVolley_hitsFirstEnemyOnLine_withOneAndHalfAttack() {
        Hero hero = hero(Ability.ARROW_VOLLEY, HeroClass.ARCHER, new Point(2, 2), 22, 6, 1);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(4, 2));
        Enemy behind = new Enemy(2, EnemyType.RAT, new Point(6, 2));
        RunState state = state(hero, List.of(rat, behind), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events().get(0)).isEqualTo(new GameEvent.AbilityUsed(0, Ability.ARROW_VOLLEY));
        assertThat(result.events()).contains(
                new GameEvent.Attacked(0, 1),
                new GameEvent.Damaged(1, 9, 0),
                new GameEvent.Died(1));
        assertThat(state.enemies()).containsExactly(behind);
        assertThat(behind.hp()).isEqualTo(behind.maxHp());
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.ARROW_VOLLEY.cooldown());
    }

    @Test
    void arrowVolley_reachesTargetAtFiveCells_butNotSix() {
        Hero hero = hero(Ability.ARROW_VOLLEY, HeroClass.ARCHER, new Point(2, 2), 22, 6, 1);
        Enemy atFive = new Enemy(1, EnemyType.RAT, new Point(7, 2));
        RunState hit = state(hero, List.of(atFive), List.of());
        TurnResult hitResult = TestStates.processor().apply(
                hit, new Command.UseAbility(Direction.EAST));

        Hero otherHero = hero(Ability.ARROW_VOLLEY, HeroClass.ARCHER, new Point(2, 2), 22, 6, 1);
        Enemy atSix = new Enemy(1, EnemyType.RAT, new Point(8, 2));
        RunState miss = state(otherHero, List.of(atSix), List.of());
        TurnResult missResult = TestStates.processor().apply(
                miss, new Command.UseAbility(Direction.EAST));

        assertThat(hitResult.turnConsumed()).isTrue();
        assertThat(hit.enemies()).isEmpty();
        assertThat(missResult.turnConsumed()).isFalse();
        assertThat(missResult.events()).isEmpty();
        assertThat(miss.enemies()).containsExactly(atSix);
        assertThat(otherHero.abilityCooldown()).isZero();
    }

    @Test
    void arrowVolley_isBlockedByWall_andNeedsTarget() {
        Hero hero = hero(Ability.ARROW_VOLLEY, HeroClass.ARCHER, new Point(2, 2), 22, 6, 1);
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(4, 2));
        RunState state = state(hero, List.of(rat), List.of());
        state.grid().set(3, 2, Tile.WALL);

        TurnResult blocked = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));
        TurnResult empty = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(blocked.turnConsumed()).isFalse();
        assertThat(empty.turnConsumed()).isFalse();
        assertThat(rat.hp()).isEqualTo(rat.maxHp());
        assertThat(hero.abilityCooldown()).isZero();
        assertThat(state.turn()).isZero();
    }

    @Test
    void fireball_hitsTargetWithDoubleAttack_andAdjacentEnemiesWithNormalAttack() {
        Hero hero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        Enemy above = new Enemy(1, EnemyType.RAT, new Point(5, 1), 100, 100, 3, 0);
        Enemy below = new Enemy(2, EnemyType.RAT, new Point(5, 3), 100, 100, 3, 0);
        Enemy centre = new Enemy(3, EnemyType.RAT, new Point(5, 2), 100, 100, 3, 0);
        Enemy right = new Enemy(4, EnemyType.RAT, new Point(6, 2), 100, 100, 3, 0);
        Enemy outside = new Enemy(5, EnemyType.RAT, new Point(6, 4), 100, 100, 3, 0);
        RunState state = state(hero, List.of(above, below, centre, right, outside), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(above.hp()).isEqualTo(93);
        assertThat(below.hp()).isEqualTo(93);
        assertThat(centre.hp()).isEqualTo(86);
        assertThat(right.hp()).isEqualTo(93);
        assertThat(outside.hp()).isEqualTo(100);
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.FIREBALL.cooldown());
    }

    @Test
    void fireball_explodesAtLastCellBeforeWall_andStillDamagesNeighbours() {
        Hero hero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        Enemy aboveEnd = new Enemy(1, EnemyType.RAT, new Point(5, 1), 100, 100, 3, 0);
        Enemy belowEnd = new Enemy(2, EnemyType.RAT, new Point(5, 3), 100, 100, 3, 0);
        Enemy behindWall = new Enemy(3, EnemyType.RAT, new Point(7, 2), 100, 100, 3, 0);
        RunState state = state(hero, List.of(aboveEnd, belowEnd, behindWall), List.of());
        state.grid().set(6, 2, Tile.WALL);

        TestStates.processor().apply(state, new Command.UseAbility(Direction.EAST));

        assertThat(aboveEnd.hp()).isEqualTo(93);
        assertThat(belowEnd.hp()).isEqualTo(93);
        assertThat(behindWall.hp()).isEqualTo(100);
    }

    @Test
    void fireball_reachesMaxRange_andBeyondOnlyTakesSplash() {
        Hero directHero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        Enemy atFive = new Enemy(1, EnemyType.RAT, new Point(7, 2), 100, 100, 3, 0);
        RunState directState = state(directHero, List.of(atFive), List.of());
        TestStates.processor().apply(
                directState, new Command.UseAbility(Direction.EAST));

        Hero splashHero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        Enemy atSix = new Enemy(1, EnemyType.RAT, new Point(8, 2), 100, 100, 3, 0);
        RunState splashState = state(splashHero, List.of(atSix), List.of());
        TestStates.processor().apply(
                splashState, new Command.UseAbility(Direction.EAST));

        assertThat(atFive.hp()).isEqualTo(86);
        assertThat(atSix.hp()).isEqualTo(93);
    }

    @Test
    void shield_absorbsAtMostTen_andPassesRemainderToHp() {
        Hero hero = hero(Ability.SHIELD, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        Enemy heavy = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 17, 0);
        RunState state = state(hero, List.of(heavy), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(result.events()).containsExactly(
                new GameEvent.AbilityUsed(0, Ability.SHIELD),
                new GameEvent.ShieldActivated(0, 10, 5),
                new GameEvent.Attacked(1, 0),
                new GameEvent.ShieldAbsorbed(0, 10),
                new GameEvent.Damaged(0, 5, 25));
        assertThat(hero.hp()).isEqualTo(25);
        assertThat(hero.shieldAbsorb()).isZero();
        assertThat(hero.shieldTurns()).isZero();
    }

    @Test
    void fireball_withWallAdjacent_isInvalid() {
        Hero hero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        RunState state = state(hero, List.of(), List.of());
        state.grid().set(3, 2, Tile.WALL);

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.turn()).isZero();
        assertThat(hero.abilityCooldown()).isZero();
    }

    @Test
    void fireball_intoEmptyArea_isValid_andConsumesTurn() {
        Hero hero = hero(Ability.FIREBALL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        RunState state = state(hero, List.of(), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.EAST));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.AbilityUsed(0, Ability.FIREBALL));
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.FIREBALL.cooldown());
    }

    @Test
    void heal_restoresCeilThirtyPercent_andStartsCooldown() {
        Hero hero = hero(Ability.HEAL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        hero.damage(8);
        RunState state = state(hero, List.of(), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.AbilityUsed(0, Ability.HEAL),
                new GameEvent.Healed(0, 6, 16));
        assertThat(hero.hp()).isEqualTo(16);
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.HEAL.cooldown());
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void heal_neverExceedsMaxHp() {
        Hero hero = hero(Ability.HEAL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        hero.damage(4);
        RunState state = state(hero, List.of(), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(hero.hp()).isEqualTo(18);
        assertThat(result.events()).contains(new GameEvent.Healed(0, 4, 18));
    }

    @Test
    void heal_roundsUpForNonDivisibleMaxHp() {
        Hero hero = hero(Ability.HEAL, HeroClass.MAGE, new Point(2, 2), 35, 7, 0);
        hero.damage(15);
        RunState state = state(hero, List.of(), List.of());

        TestStates.processor().apply(state, new Command.UseAbility(Direction.NORTH));

        assertThat(hero.hp()).isEqualTo(31);
    }

    @Test
    void heal_atFullHealth_isInvalid_andConsumesNothing() {
        Hero hero = hero(Ability.HEAL, HeroClass.MAGE, new Point(2, 2), 18, 7, 0);
        RunState state = state(hero, List.of(), List.of());

        TurnResult result = TestStates.processor().apply(
                state, new Command.UseAbility(Direction.NORTH));

        assertThat(result.turnConsumed()).isFalse();
        assertThat(result.events()).isEmpty();
        assertThat(state.turn()).isZero();
        assertThat(hero.abilityCooldown()).isZero();
        assertThat(hero.hp()).isEqualTo(18);
    }

    @Test
    void shield_absorbsExactlyTenAcrossSeveralHits() {
        Hero hero = hero(Ability.SHIELD, HeroClass.WARRIOR, new Point(2, 2), 30, 5, 2);
        hero.activateShield();

        assertThat(hero.absorbWithShield(6)).isEqualTo(6);
        assertThat(hero.absorbWithShield(6)).isEqualTo(4);
        assertThat(hero.absorbWithShield(6)).isZero();
        assertThat(hero.shieldAbsorb()).isZero();
        assertThat(hero.shieldTurns()).isZero();
    }
}
