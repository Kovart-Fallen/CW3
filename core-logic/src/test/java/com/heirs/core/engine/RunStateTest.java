package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunStateTest {

    @Test
    void exposesLevelHeroSeedAndCounters() {
        DungeonLevel level = TestStates.level(123);
        Hero hero = TestStates.warrior(TestStates.START);
        Enemy enemy = new Enemy(3, EnemyType.RAT, new Point(4, 4));
        GoldPile gold = new GoldPile(new Point(5, 5), 5);

        RunState state = new RunState(
                level, hero, List.of(enemy), List.of(gold), 99L, 4, new GameRandom(7), 12L, 25, 3, false);

        assertThat(state.runSeed()).isEqualTo(99L);
        assertThat(state.level()).isSameAs(level);
        assertThat(state.grid()).isSameAs(level.grid());
        assertThat(state.floorSeed()).isEqualTo(123L);
        assertThat(state.depth()).isEqualTo(4);
        assertThat(state.hero()).isSameAs(hero);
        assertThat(state.turn()).isEqualTo(12L);
        assertThat(state.gold()).isEqualTo(25);
        assertThat(state.kills()).isEqualTo(3);
        assertThat(state.isFinished()).isFalse();
        assertThat(state.enemies()).containsExactly(enemy);
        assertThat(state.goldPiles()).containsExactly(gold);
    }

    @Test
    void fovStartsAtHero_andIsClearedOnNewFloor() {
        RunState state = TestStates.state();
        assertThat(state.fov().isVisible(state.hero().position())).isTrue();
        assertThat(state.fov().isExplored(new Point(2, 1))).isTrue();
        Point old = state.hero().position();

        DungeonLevel next = TestStates.level(2, new Point(8, 6), new Point(7, 5));
        state.replaceFloor(next, 2, new com.heirs.core.rng.GameRandom(8), List.of(), List.of());

        assertThat(state.fov().isExplored(old)).isFalse();
        assertThat(state.fov().isVisible(new Point(8, 6))).isTrue();
    }

    @Test
    void startsWithEmptyInventoryAndFloorItems_andExposesThem() {
        RunState state = TestStates.state();
        FloorItem item = new FloorItem(new Point(4, 4), ItemType.HEALING_POTION);

        state.addFloorItems(List.of(item));
        state.inventory().add(ItemType.HEALING_POTION);

        assertThat(state.floorItems()).containsExactly(item);
        assertThat(state.itemAt(new Point(4, 4))).contains(item);
        assertThat(state.itemAt(new Point(1, 4))).isEmpty();
        assertThat(state.inventory().items()).containsExactly(ItemType.HEALING_POTION);
        assertThatThrownBy(() -> state.floorItems().clear())
                .isInstanceOf(UnsupportedOperationException.class);

        state.removeFloorItem(item);
        assertThat(state.floorItems()).isEmpty();
    }

    @Test
    void replaceFloorClearsFloorItems_butKeepsInventory() {
        RunState state = TestStates.state();
        state.addFloorItems(List.of(new FloorItem(new Point(3, 3), ItemType.HEALING_POTION)));
        state.inventory().add(ItemType.HEALING_POTION);
        DungeonLevel next = TestStates.level(2, new Point(2, 2), new Point(7, 5));

        state.replaceFloor(next, 2, new com.heirs.core.rng.GameRandom(8), List.of(), List.of());

        assertThat(state.floorItems()).isEmpty();
        assertThat(state.inventory().items()).containsExactly(ItemType.HEALING_POTION);
    }

    @Test
    void constructorCopiesInputLists() {
        List<Enemy> enemies = new ArrayList<>();
        enemies.add(new Enemy(1, EnemyType.RAT, new Point(4, 4)));
        List<GoldPile> gold = new ArrayList<>();
        gold.add(new GoldPile(new Point(5, 5), 5));

        RunState state = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), enemies, gold);
        enemies.clear();
        gold.clear();

        assertThat(state.enemies()).hasSize(1);
        assertThat(state.goldPiles()).hasSize(1);
    }

    @Test
    void entityLists_areUnmodifiableViews() {
        RunState state = TestStates.state();

        assertThatThrownBy(() -> state.enemies().clear())
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> state.goldPiles().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void enemyAt_returnsOnlyLivingEnemyOnThatCell() {
        Enemy alive = new Enemy(1, EnemyType.RAT, new Point(3, 3));
        Enemy dead = new Enemy(2, EnemyType.RAT, new Point(4, 4), 6, 0, 3, 0);
        RunState state = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), List.of(alive, dead), List.of());

        assertThat(state.enemyAt(new Point(3, 3))).contains(alive);
        assertThat(state.enemyAt(new Point(4, 4))).isEmpty();
        assertThat(state.enemyAt(new Point(1, 1))).isEmpty();
    }

    @Test
    void goldAt_findsPileByPosition() {
        GoldPile pile = new GoldPile(new Point(6, 2), 10);
        RunState state = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), List.of(), List.of(pile));

        assertThat(state.goldAt(new Point(6, 2))).contains(pile);
        assertThat(state.goldAt(new Point(5, 2))).isEmpty();
    }

    @Test
    void isFinished_isTrueWhenHeroHasNoHp_evenWithoutFlag() {
        Hero hero = TestStates.warrior(TestStates.START);
        RunState state = TestStates.state(
                TestStates.level(1), hero, List.of(), List.of());
        hero.damage(hero.maxHp());

        assertThat(hero.isAlive()).isFalse();
        assertThat(state.isFinished()).isTrue();
    }

    @Test
    void isFinished_isTrueWhenFlagIsSet() {
        RunState state = TestStates.state(
                TestStates.level(1), TestStates.warrior(TestStates.START), List.of(), List.of(),
                0L, 0, true);

        assertThat(state.isFinished()).isTrue();
    }

    @Test
    void replaceFloor_movesHeroClearsEntitiesAndKeepsRunCounters() {
        RunState state = TestStates.state(
                TestStates.level(1),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                17L,
                40,
                false);
        DungeonLevel next = TestStates.level(2, new Point(2, 2), new Point(7, 5));
        Enemy nextEnemy = new Enemy(2, EnemyType.SKELETON, new Point(6, 4));
        GoldPile nextGold = new GoldPile(new Point(3, 3), 10);

        state.replaceFloor(next, 2, new GameRandom(8), List.of(nextEnemy), List.of(nextGold));

        assertThat(state.level()).isSameAs(next);
        assertThat(state.depth()).isEqualTo(2);
        assertThat(state.floorSeed()).isEqualTo(2L);
        assertThat(state.hero().position()).isEqualTo(new Point(2, 2));
        assertThat(state.enemies()).containsExactly(nextEnemy);
        assertThat(state.goldPiles()).containsExactly(nextGold);
        assertThat(state.turn()).isEqualTo(17L);
        assertThat(state.gold()).isEqualTo(40);
        assertThat(state.random().state()).isEqualTo(new GameRandom(8).state());
    }
}
