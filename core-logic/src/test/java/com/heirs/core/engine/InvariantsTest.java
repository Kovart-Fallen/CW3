package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import org.junit.jupiter.api.Test;

class InvariantsTest {

    @Test
    void validState_hasNoViolations_andCheckDoesNotThrow() {
        RunState state = TestStates.state();

        assertThat(Invariants.violations(state)).isEmpty();
        assertThatCode(() -> Invariants.check(state)).doesNotThrowAnyException();
    }

    @Test
    void i1_acceptsHpAtBothBounds_forHeroAndEnemy() {
        Hero deadHero = TestStates.hero(TestStates.START, 30, 0, 5, 2);
        Enemy deadEnemy = new Enemy(1, EnemyType.RAT, new Point(3, 3), 6, 0, 3, 0);
        Enemy fullEnemy = new Enemy(2, EnemyType.RAT, new Point(4, 3), 6, 6, 3, 0);

        RunState state = TestStates.state(
                TestStates.level(1), deadHero, List.of(deadEnemy, fullEnemy), List.of());

        assertThat(Invariants.violations(state)).noneMatch(v -> v.startsWith("I1:"));
    }

    @Test
    void i2_reportsEntityOnWall() {
        Hero hero = TestStates.hero(new Point(0, 0), 30, 30, 5, 2);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(0, 2));
        GoldPile gold = new GoldPile(new Point(0, 3), 5);
        RunState state = TestStates.state(
                TestStates.level(1), hero, List.of(enemy), List.of(gold));

        List<String> violations = Invariants.violations(state);

