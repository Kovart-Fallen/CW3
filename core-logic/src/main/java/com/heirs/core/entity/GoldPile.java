package com.heirs.core.entity;

import com.heirs.core.dungeon.Point;
import java.util.Objects;

/** Кучка золота на клетке этажа. Количество всегда положительное (ТЗ, FR-DNG-07). */
public record GoldPile(Point position, int amount) {

    public GoldPile {
        Objects.requireNonNull(position, "position");
        if (amount <= 0) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }
}
