package com.heirs.core.item;

/** Предметы инвентаря (FR-DNG-09). */
public enum ItemType {
    HEALING_POTION(15);

    private final int healAmount;

    ItemType(int healAmount) {
        this.healAmount = healAmount;
    }

    public int healAmount() {
        return healAmount;
    }
}
