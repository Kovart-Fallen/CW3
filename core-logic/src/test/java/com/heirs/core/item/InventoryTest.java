package com.heirs.core.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class InventoryTest {

    @Test
    void capacityBoundaries_fiveSixSeven() {
        Inventory inventory = new Inventory();
        assertThat(inventory.isEmpty()).isTrue();

        for (int i = 0; i < 5; i++) {
            assertThat(inventory.add(ItemType.HEALING_POTION)).isTrue();
        }
        assertThat(inventory.size()).isEqualTo(5);
        assertThat(inventory.isEmpty()).isFalse();
        assertThat(inventory.add(ItemType.HEALING_POTION)).isTrue();
        assertThat(inventory.size()).isEqualTo(6);
        assertThat(inventory.isFull()).isTrue();
        assertThat(inventory.add(ItemType.HEALING_POTION)).isFalse();
        assertThat(inventory.size()).isEqualTo(6);
    }

    @Test
    void remove_returnsItemAndShiftsFollowingSlots() {
        Inventory inventory = new Inventory();
        inventory.add(ItemType.HEALING_POTION);
        inventory.add(ItemType.HEALING_POTION);

        assertThat(inventory.remove(0)).isEqualTo(ItemType.HEALING_POTION);
        assertThat(inventory.size()).isEqualTo(1);
        assertThat(inventory.get(0)).isEqualTo(ItemType.HEALING_POTION);
        assertThatThrownBy(() -> inventory.remove(1)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    @Test
    void nullItem_isRejected_andListIsUnmodifiable() {
        Inventory inventory = new Inventory();
        inventory.add(ItemType.HEALING_POTION);

        assertThatThrownBy(() -> inventory.add(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> inventory.items().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
