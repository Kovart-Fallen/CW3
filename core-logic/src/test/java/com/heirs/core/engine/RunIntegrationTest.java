package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.GridPaths;
import com.heirs.core.dungeon.Point;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Интеграционный тест этапа 2: забег проходится только командами, без графики. Заодно
 * проверяются воспроизводимость stateHash после каждой команды и инварианты I1–I8.
 */
class RunIntegrationTest {

    private static final Heir HEIR = new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH);

    @Test
    void run_canBeCompletedByCommands_andReplaysDeterministically() {
        long seed = 2026L;
        List<Command> commands = new ArrayList<>();
        List<Long> hashes = new ArrayList<>();

        RunState first = runThroughFloors(seed, 3, commands, hashes);

        assertThat(first.depth()).isEqualTo(4);
        assertThat(first.hero().position()).isEqualTo(first.level().start());
        assertThat(commands).hasSizeGreaterThan(3);
        assertThat(hashes).hasSameSizeAs(commands);

        RunState replay = new RunFactory().startRun(seed, HEIR);
        TurnProcessor processor = new TurnProcessor();
        for (int i = 0; i < commands.size(); i++) {
            Command command = commands.get(i);
            TurnResult result = processor.apply(replay, command);
            assertThat(result.turnConsumed())
                    .as("command %d (%s) must be accepted", i, command)
                    .isTrue();
            Invariants.check(replay);
            assertThat(replay.stateHash())
                    .as("state hash after command %d (%s)", i, command)
                    .isEqualTo(hashes.get(i));
        }

        assertThat(replay.stateHash()).isEqualTo(first.stateHash());
        assertThat(replay.turn()).isEqualTo(commands.size());
    }

    @Test
    void differentSeed_producesDifferentRun() {
        RunState first = new RunFactory().startRun(1L, HEIR);
        RunState second = new RunFactory().startRun(2L, HEIR);

        assertThat(first.stateHash()).isNotEqualTo(second.stateHash());
    }

    private static RunState runThroughFloors(
            long seed, int descents, List<Command> commands, List<Long> hashes) {
        RunState state = new RunFactory().startRun(seed, HEIR);
        TurnProcessor processor = new TurnProcessor();

        for (int floor = 1; floor <= descents; floor++) {
            for (Direction direction : pathToStairs(state)) {
                Command command = new Command.Move(direction);
                TurnResult result = processor.apply(state, command);
                assertThat(result.turnConsumed())
                        .as("move %s on depth %d", direction, state.depth())
                        .isTrue();
                assertThat(result.events()).anyMatch(GameEvent.Moved.class::isInstance);
                Invariants.check(state);
                commands.add(command);
                hashes.add(state.stateHash());
            }

            int depthBefore = state.depth();
            TurnResult result = processor.apply(state, new Command.Descend());
            assertThat(result.turnConsumed()).isTrue();
            assertThat(result.events())
                    .containsExactly(new GameEvent.Descended(depthBefore, depthBefore + 1));
            assertThat(state.depth()).isEqualTo(depthBefore + 1);
            Invariants.check(state);
            commands.add(new Command.Descend());
            hashes.add(state.stateHash());
        }
        return state;
    }

    /** Путь от героя до лестницы; BFS от лестницы даёт расстояние, шаг — сосед с dist − 1. */
    private static List<Direction> pathToStairs(RunState state) {
        Grid grid = state.grid();
        Point stairs = state.level().stairs();
        int[][] distance = GridPaths.bfsDistances(grid, stairs);
        Point current = state.hero().position();
        List<Direction> path = new ArrayList<>();

        while (!current.equals(stairs)) {
            int remaining = distance[current.y()][current.x()];
            assertThat(remaining).as("stairs must be reachable from %s", current).isPositive();
            Direction step = null;
            for (Direction direction : Direction.values()) {
                Point next = direction.apply(current);
                if (grid.isWalkable(next) && distance[next.y()][next.x()] == remaining - 1) {
                    step = direction;
                    break;
                }
            }
            assertThat(step).as("path step from %s", current).isNotNull();
            path.add(step);
            current = step.apply(current);
        }
        return path;
    }
}
