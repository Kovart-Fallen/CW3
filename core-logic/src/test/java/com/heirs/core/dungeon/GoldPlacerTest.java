package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.rng.GameRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GoldPlacerTest {

    private static DungeonLevel level(long seed, int depth) {
        return new DungeonGenerator().generate(seed, DungeonParams.forDepth(depth));
    }

    @Test
    void placesTwoToFourPiles_ofFivePerDepth() {
        int depth = 4;
        DungeonLevel level = level(21L, depth);
        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(1L));

        List<GoldPile> piles = GoldPlacer.place(level, depth, new GameRandom(2L), enemies);

        assertThat(piles).hasSizeBetween(2, 4);
        assertThat(piles).allMatch(pile -> pile.amount() == 5 * depth);
    }

    @Test
    void pilesAreInRooms_andOffStartStairsEnemiesAndEachOther() {
        int depth = 3;
        DungeonLevel level = level(33L, depth);
        List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(3L));

        List<GoldPile> piles = GoldPlacer.place(level, depth, new GameRandom(4L), enemies);

        Set<Point> cells = new HashSet<>();
        Set<Point> enemyCells = new HashSet<>();
        for (Enemy enemy : enemies) {
            enemyCells.add(enemy.position());
        }
        for (GoldPile pile : piles) {
            assertThat(pile.position()).isNotEqualTo(level.start());
            assertThat(pile.position()).isNotEqualTo(level.stairs());
            assertThat(level.grid().isWalkable(pile.position())).isTrue();
            assertThat(enemyCells).doesNotContain(pile.position());
            assertThat(cells.add(pile.position())).isTrue();
            assertThat(level.rooms()).anyMatch(room -> room.contains(pile.position()));
        }
    }

    @Test
    void sameSeed_producesIdenticalPiles() {
        DungeonLevel level = level(44L, 2);
        List<Enemy> enemies = EnemySpawner.spawn(level, 2, new GameRandom(5L));

        List<GoldPile> first = GoldPlacer.place(level, 2, new GameRandom(6L), enemies);
        List<GoldPile> second = GoldPlacer.place(level, 2, new GameRandom(6L), enemies);

        assertThat(first).isEqualTo(second);
    }

    @Test
    void whenNoFreeCellExists_fewerPilesArePlaced() {
        DungeonLevel generated = level(1L, 1);
        Grid grid = new Grid(3, 3);
        grid.set(1, 1, Tile.FLOOR);
        DungeonLevel tiny = new DungeonLevel(
                generated.seed(), grid, List.of(new Room(1, 1, 1, 1)), new Point(1, 1), new Point(1, 1));

        assertThat(GoldPlacer.place(tiny, 1, new GameRandom(1L), List.of())).isEmpty();
    }

    @Test
    void invalidArguments_areRejected() {
        DungeonLevel level = level(1L, 1);

        assertThatThrownBy(() -> GoldPlacer.place(null, 1, new GameRandom(1L), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> GoldPlacer.place(level, 1, null, List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> GoldPlacer.place(level, 1, new GameRandom(1L), null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> GoldPlacer.place(level, 0, new GameRandom(1L), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
