package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Fuzz (ТЗ, 9.2): 10 000 случайных команд на каждый seed, инварианты I1–I8 после каждой.
 * Генератор команд — отдельный GameRandom, поэтому прогон детерминирован; seed и номер
 * команды попадают в сообщение при любом нарушении.
 */
class FuzzTest {

    private static final int COMMANDS_PER_SEED = 10_000;
    private static final List<Heir> HEIRS = List.of(
            new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH),
            new Heir("Мирена", HeroClass.WARRIOR, Ability.SHIELD),
            new Heir("Торн", HeroClass.ARCHER, Ability.DASH),
            new Heir("Лидия", HeroClass.ARCHER, Ability.ARROW_VOLLEY),
            new Heir("Бранн", HeroClass.MAGE, Ability.FIREBALL),
            new Heir("Сора", HeroClass.MAGE, Ability.HEAL));

    static LongStream seeds() {
        return LongStream.range(0, 20);
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void randomCommands_neverViolateInvariants(long seed) {
        GameRandom commandRandom = new GameRandom(seed);
        Heir heir = HEIRS.get(Math.floorMod(seed, HEIRS.size()));
        RunFactory factory = new RunFactory();
        TurnProcessor processor = new TurnProcessor(factory);
        RunState state = factory.startRun(seed, heir);

        for (int i = 0; i < COMMANDS_PER_SEED; i++) {
            Command command = randomCommand(commandRandom);
            try {
                processor.apply(state, command);
                Invariants.check(state);
            } catch (RuntimeException e) {
                throw new AssertionError(
                        "fuzz violation: seed=" + seed + ", command #" + i + " " + command, e);
            }
            if (state.isFinished()) {
                state = factory.startRun(seed, heir);
            }
        }
    }

    @Test
    void commandGenerator_usesOnlyDeterministicApi() {
        GameRandom first = new GameRandom(1L);
        GameRandom second = new GameRandom(1L);

        for (int i = 0; i < 100; i++) {
            assertThat(randomCommand(first)).isEqualTo(randomCommand(second));
        }
    }

    private static Command randomCommand(GameRandom random) {
        int roll = random.nextInt(100);
        if (roll < 8) {
            return new Command.Descend();
        }
        if (roll < 18) {
            return new Command.Wait();
        }
        Direction direction = Direction.values()[random.nextInt(Direction.values().length)];
        if (roll < 38) {
            return new Command.UseAbility(direction);
        }
        return new Command.Move(direction);
    }
}
