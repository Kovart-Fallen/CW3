package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemySpawnerTemplateTest {

    @Test
    void spawn_usesTemplateEnemySlotsBeforeRandomCells() {
        DungeonLevel level = templateLevel();
        RoomTemplatePlacement placement = level.templateRooms().get(0);

        List<Enemy> enemies = EnemySpawner.spawn(level, 1, new GameRandom(42L));

        assertThat(enemies).hasSize(EnemySpawner.MAX_ENEMIES_PER_ROOM);
        assertThat(enemies.stream().map(Enemy::position).toList())
                .containsAll(placement.enemySlotsWorld());
        assertThat(enemies.stream().mapToInt(enemy -> enemy.type().threatCost()).sum())
                .isLessThanOrEqualTo(EnemyType.threatBudget(1));
    }

    @Test
    void slotOccupiedByStairs_isNotUsedForEnemy() {
        DungeonLevel base = templateLevel();
        RoomTemplatePlacement placement = base.templateRooms().get(0);
        Point stairSlot = placement.enemySlotsWorld().get(0);
        base.grid().set(stairSlot, Tile.STAIRS_DOWN);
        DungeonLevel level = new DungeonLevel(
                base.seed(), base.grid(), base.rooms(), base.start(), stairSlot,
                base.templateRooms());

        List<Enemy> enemies = EnemySpawner.spawn(level, 1, new GameRandom(42L));

        assertThat(enemies).isNotEmpty();
        assertThat(enemies.stream().map(Enemy::position))
                .doesNotContain(stairSlot);
        assertThat(enemies.stream().map(Enemy::position).toList())
                .contains(placement.enemySlotsWorld().get(1));
    }

    @Test
    void spawn_doesNotExceedThreeEnemiesPerTemplateRoom() {
        DungeonLevel level = templateLevel();

        List<Enemy> enemies = EnemySpawner.spawn(level, 20, new GameRandom(7L));

        RoomTemplatePlacement placement = level.templateRooms().get(0);
        long inTemplateRoom = enemies.stream()
                .filter(enemy -> placement.room().contains(enemy.position()))
                .count();
        assertThat(inTemplateRoom).isLessThanOrEqualTo(EnemySpawner.MAX_ENEMIES_PER_ROOM);
    }

    private static DungeonLevel templateLevel() {
        Grid grid = new Grid(16, 12);
        Room startRoom = new Room(1, 1, 3, 3);
        Room templateRoom = new Room(6, 2, 7, 7);
        carve(grid, startRoom);
        carve(grid, templateRoom);

        boolean[][] walkable = new boolean[7][7];
        for (boolean[] row : walkable) {
            java.util.Arrays.fill(row, true);
        }
        RoomTemplate template = new RoomTemplate(
                "test-template", 7, 7, walkable,
                List.of(new Point(0, 3), new Point(6, 3)),
                List.of(new Point(2, 2), new Point(4, 4)),
                List.of());
        RoomTemplatePlacement placement = new RoomTemplatePlacement(templateRoom, template);
        Point start = new Point(1, 1);
        Point stairs = new Point(2, 2);
        grid.set(stairs, Tile.STAIRS_DOWN);
        return new DungeonLevel(
                1L, grid, List.of(startRoom, templateRoom), start, stairs, List.of(placement));
    }

    private static void carve(Grid grid, Room room) {
        for (int y = room.y(); y < room.y() + room.h(); y++) {
            for (int x = room.x(); x < room.x() + room.w(); x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
    }
}
