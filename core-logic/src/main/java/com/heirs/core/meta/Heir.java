package com.heirs.core.meta;

import java.util.Objects;

/** Наследник: имя, класс и способность. Способность обязана входить в пул класса. */
public record Heir(String name, HeroClass heroClass, Ability ability) {

    public Heir {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(heroClass, "heroClass");
        Objects.requireNonNull(ability, "ability");
        if (!heroClass.allowedAbilities().contains(ability)) {
            throw new IllegalArgumentException(ability + " is not allowed for " + heroClass);
        }
    }
}
