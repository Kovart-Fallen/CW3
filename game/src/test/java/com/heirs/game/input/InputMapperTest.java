package com.heirs.game.input;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.badlogic.gdx.Input;
import com.heirs.core.engine.Command;
import com.heirs.core.engine.Direction;
import java.util.Arrays;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InputMapperTest {

    private static Input input(int... pressed) {
        Input input = mock(Input.class);
        when(input.isKeyJustPressed(anyInt())).thenAnswer(invocation ->
                Arrays.stream(pressed).anyMatch(key -> key == (int) invocation.getArgument(0)));
        return input;
    }

    @Test
    void arrowsAndWasd_mapToMovement() {
        assertThat(new InputMapper().poll(input(Input.Keys.UP)))
                .contains(new Command.Move(Direction.NORTH));
        assertThat(new InputMapper().poll(input(Input.Keys.W)))
                .contains(new Command.Move(Direction.NORTH));
        assertThat(new InputMapper().poll(input(Input.Keys.RIGHT)))
                .contains(new Command.Move(Direction.EAST));
        assertThat(new InputMapper().poll(input(Input.Keys.D)))
                .contains(new Command.Move(Direction.EAST));
        assertThat(new InputMapper().poll(input(Input.Keys.DOWN)))
                .contains(new Command.Move(Direction.SOUTH));
        assertThat(new InputMapper().poll(input(Input.Keys.S)))
                .contains(new Command.Move(Direction.SOUTH));
        assertThat(new InputMapper().poll(input(Input.Keys.LEFT)))
                .contains(new Command.Move(Direction.WEST));
        assertThat(new InputMapper().poll(input(Input.Keys.A)))
                .contains(new Command.Move(Direction.WEST));
    }

    @Test
    void spaceThenDirection_producesAbility_andClearsMode() {
        InputMapper mapper = new InputMapper();

        assertThat(mapper.poll(input(Input.Keys.SPACE))).isEmpty();
        assertThat(mapper.isAbilityMode()).isTrue();
        assertThat(mapper.poll(input(Input.Keys.RIGHT)))
                .contains(new Command.UseAbility(Direction.EAST));
        assertThat(mapper.isAbilityMode()).isFalse();
        assertThat(mapper.poll(input(Input.Keys.RIGHT)))
                .contains(new Command.Move(Direction.EAST));
    }

    @Test
    void escapeCancelsAbilityMode() {
        InputMapper mapper = new InputMapper();
        mapper.poll(input(Input.Keys.SPACE));

        mapper.cancelAbility();

        assertThat(mapper.isAbilityMode()).isFalse();
        assertThat(mapper.poll(input(Input.Keys.UP)))
                .contains(new Command.Move(Direction.NORTH));
    }

    @Test
    void waitAndDescend_mapOnlyOutsideAbilityMode() {
        assertThat(new InputMapper().poll(input(Input.Keys.PERIOD)))
                .contains(new Command.Wait());
        assertThat(new InputMapper().poll(input(Input.Keys.ENTER)))
                .contains(new Command.Descend());

        InputMapper mapper = new InputMapper();
        mapper.poll(input(Input.Keys.SPACE));
        assertThat(mapper.poll(input(Input.Keys.PERIOD))).isEmpty();
        assertThat(mapper.poll(input(Input.Keys.ENTER))).isEmpty();
        assertThat(mapper.isAbilityMode()).isTrue();
    }

    @Test
    void digitsOneToSix_mapToInventorySlots() {
        assertThat(new InputMapper().poll(input(Input.Keys.NUM_1)))
                .contains(new Command.UseItem(0));
        assertThat(new InputMapper().poll(input(Input.Keys.NUM_6)))
                .contains(new Command.UseItem(5));

        InputMapper mapper = new InputMapper();
        mapper.poll(input(Input.Keys.SPACE));
        assertThat(mapper.poll(input(Input.Keys.NUM_1))).isEmpty();
        assertThat(mapper.isAbilityMode()).isTrue();
    }

    @Test
    void heldDirection_isAvailableForContinuousMovement() {
        Input input = mock(Input.class);
        when(input.isKeyPressed(Input.Keys.D)).thenReturn(true);

        assertThat(InputMapper.directionHeld(input)).isEqualTo(Direction.EAST);
        assertThat(InputMapper.direction(input)).isNull();
    }

    @Test
    void unknownOrEmptyInput_givesNoCommand() {
        assertThat(new InputMapper().poll(input())).isEmpty();
        assertThat(new InputMapper().poll(input(Input.Keys.X))).isEmpty();
        assertThat(new InputMapper().poll(input(Input.Keys.ESCAPE))).isEmpty();
    }
}
