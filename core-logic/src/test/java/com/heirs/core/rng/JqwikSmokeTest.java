package com.heirs.core.rng;

import static org.assertj.core.api.Assertions.assertThat;

import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import net.jqwik.api.constraints.IntRange;

/**
 * Дымовая проверка jqwik 1.9.3 (этап 0 плана): свойства должны запускаться вместе с JUnit 5
 * и проверять инварианты на множестве сгенерированных значений.
 *
 * <p>jqwik закреплён на версии 1.9.3 (ТЗ, раздел 3): версии 1.10+ содержат оговорку против
 * использования с ИИ-агентами. При несовместимости с JUnit 5 подбирается версия JUnit,
 * а не наоборот; запасной вариант — прогон по seed через {@code @ParameterizedTest}.
 */
class JqwikSmokeTest {

    @Property(tries = 1000)
    void nextIntBound_alwaysStaysWithinGeneratedRange(
            @ForAll long seed, @ForAll @IntRange(min = 1, max = 1000) int bound) {
        int value = new GameRandom(seed).nextInt(bound);

        assertThat(value).isBetween(0, bound - 1);
    }
}
