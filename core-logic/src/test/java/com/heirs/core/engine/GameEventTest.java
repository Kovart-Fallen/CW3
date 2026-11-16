package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class GameEventTest {

    @Test
    void moved_carriesEntityAndPositions() {
        GameEvent.Moved event = new GameEvent.Moved(0, new Point(1, 1), new Point(2, 1));

        assertThat(event.entityId()).isZero();
        assertThat(event.from()).isEqualTo(new Point(1, 1));
        assertThat(event.to()).isEqualTo(new Point(2, 1));
    }

    @Test
    void attacked_carriesBothParticipants() {
        GameEvent.Attacked event = new GameEvent.Attacked(0, 3);

        assertThat(event.attackerId()).isZero();
        assertThat(event.targetId()).isEqualTo(3);
    }

    @Test
    void damaged_carriesAmountAndRemainingHp() {
        GameEvent.Damaged event = new GameEvent.Damaged(3, 4, 2);

        assertThat(event.entityId()).isEqualTo(3);
        assertThat(event.amount()).isEqualTo(4);
        assertThat(event.remainingHp()).isEqualTo(2);
    }

    @Test
    void goldPicked_carriesPositionAndAmount() {
        GameEvent.GoldPicked event = new GameEvent.GoldPicked(new Point(4, 5), 10);

        assertThat(event.position()).isEqualTo(new Point(4, 5));
        assertThat(event.amount()).isEqualTo(10);
    }

    @Test
    void descended_carriesOldAndNewDepth() {
        GameEvent.Descended event = new GameEvent.Descended(2, 3);

        assertThat(event.fromDepth()).isEqualTo(2);
        assertThat(event.toDepth()).isEqualTo(3);
    }

    @Test
    void levelUp_carriesNewLevel() {
        GameEvent.LevelUp event = new GameEvent.LevelUp(0, 3);

        assertThat(event.heroId()).isZero();
        assertThat(event.newLevel()).isEqualTo(3);
    }

    @Test
    void diedAndPlayerDied_carryRequiredData() {
        assertThat(new GameEvent.Died(2).entityId()).isEqualTo(2);
        assertThat(new GameEvent.PlayerDied()).isNotNull();
    }

    @Test
    void abilityEvents_carryRequiredData() {
        GameEvent.AbilityUsed used = new GameEvent.AbilityUsed(0, Ability.FIREBALL);
        GameEvent.ShieldActivated shield = new GameEvent.ShieldActivated(0, 10, 5);
        GameEvent.ShieldAbsorbed absorbed = new GameEvent.ShieldAbsorbed(0, 4);
        GameEvent.Healed healed = new GameEvent.Healed(0, 9, 29);

        assertThat(used.heroId()).isZero();
        assertThat(used.ability()).isEqualTo(Ability.FIREBALL);
        assertThat(shield.absorption()).isEqualTo(10);
        assertThat(shield.turns()).isEqualTo(5);
        assertThat(absorbed.amount()).isEqualTo(4);
        assertThat(healed.amount()).isEqualTo(9);
        assertThat(healed.remainingHp()).isEqualTo(29);
    }

    @Test
    void itemEvents_carryItemAndHealing() {
        GameEvent.ItemPicked picked =
                new GameEvent.ItemPicked(new Point(2, 3), ItemType.HEALING_POTION);
        GameEvent.ItemUsed used =
                new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, 15, 30);

        assertThat(picked.position()).isEqualTo(new Point(2, 3));
        assertThat(picked.item()).isEqualTo(ItemType.HEALING_POTION);
        assertThat(used.item()).isEqualTo(ItemType.HEALING_POTION);
        assertThat(used.healed()).isEqualTo(15);
        assertThat(used.remainingHp()).isEqualTo(30);
    }

    @Test
    void invalidPayloads_areRejected() {
        assertThatThrownBy(() -> new GameEvent.Moved(-1, new Point(0, 0), new Point(1, 0)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Moved(0, null, new Point(1, 0)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GameEvent.Attacked(1, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Damaged(1, -1, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Damaged(1, 2, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Died(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.GoldPicked(new Point(1, 1), 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.GoldPicked(null, 5))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GameEvent.Descended(1, 3))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Descended(0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.LevelUp(0, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.AbilityUsed(-1, Ability.DASH))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.AbilityUsed(0, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GameEvent.ShieldActivated(0, 0, 5))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.ShieldActivated(0, 10, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.ShieldAbsorbed(0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Healed(0, 0, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.Healed(0, 5, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.ItemPicked(null, ItemType.HEALING_POTION))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GameEvent.ItemUsed(0, null, 1, 10))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, -1, 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GameEvent.ItemUsed(0, ItemType.HEALING_POTION, 1, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hierarchyIsSealed_withExactlyFourteenEventTypes() {
        assertThat(GameEvent.class.isSealed()).isTrue();
        assertThat(Arrays.stream(GameEvent.class.getPermittedSubclasses()).map(Class::getSimpleName))
                .containsExactlyInAnyOrder(
                        "Moved", "Attacked", "Damaged", "Died",
                        "GoldPicked", "Descended", "LevelUp", "PlayerDied",
                        "AbilityUsed", "ShieldActivated", "ShieldAbsorbed", "Healed",
                        "ItemPicked", "ItemUsed");
    }
}
