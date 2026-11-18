package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.rng.GameRandom;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Property-тесты населения этажа (этап 4, FR-DNG-06..07, FR-AI-05): на 1000 случайных
 * (seed, depth) проверяются бюджет угрозы, комнаты, проходимость, уникальность клеток и золото.
 */
class FloorPopulationPropertyTest {

    private final DungeonGenerator generator = new DungeonGenerator();
    private final DungeonGenerator templated =
            new DungeonGenerator(RoomTemplateLoader.loadBundled(), 1.0);

    @Property(tries = 1000)
    void populationObeysPlacementRules(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 20) int depth) {
        DungeonLevel level = generator.generate(seed, DungeonParams.forDepth(depth));
        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(seed));
        List<GoldPile> gold = GoldPlacer.place(level, depth, new GameRandom(~seed), enemies);

        int threat = enemies.stream().mapToInt(enemy -> enemy.type().threatCost()).sum();
        assertThat(threat)
                .as("seed=%s, depth=%s", seed, depth)
                .isLessThanOrEqualTo(EnemyType.threatBudget(depth));

        Set<Point> enemyCells = new HashSet<>();
        Map<Room, Integer> perRoom = new HashMap<>();
        for (Enemy enemy : enemies) {
            assertThat(level.grid().isWalkable(enemy.position())).isTrue();
            assertThat(enemy.position()).isNotEqualTo(level.start());
            assertThat(enemy.position()).isNotEqualTo(level.stairs());
            assertThat(enemyCells.add(enemy.position())).isTrue();
            assertThat(level.rooms().get(0).contains(enemy.position())).isFalse();
            assertThat(level.rooms()).anyMatch(room -> room.contains(enemy.position()));
            for (Room room : level.rooms()) {
                if (room.contains(enemy.position())) {
                    perRoom.merge(room, 1, Integer::sum);
                }
            }
        }
        assertThat(perRoom.values()).allMatch(count -> count <= 3);

        assertThat(gold).hasSizeBetween(2, 4);
        Set<Point> goldCells = new HashSet<>();
        for (GoldPile pile : gold) {
            assertThat(pile.amount()).isEqualTo(5 * depth);
            assertThat(level.grid().isWalkable(pile.position())).isTrue();
            assertThat(pile.position()).isNotEqualTo(level.start());
            assertThat(pile.position()).isNotEqualTo(level.stairs());
            assertThat(enemyCells).doesNotContain(pile.position());
            assertThat(goldCells.add(pile.position())).isTrue();
            assertThat(level.rooms()).anyMatch(room -> room.contains(pile.position()));
        }
    }

    @Property(tries = 500)
    void templatedPopulationObeysThreatBudgetAndPlacementRules(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 20) int depth) {
        DungeonParams params = new DungeonParams(
                64, 40, Math.min(8 + depth, 16), 4, 11);
        DungeonLevel level = templated.generate(seed, params);
        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(seed));

        int threat = enemies.stream().mapToInt(enemy -> enemy.type().threatCost()).sum();
        assertThat(threat)
                .as("seed=%s, depth=%s", seed, depth)
                .isLessThanOrEqualTo(EnemyType.threatBudget(depth));

        Set<Point> enemyCells = new HashSet<>();
        Map<Room, Integer> perRoom = new HashMap<>();
        for (Enemy enemy : enemies) {
            assertThat(level.grid().isWalkable(enemy.position())).isTrue();
            assertThat(enemy.position()).isNotEqualTo(level.start());
            assertThat(enemy.position()).isNotEqualTo(level.stairs());
            assertThat(enemyCells.add(enemy.position())).isTrue();
            assertThat(level.rooms().get(0).contains(enemy.position())).isFalse();
            assertThat(level.rooms()).anyMatch(room -> room.contains(enemy.position()));
            for (Room room : level.rooms()) {
                if (room.contains(enemy.position())) {
                    perRoom.merge(room, 1, Integer::sum);
                }
            }
        }
        assertThat(perRoom.values()).allMatch(count -> count <= 3);
    }

    @Property(tries = 1000)
    void threatBudgetNeverDecreasesWithDepth(
            @ForAll @IntRange(min = 1, max = 99) int depth) {
        assertThat(EnemyType.threatBudget(depth + 1))
                .isGreaterThanOrEqualTo(EnemyType.threatBudget(depth));
    }
}
