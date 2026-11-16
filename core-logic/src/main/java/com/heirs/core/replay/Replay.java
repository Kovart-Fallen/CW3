package com.heirs.core.replay;

import com.heirs.core.meta.Heir;
import java.util.List;
import java.util.Objects;

/**
 * Golden-реплей (ТЗ, раздел 7.4): seed, глубина, наследник, команды и ожидаемый stateHash.
 * Формат версии 1; команды: {@code MOVE:N/E/S/W}, {@code WAIT}, {@code DESCEND},
 * {@code ABILITY:N/E/S/W} (допустим и синоним {@code USE:...}).
 */
public record Replay(
        int formatVersion,
        String name,
        long seed,
        int depth,
        Heir heir,
        List<String> commands,
        String expectedHash) {

    public static final int FORMAT_VERSION = 1;

    public Replay {
        if (formatVersion != FORMAT_VERSION) {
            throw new IllegalArgumentException("unsupported replay formatVersion: " + formatVersion);
        }
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("replay name must not be blank");
        }
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
        Objects.requireNonNull(heir, "heir");
        commands = List.copyOf(Objects.requireNonNull(commands, "commands"));
        Objects.requireNonNull(expectedHash, "expectedHash");
        if (!expectedHash.matches("[0-9a-fA-F]{16}")) {
            throw new IllegalArgumentException(
                    "expectedHash must contain 16 hex digits: " + expectedHash);
        }
    }
}
