package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.entity.BossType;
import com.heirs.core.entity.Enemy;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemySpawnerBossTest {

    @Test
    void bossSpawnsInsideBossRoom_awayFromStairs() {
        DungeonLevel level = new DungeonGenerator().generate(
                11L, DungeonParams.bossFloorForDepth(5));
        Room bossRoom = level.rooms().get(level.rooms().size() - 1);

        Enemy boss = EnemySpawner.spawnBoss(level, 5, 1);

        assertThat(boss.isBoss()).isTrue();
        assertThat(boss.bossType()).isEqualTo(BossType.BONE_WARDEN);
        assertThat(boss.id()).isEqualTo(1);
        assertThat(boss.position()).isNotEqualTo(level.stairs());
        assertThat(boss.position()).isNotEqualTo(level.start());
        assertThat(level.grid().isWalkable(boss.position())).isTrue();
        assertThat(bossRoom.contains(boss.position())).isTrue();
        assertThat(boss.hp()).isEqualTo(boss.maxHp()).isPositive();
        assertThat(boss.xpReward()).isPositive();
    }

    @Test
    void regularSpawner_doesNotFillBossRoom() {
        DungeonLevel level = new DungeonGenerator().generate(
                23L, DungeonParams.bossFloorForDepth(5));
        Room bossRoom = level.rooms().get(level.rooms().size() - 1);

        List<Enemy> regular = EnemySpawner.spawn(level, 5, new GameRandom(7L));

        assertThat(regular).noneMatch(enemy -> bossRoom.contains(enemy.position()));
        assertThat(regular).allMatch(enemy -> !enemy.isBoss());
    }

    @Test
    void bossSpawnOnNonBossDepth_isRejected() {
        DungeonLevel level = new DungeonGenerator().generate(
                1L, DungeonParams.forDepth(4));

        assertThatThrownBy(() -> EnemySpawner.spawnBoss(level, 4, 1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
