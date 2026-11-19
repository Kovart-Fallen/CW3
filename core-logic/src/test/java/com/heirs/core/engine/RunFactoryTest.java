package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.RoomShape;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunFactoryTest {

    private final RunFactory factory = new RunFactory();
    private final Heir heir = new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH);

    @Test
    void floorSeed_isDerivedFromRunSeedAndDepth() {
        long runSeed = 12345L;

        assertThat(RunFactory.floorSeed(runSeed, 1))
                .isEqualTo(GameRandom.derive(runSeed, "floor", 1).state());
        assertThat(RunFactory.floorSeed(runSeed, 2))
                .isEqualTo(GameRandom.derive(runSeed, "floor", 2).state());
        assertThat(RunFactory.floorSeed(runSeed, 1)).isEqualTo(RunFactory.floorSeed(runSeed, 1));
        assertThat(RunFactory.floorSeed(runSeed, 1)).isNotEqualTo(RunFactory.floorSeed(runSeed, 2));
        assertThat(RunFactory.floorSeed(runSeed, 1)).isNotEqualTo(RunFactory.floorSeed(12346L, 1));
        assertThatThrownBy(() -> RunFactory.floorSeed(runSeed, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void startRun_createsValidFirstFloor_withHeroAtStart() {
        RunState state = factory.startRun(77L, heir);

        assertThat(state.runSeed()).isEqualTo(77L);
        assertThat(state.depth()).isEqualTo(1);
        assertThat(state.floorSeed()).isEqualTo(RunFactory.floorSeed(77L, 1));
        assertThat(state.level().seed()).isEqualTo(state.floorSeed());
        assertThat(state.hero().position()).isEqualTo(state.level().start());
        assertThat(state.grid().isWalkable(state.hero().position())).isTrue();
        assertThat(state.enemies()).isNotEmpty();
        assertThat(state.enemies().stream().mapToInt(enemy -> enemy.type().threatCost()).sum())
                .isLessThanOrEqualTo(EnemyType.threatBudget(1));
        assertThat(state.goldPiles()).hasSizeBetween(2, 4);
        assertThat(state.goldPiles()).allMatch(pile -> pile.amount() == 5);
        assertThat(state.floorItems()).hasSizeBetween(0, 2);
        assertThat(state.floorItems()).allMatch(item ->
                item.item() == com.heirs.core.item.ItemType.HEALING_POTION);
        assertThat(state.inventory().isEmpty()).isTrue();
        assertThat(state.gold()).isZero();
        assertThat(state.turn()).isZero();
        assertThat(state.isFinished()).isFalse();
        assertThat(state.hero().hp()).isEqualTo(HeroClass.WARRIOR.baseHp());
        assertThat(state.hero().level()).isEqualTo(1);
        assertThat(state.random().state())
                .isEqualTo(GameRandom.derive(77L, "turn", 1).state());
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void sameSeedAndHeir_produceIdenticalRunAndHash() {
        RunState first = factory.startRun(99L, heir);
        RunState second = factory.startRun(99L, heir);

        assertThat(first.level().grid()).isEqualTo(second.level().grid());
        assertThat(first.level().start()).isEqualTo(second.level().start());
        assertThat(first.level().stairs()).isEqualTo(second.level().stairs());
        assertThat(first.stateHash()).isEqualTo(second.stateHash());
    }

    @Test
    void differentSeeds_produceDifferentFloors() {
        RunState first = factory.startRun(1L, heir);
        RunState second = factory.startRun(2L, heir);

        assertThat(first.level().grid()).isNotEqualTo(second.level().grid());
        assertThat(first.stateHash()).isNotEqualTo(second.stateHash());
    }

    @Test
    void enterFloor_incrementsDepth_usesNextSeed_andMovesHeroToNewStart() {
        RunState state = factory.startRun(123L, heir);
        long previousSeed = state.floorSeed();
        DungeonLevel previousLevel = state.level();

        factory.enterFloor(state, 2);

        assertThat(state.depth()).isEqualTo(2);
        assertThat(state.floorSeed()).isEqualTo(RunFactory.floorSeed(123L, 2));
        assertThat(state.floorSeed()).isNotEqualTo(previousSeed);
        assertThat(state.level()).isNotSameAs(previousLevel);
        assertThat(state.hero().position()).isEqualTo(state.level().start());
        assertThat(state.grid().get(state.level().stairs())).isEqualTo(Tile.STAIRS_DOWN);
        assertThat(state.random().state())
                .isEqualTo(GameRandom.derive(123L, "turn", 2).state());
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void enterFloor_replacesEntities_butKeepsRunGoldAndTurnCounter() {
        RunState started = factory.startRun(5L, heir);
        RunState state = new RunState(
                started.level(),
                started.hero(),
                List.of(new Enemy(1, EnemyType.RAT, new com.heirs.core.dungeon.Point(2, 2))),
                List.of(new GoldPile(new com.heirs.core.dungeon.Point(3, 3), 10)),
                5L,
                1,
                started.random(),
                17L,
                40,
                2,
                false);

        factory.enterFloor(state, 2);

        assertThat(state.enemies()).isNotEmpty();
        assertThat(state.enemies().stream().mapToInt(enemy -> enemy.type().threatCost()).sum())
                .isLessThanOrEqualTo(EnemyType.threatBudget(2));
        assertThat(state.goldPiles()).hasSizeBetween(2, 4);
        assertThat(state.goldPiles()).allMatch(pile -> pile.amount() == 10);
        assertThat(state.floorItems()).hasSizeBetween(0, 2);
        assertThat(state.gold()).isEqualTo(40);
        assertThat(state.turn()).isEqualTo(17L);
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void withRoomTemplates_generatesTemplateFloorsDeterministically() {
        RunFactory templated = RunFactory.withRoomTemplates(1.0);

        RunState first = templated.startRun(4242L, heir);
        RunState second = templated.startRun(4242L, heir);

        assertThat(first.level().templateRooms()).isNotEmpty();
        assertThat(first.stateHash()).isEqualTo(second.stateHash());
        assertThat(Invariants.violations(first)).isEmpty();

        templated.enterFloor(first, 2);

        assertThat(first.level().templateRooms()).isNotEmpty();
        assertThat(Invariants.violations(first)).isEmpty();
    }

    @Test
    void withRoomTemplates_enablesVariedRoomShapes() {
        RunFactory templated = RunFactory.withRoomTemplates(0.35);

        boolean found = false;
        for (long seed = 0; seed < 50 && !found; seed++) {
            RunState state = templated.startRun(seed, heir);
            found = state.level().rooms().stream()
                    .anyMatch(room -> room.shape() != RoomShape.RECTANGLE);
        }

        assertThat(found).as("живой генератор должен использовать разные формы комнат").isTrue();
    }

    @Test
    void withRoomTemplatesDefaultChance_loadsTemplates() {
        RunFactory templated = RunFactory.withRoomTemplates();

        RunState state = templated.startRun(4242L, heir);

        assertThat(state).isNotNull();
        assertThat(state.level()).isNotNull();
    }

    @Test
    void everyPopulatedFloor_passesInvariants() {
        for (long seed = 0; seed < 200; seed++) {
            RunState state = factory.startRun(seed, heir);
            for (int depth = 2; depth <= 5; depth++) {
                factory.enterFloor(state, depth);
                assertThat(Invariants.violations(state))
                        .as("seed=%d, depth=%d", seed, depth)
                        .isEmpty();
            }
        }
    }

    @Test
    void enterFloor_rejectsSkippedOrRepeatedDepth() {
        RunState state = factory.startRun(5L, heir);

        assertThatThrownBy(() -> factory.enterFloor(state, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> factory.enterFloor(state, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> factory.enterFloor(state, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(state.depth()).isEqualTo(1);
    }

    @Test
    void startRun_withMeta_appliesUpgradesToHero() {
        MetaProgress meta = new MetaProgress(7L);
        meta.depositRunGold(10_000, BalanceConfig.defaults());
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.HP);

        RunState state = factory.startRun(7L, heir, meta);

        assertThat(state.hero().maxHp()).isEqualTo(35);
        assertThat(state.hero().hp()).isEqualTo(35);
        assertThat(state.hero().atk()).isEqualTo(6);
        assertThat(state.hero().def()).isEqualTo(2);
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void startRun_rejectsNullHeirOrMeta() {
        assertThatThrownBy(() -> factory.startRun(1L, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> factory.startRun(1L, heir, null))
                .isInstanceOf(NullPointerException.class);
    }
}
