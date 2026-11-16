package com.heirs.core.meta;

import java.util.List;

/** Классы наследников: базовые характеристики на уровне 1 и допустимые способности (ТЗ, 6.2). */
public enum HeroClass {
    WARRIOR(30, 5, 2, List.of(Ability.DASH, Ability.SHIELD)),
    ARCHER(22, 6, 1, List.of(Ability.DASH, Ability.ARROW_VOLLEY)),
    MAGE(18, 7, 0, List.of(Ability.FIREBALL, Ability.HEAL));

    private final int baseHp;
    private final int baseAtk;
    private final int baseDef;
    private final List<Ability> abilities;

    HeroClass(int baseHp, int baseAtk, int baseDef, List<Ability> abilities) {
        this.baseHp = baseHp;
        this.baseAtk = baseAtk;
        this.baseDef = baseDef;
        this.abilities = abilities;
    }

    public int baseHp() {
        return baseHp;
    }

    public int baseAtk() {
        return baseAtk;
    }

    public int baseDef() {
        return baseDef;
    }

    public List<Ability> allowedAbilities() {
        return abilities;
    }
}
