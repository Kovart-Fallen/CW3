package com.heirs.game.input;

import com.badlogic.gdx.Input;
import com.heirs.core.engine.Command;
import com.heirs.core.engine.Direction;
import java.util.Optional;

/**
 * Преобразование клавиш в команды (приложение Б ТЗ). Space переводит в режим способности:
 * следующая стрелка/WASD становится {@link Command.UseAbility}; Esc отменяет режим.
 * Бизнес-правила проверяет движок — здесь только ввод.
 */
public final class InputMapper {

    private boolean abilityMode;

    public boolean isAbilityMode() {
        return abilityMode;
    }

    public void cancelAbility() {
        abilityMode = false;
    }

    /** Опрашивает нажатия за кадр; ESC обрабатывает экран (пауза/отмена режима). */
    public Optional<Command> poll(Input input) {
        if (input.isKeyJustPressed(Input.Keys.SPACE)) {
            abilityMode = true;
            return Optional.empty();
        }
        Direction direction = abilityMode ? directionHeld(input) : direction(input);
        if (direction == null && abilityMode) {
            direction = direction(input);
        }
        if (direction != null) {
            if (abilityMode) {
                abilityMode = false;
                return Optional.of(new Command.UseAbility(direction));
            }
            return Optional.of(new Command.Move(direction));
        }
        if (abilityMode) {
            return Optional.empty();
        }
        for (int i = 0; i < 6; i++) {
            if (input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                return Optional.of(new Command.UseItem(i));
            }
        }
        if (input.isKeyJustPressed(Input.Keys.PERIOD)) {
            return Optional.of(new Command.Wait());
        }
        if (input.isKeyJustPressed(Input.Keys.ENTER)) {
            return Optional.of(new Command.Descend());
        }
        return Optional.empty();
    }

    public static Direction direction(Input input) {
        return direction(input, false);
    }

    /** Направление по удерживаемым клавишам — для непрерывного движения. */
    public static Direction directionHeld(Input input) {
        return direction(input, true);
    }

    private static Direction direction(Input input, boolean held) {
        if (pressed(input, Input.Keys.UP, held) || pressed(input, Input.Keys.W, held)) {
            return Direction.NORTH;
        }
        if (pressed(input, Input.Keys.RIGHT, held) || pressed(input, Input.Keys.D, held)) {
            return Direction.EAST;
        }
        if (pressed(input, Input.Keys.DOWN, held) || pressed(input, Input.Keys.S, held)) {
            return Direction.SOUTH;
        }
        if (pressed(input, Input.Keys.LEFT, held) || pressed(input, Input.Keys.A, held)) {
            return Direction.WEST;
        }
        return null;
    }

    private static boolean pressed(Input input, int key, boolean held) {
        return held ? input.isKeyPressed(key) : input.isKeyJustPressed(key);
    }
}
