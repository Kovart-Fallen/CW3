package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import org.junit.jupiter.api.Test;

class RealtimeDungeonTest {

    private static final BalanceConfig FIXED = new BalanceConfig(1.0, 3, 0.0, 2, 0);

    private static RunState state(Hero hero, List<Enemy> enemies, List<GoldPile> gold) {
        return TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS), hero, enemies, gold);
    }

    @Test
    void holdsHeldDirection_movesContinuously_andSyncsCell() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of(), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        for (int i = 0; i < 2; i++) {
            dungeon.update(0.1f, 1f, 0f);
        }

        assertThat(dungeon.heroX()).isGreaterThan(2.5f);
        assertThat(hero.position()).isEqualTo(new Point(3, 2));
        assertThat(state.fov().isVisible(hero.position())).isTrue();
    }

    @Test
    void wallBlocksContinuousMovement() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of(), List.of());
        state.grid().set(3, 2, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(1f, 1f, 0f);

        assertThat(dungeon.heroX()).isLessThan(3f);
        assertThat(hero.position()).isEqualTo(new Point(2, 2));
    }

    @Test
    void warriorAttack_killsAdjacentEnemy_onSecondSwing() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        RunState state = state(hero, List.of(rat), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.attack(1f, 0f)).isTrue();
        assertThat(rat.hp()).isEqualTo(1);
        for (int i = 0; i < 6; i++) {
            dungeon.update(0.1f, 0f, 0f);
        }
        assertThat(dungeon.attack(1f, 0f)).isTrue();

        assertThat(state.enemies()).isEmpty();
        assertThat(state.kills()).isEqualTo(1);
        assertThat(dungeon.drainEvents())
                .anyMatch(event -> event instanceof GameEvent.Died died && died.entityId() == 1);
    }

    @Test
    void enemyMovesAndAttacksInRealTime() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 0, 2);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(4, 2), 100, 100, 3, 0);
        RunState state = state(hero, List.of(enemy), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        for (int i = 0; i < 10; i++) {
            dungeon.update(0.1f, 0f, 0f);
        }

        assertThat(dungeon.enemyX(enemy)).isLessThan(4.5f);
        assertThat(hero.hp()).isLessThan(30);
        assertThat(dungeon.drainEvents())
                .anyMatch(event -> event instanceof GameEvent.Damaged damaged
                        && damaged.entityId() == hero.id());
    }

    @Test
    void enemyReachesIntermediateWaypoint_withoutCrashing() {
        Hero hero = TestStates.hero(new Point(2, 2), 100, 100, 0, 0);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(8, 2), 100, 100, 3, 0);
        RunState state = state(hero, List.of(enemy), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        for (int i = 0; i < 40; i++) {
            dungeon.update(0.1f, 0f, 0f);
        }

        assertThat(dungeon.enemyX(enemy)).isLessThan(8.5f);
        assertThat(hero.hp()).isLessThan(100);
    }

    @Test
    void picksUpGoldAndItemsOnCell() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(
                hero,
                List.of(),
                List.of(new GoldPile(new Point(2, 2), 5)));
        state.addFloorItems(List.of(
                new FloorItem(new Point(2, 2), ItemType.HEALING_POTION)));
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(0.02f, 0f, 0f);

        assertThat(state.gold()).isEqualTo(5);
        assertThat(state.inventory().items()).containsExactly(ItemType.HEALING_POTION);
        assertThat(state.goldPiles()).isEmpty();
        assertThat(state.floorItems()).isEmpty();
    }

    @Test
    void gettersExposeContinuousPositionsAndCooldowns() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 30, 5, 0);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 3, 0);
        RunState state = state(hero, List.of(enemy), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.heroX()).isEqualTo(2.5f);
        assertThat(dungeon.heroY()).isEqualTo(2.5f);
        assertThat(dungeon.enemyX(enemy)).isEqualTo(3.5f);
        assertThat(dungeon.enemyY(enemy)).isEqualTo(2.5f);
        assertThat(dungeon.attackCooldown()).isZero();
        assertThat(dungeon.abilityCooldown()).isZero();
        assertThat(dungeon.isFinished()).isFalse();

        assertThat(dungeon.attack(1f, 0f)).isTrue();
        assertThat(dungeon.attackCooldown()).isGreaterThan(0f);
        assertThat(dungeon.heroAttackTimer()).isGreaterThan(0f);
        assertThat(dungeon.drainEvents()).isNotEmpty();
        assertThat(dungeon.drainEvents()).as("повторный drain событий пуст").isEmpty();
    }

    @Test
    void shieldAbsorbsEnemyAttack_withoutAddingDamage() {
        Hero hero = new Hero(
                "Воин", HeroClass.WARRIOR, Ability.SHIELD, new Point(2, 2),
                30, 30, 1, 0, 1, 0, 0, HeirTrait.NONE);
        hero.activateShield();
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 5, 0);
        RunState state = state(hero, List.of(enemy), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(0.02f, 0f, 0f);

        assertThat(hero.hp()).isEqualTo(30);
        assertThat(dungeon.drainEvents()).anyMatch(event ->
                event instanceof GameEvent.ShieldAbsorbed absorbed && absorbed.amount() == 5);
    }

    @Test
    void dashIntoWall_stopsBeforeWall() {
        Hero hero = new Hero(
                "Воин", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                30, 30, 5, 0, 1, 0, 0, HeirTrait.NONE);
        RunState state = state(hero, List.of(), List.of());
        state.grid().set(2, 1, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.useAbility()).isTrue();
        assertThat(dungeon.heroX()).isLessThan(2f);
        assertThat(dungeon.heroY()).isEqualTo(1.5f);
        assertThat(hero.position()).isEqualTo(new Point(1, 1));
        assertThat(dungeon.abilityCooldown()).isGreaterThan(0f);
    }

    @Test
    void wallOnEast_slidesNorthAlongWall() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of(), List.of());
        state.grid().set(3, 2, com.heirs.core.dungeon.Tile.WALL);
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        dungeon.update(0.1f, 1f, -1f);

        assertThat(dungeon.heroX()).isLessThan(3f).isGreaterThan(2.5f);
        assertThat(dungeon.heroY()).isLessThan(2.5f);
    }

    @Test
    void descendOffStairs_isRejected() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of(), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.onStairs()).isFalse();
        assertThat(dungeon.descend()).isFalse();
        assertThat(state.depth()).isEqualTo(1);
    }

    @Test
    void movingIntoOuterCorner_stopsAtWall() {
        Hero hero = TestStates.warrior(new Point(1, 1));
        RunState state = state(hero, List.of(), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        for (int i = 0; i < 10; i++) {
            dungeon.update(0.1f, -1f, -1f);
        }

        assertThat(dungeon.heroX()).isGreaterThanOrEqualTo(1.28f);
        assertThat(dungeon.heroY()).isGreaterThanOrEqualTo(1.28f);
        assertThat(hero.position()).isEqualTo(new Point(1, 1));
    }

    @Test
    void descentResetsActorsAndDepth() {
        Hero hero = TestStates.warrior(new Point(8, 6));
        RunState state = TestStates.state(
                TestStates.level(1, TestStates.START, TestStates.STAIRS),
                hero,
                List.of(),
                List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.onStairs()).isTrue();
        assertThat(dungeon.descend()).isTrue();

        assertThat(state.depth()).isEqualTo(2);
        assertThat(hero.position()).isEqualTo(state.level().start());
        assertThat(dungeon.heroX()).isEqualTo(state.level().start().x() + 0.5f);
        assertThat(dungeon.heroY()).isEqualTo(state.level().start().y() + 0.5f);
        assertThat(dungeon.drainEvents())
                .containsExactly(new GameEvent.Descended(1, 2));
    }

    @Test
    void healAbility_isUsedOnceThenOnCooldown() {
        Hero hero = new Hero(
                "Маг", HeroClass.MAGE, Ability.HEAL, new Point(2, 2),
                18, 10, 7, 0, 1, 0, 0, HeirTrait.NONE);
        RunState state = state(hero, List.of(), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        assertThat(dungeon.useAbility()).isTrue();
        assertThat(hero.hp()).isEqualTo(16);
        assertThat(dungeon.drainEvents()).anyMatch(event ->
                event instanceof GameEvent.Healed healed && healed.amount() == 6);
        assertThat(dungeon.useAbility()).isFalse();
    }

    @Test
    void shieldAndDashAbilities_updateState() {
        Hero warrior = new Hero(
                "Воин", HeroClass.WARRIOR, Ability.SHIELD, new Point(2, 2),
                30, 30, 5, 2, 1, 0, 0, HeirTrait.NONE);
        RunState shieldState = state(warrior, List.of(), List.of());
        RealtimeDungeon shieldDungeon = new RealtimeDungeon(shieldState, FIXED);
        assertThat(shieldDungeon.useAbility()).isTrue();
        assertThat(warrior.shieldAbsorb()).isEqualTo(Hero.SHIELD_ABSORPTION);

        Hero dasher = new Hero(
                "Воин", HeroClass.WARRIOR, Ability.DASH, new Point(2, 2),
                30, 30, 5, 2, 1, 0, 0, HeirTrait.NONE);
        RunState dashState = state(dasher, List.of(), List.of());
        RealtimeDungeon dashDungeon = new RealtimeDungeon(dashState, FIXED);
        assertThat(dashDungeon.useAbility()).isTrue();
        assertThat(dashDungeon.heroX()).isGreaterThan(2.5f);
        assertThat(dasher.position()).isEqualTo(new Point(5, 2));
        assertThat(dashDungeon.abilityCooldown()).isGreaterThan(0f);
    }

    @Test
    void descend_usesInjectedFloorTransition() {
        Hero hero = TestStates.warrior(new Point(8, 6));
        RunState state = TestStates.state(
                TestStates.level(1, TestStates.START, TestStates.STAIRS),
                hero,
                List.of(),
                List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(
                state, FIXED, RunFactory.withRoomTemplates(1.0));

        assertThat(dungeon.descend()).isTrue();

        assertThat(state.depth()).isEqualTo(2);
        assertThat(state.level().templateRooms()).isNotEmpty();
    }

    @Test
    void heroDeath_finishesRunAndEmitsPlayerDied() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 1, 0, 0);
        Enemy enemy = new Enemy(1, EnemyType.RAT, new Point(3, 2), 100, 100, 99, 0);
        RunState state = state(hero, List.of(enemy), List.of());
        RealtimeDungeon dungeon = new RealtimeDungeon(state, FIXED);

        for (int i = 0; i < 10; i++) {
            dungeon.update(0.1f, 0f, 0f);
        }

        assertThat(dungeon.isFinished()).isTrue();
        assertThat(dungeon.drainEvents()).anyMatch(GameEvent.PlayerDied.class::isInstance);
    }
}
