package com.heirs.game.ui;

import com.heirs.core.item.ItemType;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;

/** Русские подписи для перечислений ядра (ядро строк интерфейса не знает). */
public final class Labels {

    private Labels() {
    }

    public static String heroClass(HeroClass c) {
        return switch (c) {
            case WARRIOR -> "Воин";
            case ARCHER -> "Лучник";
            case MAGE -> "Маг";
        };
    }

    public static String ability(Ability a) {
        return switch (a) {
            case DASH -> "Рывок";
            case SHIELD -> "Щит";
            case ARROW_VOLLEY -> "Залп стрел";
            case FIREBALL -> "Огненный шар";
            case HEAL -> "Исцеление";
        };
    }

    public static String item(ItemType item) {
        return switch (item) {
            case HEALING_POTION -> "Зелье лечения";
        };
    }

    public static String trait(HeirTrait trait) {
        return trait.displayName();
    }
}
