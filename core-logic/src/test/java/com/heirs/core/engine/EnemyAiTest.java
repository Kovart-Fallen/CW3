package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.GridPaths;
import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.Hero;
import java.util.List;
import org.junit.jupiter.api.Test;

class EnemyAiTest {

    private static RunState state(Hero hero, List<Enemy> enemies) {
        return TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS), hero, enemies, List.of());
    }

    @Test
    void ratMovesOneStepTowardHero_whenInsideAggro() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(5, 2));
        RunState state = state(hero, List.of(rat));

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(rat.position()).isEqualTo(new Point(4, 2));
        assertThat(result.events()).containsExactly(
                new GameEvent.Moved(1, new Point(5, 2), new Point(4, 2)));
    }

    @Test
    void ratStaysOutsideAggroRange() {
        Hero hero = TestStates.warrior(new Point(1, 1));
        Enemy rat = new Enemy(1, EnemyType.RAT, new Point(8, 6));
        RunState state = state(hero, List.of(rat));

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(rat.position()).isEqualTo(new Point(8, 6));
        assertThat(result.events()).isEmpty();
    }

    @Test
    void ratAggroRange_isInclusiveAtEightSteps_andExcludesNine() {
        Hero nearHero = TestStates.warrior(new Point(1, 1));
        Enemy eight = new Enemy(1, EnemyType.RAT, new Point(6, 4));
        RunState near = state(nearHero, List.of(eight));
        TestStates.processor().apply(near, new Command.Wait());

        Hero farHero = TestStates.warrior(new Point(1, 1));
        Enemy nine = new Enemy(1, EnemyType.RAT, new Point(6, 5));
        RunState far = state(farHero, List.of(nine));
        TestStates.processor().apply(far, new Command.Wait());

        assertThat(eight.position().manhattan(new Point(1, 1))).isEqualTo(7);
        assertThat(nine.position()).isEqualTo(new Point(6, 5));
    }

    @Test
    void skeletonPatrolsRandomFreeNeighbour_whenHeroOutsideAggro() {
        Hero hero = TestStates.warrior(new Point(1, 1));
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(8, 6));
        RunState state = state(hero, List.of(skeleton));

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(skeleton.position().manhattan(new Point(8, 6))).isEqualTo(1);
        assertThat(result.events()).containsExactly(
                new GameEvent.Moved(1, new Point(8, 6), skeleton.position()));
        assertThat(hero.hp()).isEqualTo(30);
    }

    @Test
    void skeletonPatrol_isDeterministicForSameSeed() {
        Hero firstHero = TestStates.warrior(new Point(1, 1));
        Enemy firstSkeleton = new Enemy(1, EnemyType.SKELETON, new Point(8, 6));
        RunState first = state(firstHero, List.of(firstSkeleton));
        TurnResult firstResult = TestStates.processor().apply(first, new Command.Wait());

        Hero secondHero = TestStates.warrior(new Point(1, 1));
        Enemy secondSkeleton = new Enemy(1, EnemyType.SKELETON, new Point(8, 6));
        RunState second = state(secondHero, List.of(secondSkeleton));
        TurnResult secondResult = TestStates.processor().apply(second, new Command.Wait());

        assertThat(firstSkeleton.position()).isEqualTo(secondSkeleton.position());
        assertThat(firstResult.events()).isEqualTo(secondResult.events());
    }

    @Test
    void skeletonPursues_whenHeroInsideAggro() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy skeleton = new Enemy(1, EnemyType.SKELETON, new Point(6, 2));
        RunState state = state(hero, List.of(skeleton));

        TestStates.processor().apply(state, new Command.Wait());

        assertThat(skeleton.position()).isEqualTo(new Point(5, 2));
    }

    @Test
    void goblinBelowThirtyPercent_fleesToCellFarthestFromHero() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy goblin = new Enemy(1, EnemyType.GOBLIN, new Point(3, 2), 10, 2, 5, 0);
        RunState state = state(hero, List.of(goblin));
        int[][] distance = GridPaths.bfsDistances(state.grid(), hero.position());
        int farthest = 0;
        for (Point neighbour : new Point(3, 2).neighbors4()) {
            if (state.grid().isWalkable(neighbour) && !neighbour.equals(hero.position())) {
                farthest = Math.max(farthest, distance[neighbour.y()][neighbour.x()]);
            }
        }

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(goblin.position()).isNotEqualTo(new Point(3, 2));
        assertThat(distance[goblin.position().y()][goblin.position().x()]).isEqualTo(farthest);
        assertThat(result.events()).containsExactly(
                new GameEvent.Moved(1, new Point(3, 2), goblin.position()));
        assertThat(hero.hp()).isEqualTo(30);
    }

    @Test
    void goblinAtExactlyThirtyPercent_pursuesAndAttacks() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy goblin = new Enemy(1, EnemyType.GOBLIN, new Point(3, 2), 10, 3, 5, 0);
        RunState state = state(hero, List.of(goblin));

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(goblin.position()).isEqualTo(new Point(3, 2));
        assertThat(result.events()).containsExactly(
                new GameEvent.Attacked(1, 0),
                new GameEvent.Damaged(0, 3, 27));
    }

    @Test
    void goblinFleeTieBreaksInNeighbourOrder_upRightDownLeft() {
        Hero hero = TestStates.warrior(new Point(3, 3));
        Enemy goblin = new Enemy(1, EnemyType.GOBLIN, new Point(4, 3), 10, 2, 5, 0);
        RunState state = state(hero, List.of(goblin));

        TestStates.processor().apply(state, new Command.Wait());

        assertThat(goblin.position()).isEqualTo(new Point(4, 2));
    }

    @Test
    void enemyCannotStepOntoAnotherEnemy() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy adjacent = new Enemy(1, EnemyType.RAT, new Point(3, 2));
        Enemy blocked = new Enemy(2, EnemyType.RAT, new Point(4, 2));
        RunState state = state(hero, List.of(adjacent, blocked));

        TurnResult result = TestStates.processor().apply(state, new Command.Wait());

        assertThat(blocked.position()).isEqualTo(new Point(4, 2));
        assertThat(result.events()).noneMatch(event -> event instanceof GameEvent.Moved moved
                && moved.entityId() == 2);
        assertThat(hero.hp()).isEqualTo(29);
    }

    @Test
    void enemyCannotStepOntoHero() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        Enemy goblin = new Enemy(1, EnemyType.GOBLIN, new Point(3, 2), 10, 2, 5, 0);
        RunState state = state(hero, List.of(goblin));

        TestStates.processor().apply(state, new Command.Wait());

        assertThat(goblin.position()).isNotEqualTo(hero.position());
    }
}
