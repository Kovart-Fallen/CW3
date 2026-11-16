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
        Direction direction = direction(input);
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
        if (input.isKeyJustPressed(Input.Keys.UP) || input.isKeyJustPressed(Input.Keys.W)) {
            return Direction.NORTH;
        }
        if (input.isKeyJustPressed(Input.Keys.RIGHT) || input.isKeyJustPressed(Input.Keys.D)) {
            return Direction.EAST;
        }
        if (input.isKeyJustPressed(Input.Keys.DOWN) || input.isKeyJustPressed(Input.Keys.S)) {
            return Direction.SOUTH;
        }
        if (input.isKeyJustPressed(Input.Keys.LEFT) || input.isKeyJustPressed(Input.Keys.A)) {
            return Direction.WEST;
        }
        return null;
    }
}
