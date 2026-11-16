package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.rng.GameRandom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnemySpawnerTest {

    private static DungeonLevel level(long seed, int depth) {
        return new DungeonGenerator().generate(seed, DungeonParams.forDepth(depth));
    }

    private static int threat(List<Enemy> enemies) {
        return enemies.stream().mapToInt(enemy -> enemy.type().threatCost()).sum();
    }

    @Test
    void firstFloor_spendsWholeBudget_onRatsOnly() {
        DungeonLevel level = level(11L, 1);

        List<Enemy> enemies = EnemySpawner.spawn(level, 1, new GameRandom(5L));

        assertThat(enemies).hasSize(EnemyType.threatBudget(1));
        assertThat(enemies).allMatch(enemy -> enemy.type() == EnemyType.RAT);
        assertThat(threat(enemies)).isEqualTo(EnemyType.threatBudget(1));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 5, 10, 20})
    void threatNeverExceedsBudget_andTypesAreUnlockedByDepth(int depth) {
        DungeonLevel level = level(100L + depth, depth);

        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(depth));

        assertThat(threat(enemies)).isLessThanOrEqualTo(EnemyType.threatBudget(depth));
        assertThat(enemies).allMatch(enemy -> enemy.type().isAvailableAt(depth));
    }

    @Test
    void enemiesStayOffStartStairsAndWalls_andNeverShareACell() {
        DungeonLevel level = level(77L, 4);

        List<Enemy> enemies = EnemySpawner.spawn(level, 4, new GameRandom(9L));

        Set<Point> cells = new HashSet<>();
        for (Enemy enemy : enemies) {
            assertThat(enemy.position()).isNotEqualTo(level.start());
            assertThat(enemy.position()).isNotEqualTo(level.stairs());
            assertThat(level.grid().isWalkable(enemy.position())).isTrue();
            assertThat(level.rooms()).anyMatch(room -> room.contains(enemy.position()));
            assertThat(cells.add(enemy.position())).isTrue();
        }
    }

    @Test
    void noEnemyAppearsInStartRoom_andNoRoomHasMoreThanThree() {
        DungeonLevel level = level(123L, 6);

        List<Enemy> enemies = EnemySpawner.spawn(level, 6, new GameRandom(4L));

        assertThat(enemies).noneMatch(enemy -> level.rooms().get(0).contains(enemy.position()));
        assertThat(enemies).allMatch(enemy ->
                level.rooms().stream().anyMatch(room -> room.contains(enemy.position())));
        Map<Room, Integer> perRoom = new HashMap<>();
        for (Enemy enemy : enemies) {
            for (Room room : level.rooms()) {
                if (room.contains(enemy.position())) {
                    perRoom.merge(room, 1, Integer::sum);
                }
            }
        }
        assertThat(perRoom.values()).allMatch(count -> count <= 3);
    }

    @Test
    void idsAreSequentialAndStatsScaleWithDepth() {
        int depth = 5;
        DungeonLevel level = level(8L, depth);

        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(8L));

        for (int i = 0; i < enemies.size(); i++) {
            Enemy enemy = enemies.get(i);
            assertThat(enemy.id()).isEqualTo(i + 1);
            assertThat(enemy.hp()).isEqualTo(enemy.type().hpAtDepth(depth));
            assertThat(enemy.maxHp()).isEqualTo(enemy.type().hpAtDepth(depth));
            assertThat(enemy.atk()).isEqualTo(enemy.type().atkAtDepth(depth));
        }
    }

    @Test
    void sameSeed_producesIdenticalEnemies() {
        DungeonLevel level = level(5L, 3);

        List<Enemy> first = EnemySpawner.spawn(level, 3, new GameRandom(42L));
        List<Enemy> second = EnemySpawner.spawn(level, 3, new GameRandom(42L));

        assertThat(first).hasSameSizeAs(second);
        for (int i = 0; i < first.size(); i++) {
            assertThat(first.get(i).id()).isEqualTo(second.get(i).id());
            assertThat(first.get(i).type()).isEqualTo(second.get(i).type());
            assertThat(first.get(i).position()).isEqualTo(second.get(i).position());
            assertThat(first.get(i).hp()).isEqualTo(second.get(i).hp());
        }
    }

    @Test
    void noRoomsAfterStart_meansNoEnemies() {
        DungeonLevel generated = level(1L, 1);
        DungeonLevel onlyStartRoom = new DungeonLevel(
                generated.seed(),
                generated.grid(),
                List.of(generated.rooms().get(0)),
                generated.start(),
                generated.stairs());

        assertThat(EnemySpawner.spawn(onlyStartRoom, 1, new GameRandom(1L))).isEmpty();
    }

    @Test
    void invalidArguments_areRejected() {
        DungeonLevel level = level(1L, 1);

        assertThatThrownBy(() -> EnemySpawner.spawn(null, 1, new GameRandom(1L)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> EnemySpawner.spawn(level, 1, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> EnemySpawner.spawn(level, 0, new GameRandom(1L)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
