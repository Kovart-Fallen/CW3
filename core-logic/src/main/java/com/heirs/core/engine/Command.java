package com.heirs.core.engine;

import java.util.Objects;

/**
 * Команда игрока на один ход (ТЗ, FR-TRN-02). Иерархия закрыта: новых видов команд нельзя
 * добавить вне этого файла, поэтому обработчик хода обязан рассмотреть все варианты.
 */
public sealed interface Command
        permits Command.Move,
                Command.Wait,
                Command.Descend,
                Command.UseAbility,
                Command.UseItem {

    /** Движение на одну клетку в выбранном направлении; вход в клетку врага — атака. */
    record Move(Direction direction) implements Command {
        public Move {
            Objects.requireNonNull(direction, "direction");
        }
    }

    /** Пропуск хода. */
    record Wait() implements Command {
    }

    /** Спуск на следующий этаж; допустим только на клетке лестницы. */
    record Descend() implements Command {
    }

    /** Применение активной способности в выбранном направлении (этап 5). */
    record UseAbility(Direction direction) implements Command {
        public UseAbility {
            Objects.requireNonNull(direction, "direction");
        }
    }

    /** Использовать предмет из слота инвентаря (0..5); этап 11. */
    record UseItem(int slot) implements Command {
        public UseItem {
            if (slot < 0) {
                throw new IllegalArgumentException("slot must be >= 0: " + slot);
            }
        }
    }
}
