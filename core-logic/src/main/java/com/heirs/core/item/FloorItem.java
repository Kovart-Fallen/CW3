package com.heirs.core.item;

import com.heirs.core.dungeon.Point;
import java.util.Objects;

/** Предмет, лежащий на клетке этажа. */
public record FloorItem(Point position, ItemType item) {

    public FloorItem {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(item, "item");
    }
}
