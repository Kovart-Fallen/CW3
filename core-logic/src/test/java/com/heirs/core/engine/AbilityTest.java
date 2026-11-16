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
