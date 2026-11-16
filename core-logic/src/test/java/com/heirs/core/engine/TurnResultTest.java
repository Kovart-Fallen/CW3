package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class TurnResultTest {

    @Test
    void keepsEventOrder_andFlagsConsumedTurn() {
        TurnResult result = new TurnResult(
                List.of(new GameEvent.Died(2), new GameEvent.PlayerDied()), true);

        assertThat(result.events()).extracting(GameEvent::getClass)
                .containsExactly(GameEvent.Died.class, GameEvent.PlayerDied.class);
        assertThat(result.turnConsumed()).isTrue();
    }

    @Test
    void copiesEventList() {
        List<GameEvent> events = new ArrayList<>();
        events.add(new GameEvent.Died(1));

        TurnResult result = new TurnResult(events, true);
        events.clear();

        assertThat(result.events()).hasSize(1);
        assertThatThrownBy(() -> result.events().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void rejected_hasNoEventsAndNoTurn() {
        TurnResult result = TurnResult.rejected();

        assertThat(result.events()).isEmpty();
        assertThat(result.turnConsumed()).isFalse();
    }
}
