package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import com.heirs.core.pathfinding.Pathfinder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Интеграционный тест: забег проходится только командами, без графики, по заселённым этажам.
 * Бот атакует соседних врагов и идёт к лестнице по A*, поэтому проверяются вместе движок,
 * ИИ, размещение и бой. После каждой команды вызываются инварианты, а повторный забег по seed
 * обязан совпасть по stateHash.
 */
class RunIntegrationTest {

    private static final Heir HEIR = new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH);

    @Test
    void run_canBeCompletedByCommands_andReplaysDeterministically() {
        long seed = 2026L;
        List<Command> commands = new ArrayList<>();
        List<Long> hashes = new ArrayList<>();
        MetaProgress meta = maxedMeta();

        RunState first = runThroughFloors(seed, 3, meta, commands, hashes);

        assertThat(first.depth()).isEqualTo(4);
        assertThat(first.hero().isAlive()).isTrue();
        assertThat(first.hero().position()).isEqualTo(first.level().start());
        assertThat(commands).hasSizeGreaterThan(3);
        assertThat(hashes).hasSameSizeAs(commands);

        RunState replay = new RunFactory().startRun(seed, HEIR, meta);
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

    private static MetaProgress maxedMeta() {
        MetaProgress meta = new MetaProgress(2026L);
        meta.depositRunGold(100_000, BalanceConfig.defaults());
        for (UpgradeType type : List.of(UpgradeType.ATK, UpgradeType.DEF, UpgradeType.HP)) {
            while (meta.notMaxed(type)) {
                meta.purchase(type);
            }
        }
        return meta;
    }

    private static RunState runThroughFloors(
            long seed,
            int descents,
            MetaProgress meta,
            List<Command> commands,
            List<Long> hashes) {
        RunState state = new RunFactory().startRun(seed, HEIR, meta);
        TurnProcessor processor = new TurnProcessor();

        int guard = 0;
        while (state.depth() <= descents) {
            Command command = nextCommand(state);
            TurnResult result = processor.apply(state, command);
            assertThat(result.turnConsumed())
                    .as("command %s on depth %d must be accepted", command, state.depth())
                    .isTrue();
            Invariants.check(state);
            assertThat(state.hero().isAlive()).as("hero must survive depth %d", state.depth()).isTrue();
            commands.add(command);
            hashes.add(state.stateHash());
            guard++;
            assertThat(guard).as("run must finish in a bounded number of commands").isLessThan(20_000);
        }
        return state;
    }

    /** Сначала добивает соседнего врага, затем идёт к лестнице по A*; на лестнице спускается. */
    private static Command nextCommand(RunState state) {
        Point position = state.hero().position();
        for (Direction direction : Direction.values()) {
            Point target = direction.apply(position);
            if (state.enemyAt(target).isPresent()) {
                return new Command.Move(direction);
            }
        }
        if (state.grid().get(position) == Tile.STAIRS_DOWN) {
            return new Command.Descend();
        }
        Optional<List<Point>> path =
                Pathfinder.findPath(state.grid(), position, state.level().stairs());
        assertThat(path).as("stairs must stay reachable from %s", position).isPresent();
        assertThat(path.get()).isNotEmpty();
        return new Command.Move(directionBetween(position, path.get().get(0)));
    }

    private static Direction directionBetween(Point from, Point to) {
        for (Direction direction : Direction.values()) {
            if (direction.apply(from).equals(to)) {
                return direction;
            }
        }
        throw new AssertionError("points are not adjacent: " + from + " -> " + to);
    }
}
