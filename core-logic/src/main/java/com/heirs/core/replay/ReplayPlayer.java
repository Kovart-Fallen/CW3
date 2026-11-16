package com.heirs.core.replay;

import com.heirs.core.engine.Command;
import com.heirs.core.engine.Direction;
import com.heirs.core.engine.Invariants;
import com.heirs.core.engine.RunFactory;
import com.heirs.core.engine.RunState;
import com.heirs.core.engine.TurnProcessor;

/** Проигрывает golden-реплей на реальном движке и проверяет stateHash (ТЗ, 7.4). */
public final class ReplayPlayer {

    private ReplayPlayer() {
    }

    /** Возвращает фактический stateHashHex после всех команд. */
    public static String play(Replay replay) {
        RunFactory factory = new RunFactory();
        RunState state = factory.startRun(replay.seed(), replay.heir());
        for (int depth = 2; depth <= replay.depth(); depth++) {
            factory.enterFloor(state, depth);
        }
        TurnProcessor processor = new TurnProcessor(factory);
        for (int i = 0; i < replay.commands().size(); i++) {
            Command command = parse(replay.commands().get(i), i);
            processor.apply(state, command);
            Invariants.check(state);
        }
        return state.stateHashHex();
    }

    /** Проверяет ожидаемый хэш; при расхождении бросает ReplayException с диагностикой. */
    public static void verify(Replay replay) {
        String actual = play(replay);
        if (!actual.equalsIgnoreCase(replay.expectedHash())) {
            throw new ReplayException(
                    "replay '" + replay.name() + "' hash mismatch: expected "
                            + replay.expectedHash() + ", actual " + actual);
        }
    }

    /** Разбирает команду replay; поддерживаются MOVE, WAIT, DESCEND, ABILITY/USE. */
    public static Command parse(String text, int index) {
        if (text == null || text.isBlank()) {
            throw new ReplayException("command #" + index + " is blank");
        }
        if (text.equals("WAIT")) {
            return new Command.Wait();
        }
        if (text.equals("DESCEND")) {
            return new Command.Descend();
        }
        int colon = text.indexOf(':');
        if (colon < 0) {
            throw new ReplayException("unknown command #" + index + ": " + text);
        }
        String verb = text.substring(0, colon);
        String code = text.substring(colon + 1);
        Direction direction;
        try {
            direction = Direction.fromCode(code);
        } catch (IllegalArgumentException e) {
            throw new ReplayException("unknown direction in command #" + index + ": " + text, e);
        }
        return switch (verb) {
            case "MOVE" -> new Command.Move(direction);
            case "ABILITY", "USE" -> new Command.UseAbility(direction);
            default -> throw new ReplayException("unknown command #" + index + ": " + text);
        };
    }
}
