package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.rng.GameRandom;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunStateHashTest {

    private static RunState state(
            DungeonLevel level,
            Hero hero,
            List<Enemy> enemies,
            List<GoldPile> gold,
            long runSeed,
            int depth,
            long randomSeed,
            long turn,
            int goldAmount,
            boolean finished) {
        return new RunState(
                level,
                hero,
                enemies,
                gold,
                runSeed,
                depth,
                new GameRandom(randomSeed),
                turn,
                goldAmount,
                0,
                finished);
    }

    private static RunState baseState() {
        return state(
                TestStates.level(100),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                42L,
                1,
                42L,
                3L,
                15,
                false);
    }

    @Test
    void identicalStates_haveSameCanonicalFormAndHash() {
        RunState a = baseState();
        RunState b = baseState();

        assertThat(a.canonicalForm()).isEqualTo(b.canonicalForm());
        assertThat(a.stateHash()).isEqualTo(b.stateHash());
    }

    @Test
    void stateHash_isFnv1a64OfCanonicalUtf8() {
        RunState state = baseState();
        long expected = 0xcbf29ce484222325L;
        for (byte b : state.canonicalForm().getBytes(StandardCharsets.UTF_8)) {
            expected ^= b & 0xFFL;
            expected *= 0x100000001b3L;
        }

        assertThat(state.stateHash()).isEqualTo(expected);
    }

    @Test
    void stateHashHex_isSixteenLowercaseDigits_andMatchesHash() {
        RunState state = baseState();

        assertThat(state.stateHashHex()).matches("[0-9a-f]{16}");
        assertThat(Long.parseUnsignedLong(state.stateHashHex(), 16)).isEqualTo(state.stateHash());
    }

    @Test
    void changingInventoryOrFloorItems_changesHash() {
        RunState base = baseState();
        RunState withInventory = baseState();
        withInventory.inventory().add(ItemType.HEALING_POTION);
        RunState withFloorItem = baseState();
        withFloorItem.addFloorItems(List.of(
                new FloorItem(new Point(6, 6), ItemType.HEALING_POTION)));

        assertThat(withInventory.stateHash()).isNotEqualTo(base.stateHash());
        assertThat(withFloorItem.stateHash()).isNotEqualTo(base.stateHash());
    }

    @Test
    void changingKillCount_changesHash() {
        RunState withKills = new RunState(
                TestStates.level(100),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                42L,
                1,
                new GameRandom(42L),
                3L,
                15,
                1,
                false);

        assertThat(withKills.stateHash()).isNotEqualTo(baseState().stateHash());
    }

    @Test
    void changingRunSeed_changesHash() {
        RunState variant = state(
                TestStates.level(100),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                43L,
                1,
                42L,
                3L,
                15,
                false);

        assertThat(variant.stateHash()).isNotEqualTo(baseState().stateHash());
    }

    @Test
    void changingDepthOrFloorSeed_changesHash() {
        RunState deeper = state(
                TestStates.level(100),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                42L,
                2,
                42L,
                3L,
                15,
                false);
        RunState otherFloor = state(
                TestStates.level(101),
                TestStates.warrior(TestStates.START),
                List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                List.of(new GoldPile(new Point(5, 5), 5)),
                42L,
                1,
                42L,
                3L,
                15,
                false);

        assertThat(deeper.stateHash()).isNotEqualTo(baseState().stateHash());
        assertThat(otherFloor.stateHash()).isNotEqualTo(baseState().stateHash());
    }

    @Test
    void changingCountersRandomOrFinishedFlag_changesHash() {
        long base = baseState().stateHash();

        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 4L, 15, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 3L, 16, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 3L, 15, true).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 43L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
    }

    @Test
    void changingHeroStatsPositionOrCooldown_changesHash() {
        long base = baseState().stateHash();

        Hero moved = TestStates.warrior(new Point(1, 2));
        Hero wounded = TestStates.hero(new Point(1, 1), 30, 29, 5, 2);
        Hero stronger = TestStates.hero(new Point(1, 1), 30, 30, 6, 2);
        Hero armored = TestStates.hero(new Point(1, 1), 30, 30, 5, 3);
        Hero levelled = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                30, 30, 5, 2, 2, 0, 0);
        Hero experienced = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                30, 30, 5, 2, 1, 5, 0);
        Hero cooling = new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                30, 30, 5, 2, 1, 0, 3);
        Hero shielded = TestStates.warrior(new Point(1, 1));
        shielded.activateShield();
        Hero renamed = new Hero(
                "Другой", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                30, 30, 5, 2, 1, 0, 0);

        for (Hero hero : List.of(
                moved, wounded, stronger, armored, levelled, experienced, cooling, shielded, renamed)) {
            RunState variant = state(
                    TestStates.level(100),
                    hero,
                    List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                    List.of(new GoldPile(new Point(5, 5), 5)),
                    42L, 1, 42L, 3L, 15, false);
            assertThat(variant.stateHash()).isNotEqualTo(base);
        }
    }

    @Test
    void changingEnemyOrGold_changesHash() {
        long base = baseState().stateHash();

        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(), List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.SKELETON, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4), 6, 5, 3, 0)),
                        List.of(new GoldPile(new Point(5, 5), 5)),
                        42L, 1, 42L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 5), 6)),
                        42L, 1, 42L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
        assertThat(state(
                        TestStates.level(100), TestStates.warrior(TestStates.START),
                        List.of(new Enemy(1, EnemyType.RAT, new Point(4, 4))),
                        List.of(new GoldPile(new Point(5, 4), 5)),
                        42L, 1, 42L, 3L, 15, false).stateHash())
                .isNotEqualTo(base);
    }

    @Test
    void changingGridTile_changesHash() {
        DungeonLevel level = TestStates.level(100);
        RunState state = state(
                level,
                TestStates.warrior(TestStates.START),
                List.of(),
                List.of(),
                42L, 1, 42L, 0L, 0, false);
        long before = state.stateHash();
        level.grid().set(5, 5, com.heirs.core.dungeon.Tile.WALL);

        assertThat(state.stateHash()).isNotEqualTo(before);
    }

    @Test
    void listOrder_doesNotAffectHash() {
        Enemy first = new Enemy(1, EnemyType.RAT, new Point(4, 4));
        Enemy second = new Enemy(2, EnemyType.SKELETON, new Point(6, 4));
        GoldPile left = new GoldPile(new Point(5, 5), 5);
        GoldPile right = new GoldPile(new Point(3, 5), 10);

        RunState a = state(
                TestStates.level(100), TestStates.warrior(TestStates.START),
                List.of(first, second), List.of(left, right),
                42L, 1, 42L, 3L, 15, false);
        RunState b = state(
                TestStates.level(100), TestStates.warrior(TestStates.START),
                List.of(second, first), List.of(right, left),
                42L, 1, 42L, 3L, 15, false);

        assertThat(a.stateHash()).isEqualTo(b.stateHash());
    }

    @Test
    void commandThatChangesState_changesHash() {
        RunState state = TestStates.state();
        long before = state.stateHash();

        TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(state.stateHash()).isNotEqualTo(before);
    }
}
