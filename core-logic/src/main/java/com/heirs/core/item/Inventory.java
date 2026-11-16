package com.heirs.core.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Инвентарь героя ровно на 6 слотов (FR-DNG-09); порядок слотов сохраняется. */
public final class Inventory {

    public static final int CAPACITY = 6;

    private final List<ItemType> slots = new ArrayList<>(CAPACITY);

    /** Добавляет предмет, если есть свободный слот; иначе возвращает false. */
    public boolean add(ItemType item) {
        Objects.requireNonNull(item, "item");
        if (slots.size() >= CAPACITY) {
            return false;
        }
        slots.add(item);
        return true;
    }

    public ItemType get(int slot) {
        return slots.get(slot);
    }

    public ItemType remove(int slot) {
        return slots.remove(slot);
    }

    public int size() {
        return slots.size();
    }

    public boolean isEmpty() {
        return slots.isEmpty();
    }

    public boolean isFull() {
        return slots.size() >= CAPACITY;
    }

    public List<ItemType> items() {
        return Collections.unmodifiableList(slots);
    }
}