        assertThat(violations).anyMatch(v -> v.startsWith("I2: hero"));
        assertThat(violations).anyMatch(v -> v.startsWith("I2: enemy#1"));
        assertThat(violations).anyMatch(v -> v.startsWith("I2: gold pile"));
        assertThat(violations).anyMatch(v -> v.startsWith("I8:"));
    }

    @Test
    void i3_reportsTwoLivingEntitiesOnOneCell() {
        Point cell = new Point(2, 2);
        Hero hero = TestStates.hero(cell, 30, 30, 5, 2);
        Enemy enemy = new Enemy(1, EnemyType.RAT, cell);
        RunState state = TestStates.state(
                TestStates.level(1, cell, TestStates.STAIRS), hero, List.of(enemy), List.of());

        assertThat(Invariants.violations(state)).anyMatch(v -> v.startsWith("I3:"));
    }

    @Test
    void i3_ignoresDeadEntities() {
        Point cell = new Point(2, 2);
        Hero deadHero = TestStates.hero(cell, 30, 0, 5, 2);
        Enemy deadEnemy = new Enemy(1, EnemyType.RAT, cell, 6, 0, 3, 0);
        RunState state = TestStates.state(
                TestStates.level(1, cell, TestStates.STAIRS),
                deadHero,
                List.of(deadEnemy),
                List.of());

        assertThat(Invariants.violations(state)).noneMatch(v -> v.startsWith("I3:"));
    }

    @Test
    void i4_reportsEnemyGoldAndHeroOutsideGrid() {
        Enemy outside = new Enemy(1, EnemyType.RAT, new Point(-1, 0));
        GoldPile outsideGold = new GoldPile(new Point(100, 100), 5);
        RunState enemyState = TestStates.state(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(outside),
                List.of(outsideGold));

        List<String> violations = Invariants.violations(enemyState);

        assertThat(violations).anyMatch(v -> v.startsWith("I4: enemy#1"));
        assertThat(violations).anyMatch(v -> v.startsWith("I4: gold pile"));
        assertThat(violations).noneMatch(v -> v.startsWith("I2: enemy#1"));

        Hero outsideHero = TestStates.hero(new Point(-1, 0), 30, 30, 5, 2);
        RunState heroState = TestStates.state(
                TestStates.level(1), outsideHero, List.of(), List.of());
        assertThat(Invariants.violations(heroState)).anyMatch(v -> v.startsWith("I4: hero"));
    }

    @Test
    void i5_reportsInvalidDepthGoldAndAcceptsCooldownBounds() {
        RunState depthZero = new RunState(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(),
                List.of(),
                1L,
                0,
                new GameRandom(1),
                0L,
                0,
                0,
                false);
        RunState negativeGold = new RunState(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(),
                List.of(),
                1L,
                1,
                new GameRandom(1),
                0L,
                -1,
                0,
                false);
        Hero cooling = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, TestStates.START,
                30, 30, 5, 2, 1, 0, Ability.DASH.cooldown());
        RunState maxCooldown = TestStates.state(
                TestStates.level(1), cooling, List.of(), List.of());

        assertThat(Invariants.violations(depthZero)).anyMatch(v -> v.startsWith("I5: depth"));
        assertThat(Invariants.violations(negativeGold)).anyMatch(v -> v.startsWith("I5: run gold"));
        assertThat(Invariants.violations(maxCooldown)).noneMatch(v -> v.startsWith("I5:"));

        Hero shielded = TestStates.warrior(TestStates.START);
        shielded.activateShield();
        RunState shieldState = TestStates.state(
                TestStates.level(1), shielded, List.of(), List.of());
        assertThat(Invariants.violations(shieldState)).noneMatch(v -> v.startsWith("I5:"));
    }

    @Test
    void i6_acceptsExactBudget_andReportsExcess() {
        Enemy a = new Enemy(1, EnemyType.GOBLIN, new Point(2, 2));
        Enemy b = new Enemy(2, EnemyType.GOBLIN, new Point(3, 2));
        Enemy c = new Enemy(3, EnemyType.GOBLIN, new Point(4, 2));
        RunState exact = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), List.of(a, b), List.of());
        RunState excess = TestStates.state(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(a, b, c),
                List.of());

        assertThat(EnemyType.threatBudget(1)).isEqualTo(6);
        assertThat(Invariants.violations(exact)).noneMatch(v -> v.startsWith("I6:"));
        assertThat(Invariants.violations(excess)).anyMatch(v -> v.startsWith("I6:"));
    }

    @Test
    void i7_acceptsXpBelowThreshold_andReportsThresholdOrAbove() {
        Hero atThreshold = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, TestStates.START,
                30, 30, 5, 2, 1, 10, 0);
        Hero belowThreshold = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, TestStates.START,
                30, 30, 5, 2, 1, 9, 0);
        Hero levelTwoAtThreshold = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, TestStates.START,
                35, 35, 6, 2, 2, 20, 0);
        Hero levelTwoBelow = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, TestStates.START,
                35, 35, 6, 2, 2, 19, 0);

        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), atThreshold, List.of(), List.of())))
                .anyMatch(v -> v.startsWith("I7:"));
        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), belowThreshold, List.of(), List.of())))
                .noneMatch(v -> v.startsWith("I7:"));
        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), levelTwoAtThreshold, List.of(), List.of())))
                .anyMatch(v -> v.startsWith("I7:"));
        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), levelTwoBelow, List.of(), List.of())))
                .noneMatch(v -> v.startsWith("I7:"));
    }

    @Test
    void i8_reportsLivingHeroOnWall_butNotDeadHero() {
        Hero living = TestStates.hero(new Point(0, 0), 30, 30, 5, 2);
        Hero dead = TestStates.hero(new Point(0, 0), 30, 0, 5, 2);

        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), living, List.of(), List.of())))
                .anyMatch(v -> v.startsWith("I8:"));
        assertThat(Invariants.violations(TestStates.state(
                        TestStates.level(1), dead, List.of(), List.of())))
                .noneMatch(v -> v.startsWith("I8:"));
    }

    @Test
    void check_throwsWithAllViolations() {
        RunState state = new RunState(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(),
                List.of(),
                1L,
                0,
                new GameRandom(1),
                0L,
                -1,
                0,
                false);

        assertThatThrownBy(() -> Invariants.check(state))
                .isInstanceOf(InvariantViolationException.class)
                .hasMessageContaining("I5:")
                .satisfies(error -> assertThat(((InvariantViolationException) error).violations())
                        .hasSizeGreaterThanOrEqualTo(2));
    }
}
