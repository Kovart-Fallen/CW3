package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import com.heirs.core.rng.GameRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ItemPlacerTest {

    private static DungeonLevel level(long seed, int depth) {
        return new DungeonGenerator().generate(seed, DungeonParams.forDepth(depth));
    }

    @Test
    void placesZeroToTwoHealingPotions_onFreeRoomCells() {
        for (long seed = 0; seed < 50; seed++) {
            int depth = 1 + (int) (seed % 5);
            DungeonLevel level = level(seed, depth);
            List<Enemy> enemies = EnemySpawner.spawn(level, depth, new GameRandom(seed));
            List<GoldPile> gold = GoldPlacer.place(level, depth, new GameRandom(seed + 1), enemies);

            List<FloorItem> items = ItemPlacer.place(
                    level, depth, new GameRandom(seed + 2), enemies, gold);

            assertThat(items).hasSizeBetween(0, 2);
            Set<Point> cells = new HashSet<>();
            for (FloorItem item : items) {
                assertThat(item.item()).isEqualTo(ItemType.HEALING_POTION);
                assertThat(level.grid().isWalkable(item.position())).isTrue();
                assertThat(item.position()).isNotEqualTo(level.start());
                assertThat(item.position()).isNotEqualTo(level.stairs());
                assertThat(enemies).noneMatch(enemy -> enemy.position().equals(item.position()));
                assertThat(gold).noneMatch(pile -> pile.position().equals(item.position()));
                assertThat(cells.add(item.position())).isTrue();
                assertThat(level.rooms()).anyMatch(room -> room.contains(item.position()));
            }
        }
    }

    @Test
    void sameSeed_producesIdenticalItems() {
        DungeonLevel level = level(5, 3);
        List<Enemy> enemies = EnemySpawner.spawn(level, 3, new GameRandom(5));
        List<GoldPile> gold = GoldPlacer.place(level, 3, new GameRandom(6), enemies);

        assertThat(ItemPlacer.place(level, 3, new GameRandom(7), enemies, gold))
                .isEqualTo(ItemPlacer.place(level, 3, new GameRandom(7), enemies, gold));
    }

    @Test
    void invalidArguments_areRejected() {
        DungeonLevel level = level(1, 1);

        assertThatThrownBy(() -> ItemPlacer.place(null, 1, new GameRandom(1), List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ItemPlacer.place(level, 1, null, List.of(), List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ItemPlacer.place(level, 1, new GameRandom(1), null, List.of()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ItemPlacer.place(level, 1, new GameRandom(1), List.of(), null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ItemPlacer.place(level, 0, new GameRandom(1), List.of(), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
