package com.heirs.core.item;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import org.junit.jupiter.api.Test;

class FloorItemTest {

    @Test
    void storesPositionAndType() {
        FloorItem item = new FloorItem(new Point(2, 3), ItemType.HEALING_POTION);

        assertThat(item.position()).isEqualTo(new Point(2, 3));
        assertThat(item.item()).isEqualTo(ItemType.HEALING_POTION);
        assertThat(item.item().healAmount()).isEqualTo(15);
    }

    @Test
    void rejectsNulls() {
        assertThatThrownBy(() -> new FloorItem(null, ItemType.HEALING_POTION))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new FloorItem(new Point(1, 1), null))
                .isInstanceOf(NullPointerException.class);
    }
}
