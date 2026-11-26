package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.entity.BossType;
import com.heirs.core.entity.Enemy;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunFactoryBossTest {

    private static final Heir HEIR = new Heir("Босс-тест", HeroClass.WARRIOR, Ability.DASH);

    @Test
    void fifthFloor_hasBossAndLargeBossRoom() {
        RunFactory factory = new RunFactory();
        RunState state = factory.startRun(2026L, HEIR);
        for (int depth = 2; depth <= 5; depth++) {
            factory.enterFloor(state, depth);
        }

        List<Enemy> bosses = state.enemies().stream().filter(Enemy::isBoss).toList();
        DungeonLevel level = state.level();
        var bossRoom = level.rooms().get(level.rooms().size() - 1);

        assertThat(state.depth()).isEqualTo(5);
        assertThat(bosses).hasSize(1);
        assertThat(bosses.get(0).bossType()).isEqualTo(BossType.BONE_WARDEN);
        assertThat(bossRoom.contains(level.stairs())).isTrue();
        assertThat(bossRoom.w()).isGreaterThanOrEqualTo(17);
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void tenthFloor_usesNextBossType() {
        RunFactory factory = new RunFactory();
        RunState state = factory.startRun(77L, HEIR);
        for (int depth = 2; depth <= 10; depth++) {
            factory.enterFloor(state, depth);
        }

        assertThat(state.enemies()).filteredOn(Enemy::isBoss)
                .extracting(Enemy::bossType)
                .containsExactly(BossType.PLAGUE_BRUTE);
        assertThat(Invariants.violations(state)).isEmpty();
    }

    @Test
    void normalFloorsHaveNoBoss() {
        RunFactory factory = new RunFactory();
        RunState state = factory.startRun(5L, HEIR);

        assertThat(state.enemies()).noneMatch(Enemy::isBoss);
        factory.enterFloor(state, 2);
        assertThat(state.enemies()).noneMatch(Enemy::isBoss);
    }
}
