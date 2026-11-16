package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.ItemType;
import java.util.List;
import org.junit.jupiter.api.Test;

class ItemUseTest {

    private static RunState state(Hero hero, List<FloorItem> items) {
        RunState state = TestStates.state(
                TestStates.level(1, hero.position(), TestStates.STAIRS),
                hero,
                List.of(),
                List.of());
        state.addFloorItems(items);
        return state;
    }

    @Test
    void movingOntoPotion_picksItUpAutomatically() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        FloorItem potion = new FloorItem(new Point(3, 2), ItemType.HEALING_POTION);
        RunState state = state(hero, List.of(potion));

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(state.floorItems()).isEmpty();
        assertThat(state.inventory().items()).containsExactly(ItemType.HEALING_POTION);
        assertThat(result.events()).contains(new GameEvent.ItemPicked(
                new Point(3, 2), ItemType.HEALING_POTION));
    }

    @Test
    void fullInventory_doesNotPickUpItem() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of(
                new FloorItem(new Point(3, 2), ItemType.HEALING_POTION)));
        for (int i = 0; i < 6; i++) {
            state.inventory().add(ItemType.HEALING_POTION);
        }

        TurnResult result = TestStates.processor().apply(state, new Command.Move(Direction.EAST));

        assertThat(state.floorItems()).hasSize(1);
        assertThat(state.inventory().size()).isEqualTo(6);
        assertThat(result.events()).noneMatch(GameEvent.ItemPicked.class::isInstance);
    }

    @Test
    void useItem_healsAndConsumesSlotAndTurn() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        hero.damage(10);
        RunState state = state(hero, List.of());
        state.inventory().add(ItemType.HEALING_POTION);

        TurnResult result = TestStates.processor().apply(state, new Command.UseItem(0));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, 10, 30));
        assertThat(hero.hp()).isEqualTo(30);
        assertThat(state.inventory().isEmpty()).isTrue();
        assertThat(state.turn()).isEqualTo(1);
    }

    @Test
    void potionNeverHealsAboveMaxHp() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        hero.damage(5);
        RunState state = state(hero, List.of());
        state.inventory().add(ItemType.HEALING_POTION);

        TestStates.processor().apply(state, new Command.UseItem(0));

        assertThat(hero.hp()).isEqualTo(hero.maxHp());
    }

    @Test
    void usingAtFullHp_isAllowedAndHealsZero() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of());
        state.inventory().add(ItemType.HEALING_POTION);

        TurnResult result = TestStates.processor().apply(state, new Command.UseItem(0));

        assertThat(result.turnConsumed()).isTrue();
        assertThat(result.events()).containsExactly(
                new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, 0, 30));
    }

    @Test
    void emptyOrInvalidSlot_isRejectedWithNoTurn() {
        Hero hero = TestStates.warrior(new Point(2, 2));
        RunState state = state(hero, List.of());

        TurnResult empty = TestStates.processor().apply(state, new Command.UseItem(0));
        state.inventory().add(ItemType.HEALING_POTION);
        TurnResult invalid = TestStates.processor().apply(state, new Command.UseItem(5));

        assertThat(empty.turnConsumed()).isFalse();
        assertThat(invalid.turnConsumed()).isFalse();
        assertThat(state.turn()).isZero();
        assertThat(state.inventory().size()).isEqualTo(1);
        assertThatThrownBy(() -> new Command.UseItem(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
