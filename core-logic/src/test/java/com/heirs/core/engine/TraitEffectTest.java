package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import java.util.List;
import org.junit.jupiter.api.Test;

class TraitEffectTest {

    @Test
    void myopia_increasesPickedGold() {
        Hero hero = new Hero(
                "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(2, 2),
                30, 30, 5, 2, 1, 0, 0, HeirTrait.MYOPIA);
        RunState state = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS),
                hero,
                List.of(),
                List.of(new GoldPile(new Point(3, 2), 5)));

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(state.gold()).isEqualTo(6);
        assertThat(result.events()).contains(new GameEvent.GoldPicked(new Point(3, 2), 6));
    }
}
