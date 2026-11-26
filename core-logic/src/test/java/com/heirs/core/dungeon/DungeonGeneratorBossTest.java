package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.pathfinding.Pathfinder;
import java.util.List;
import org.junit.jupiter.api.Test;

class DungeonGeneratorBossTest {

    @Test
    void bossFloor_hasLargeRoom_withStairsInside() {
        DungeonGenerator generator = new DungeonGenerator();
        for (long seed = 0; seed < 20; seed++) {
            DungeonLevel level = generator.generate(
                    seed, DungeonParams.bossFloorForDepth(5));
            Room bossRoom = level.rooms().get(level.rooms().size() - 1);

            assertThat(bossRoom.w())
                    .as("seed=%d: boss room width", seed)
                    .isGreaterThanOrEqualTo(DungeonGenerator.BOSS_ROOM_WIDTH);
            assertThat(bossRoom.h())
                    .as("seed=%d: boss room height", seed)
                    .isGreaterThanOrEqualTo(DungeonGenerator.BOSS_ROOM_HEIGHT);
            assertThat(bossRoom.contains(level.stairs()))
                    .as("seed=%d: stairs must be inside boss room", seed)
                    .isTrue();
            assertThat(level.grid().isWalkable(level.stairs())).isTrue();
            assertThat(level.stairs()).isNotEqualTo(level.start());
        }
    }

    @Test
    void bossFloor_remainsConnected() {
        DungeonGenerator generator = new DungeonGenerator();
        for (long seed = 0; seed < 15; seed++) {
            DungeonLevel level = generator.generate(
                    seed, DungeonParams.bossFloorForDepth(10));
            int reachable = Pathfinder.findPath(
                            level.grid(), level.start(), level.stairs())
                    .map(List::size)
                    .orElse(0);

            assertThat(reachable)
                    .as("seed=%d: path to stairs", seed)
                    .isGreaterThan(0);
        }
    }

    @Test
    void normalFloor_stillHasNoBossRoomFlag() {
        DungeonParams params = DungeonParams.forDepth(5);
        assertThat(params.bossRoom()).isFalse();
        assertThat(DungeonParams.bossFloorForDepth(5).bossRoom()).isTrue();
    }
}
