package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class CommandTest {

    @Test
    void moveAndUseAbility_keepDirection() {
        Command.Move move = new Command.Move(Direction.EAST);
        Command.UseAbility ability = new Command.UseAbility(Direction.WEST);

        assertThat(move.direction()).isEqualTo(Direction.EAST);
        assertThat(ability.direction()).isEqualTo(Direction.WEST);
    }

    @Test
    void waitAndDescend_areValueObjects() {
        assertThat(new Command.Wait()).isEqualTo(new Command.Wait());
        assertThat(new Command.Descend()).isEqualTo(new Command.Descend());
    }

    @Test
    void commandsWithNullDirection_areRejected() {
        assertThatThrownBy(() -> new Command.Move(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Command.UseAbility(null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void useItem_keepsSlot_andRejectsNegative() {
        assertThat(new Command.UseItem(3).slot()).isEqualTo(3);
        assertThatThrownBy(() -> new Command.UseItem(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hierarchyIsSealed_withExactlyFiveCommands() {
        assertThat(Command.class.isSealed()).isTrue();
        assertThat(Arrays.stream(Command.class.getPermittedSubclasses()).map(Class::getSimpleName))
                .containsExactlyInAnyOrder("Move", "Wait", "Descend", "UseAbility", "UseItem");
    }
}
