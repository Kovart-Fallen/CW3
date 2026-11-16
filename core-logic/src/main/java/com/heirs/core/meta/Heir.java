package com.heirs.core.meta;

import java.util.Objects;

/**
 * Наследник: имя, класс, способность и черта. Способность обязана входить в пул класса.
 * Трёхаргументный конструктор создаёт наследника без черты для совместимости с форматами
 * ранних этапов.
 */
public record Heir(String name, HeroClass heroClass, Ability ability, HeirTrait trait) {

    public Heir(String name, HeroClass heroClass, Ability ability) {
        this(name, heroClass, ability, HeirTrait.NONE);
    }

    public Heir {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(heroClass, "heroClass");
        Objects.requireNonNull(ability, "ability");
        Objects.requireNonNull(trait, "trait");
        if (!heroClass.allowedAbilities().contains(ability)) {
            throw new IllegalArgumentException(ability + " is not allowed for " + heroClass);
        }
    }
}
