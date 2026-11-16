package com.heirs.core.meta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.heirs.core.rng.GameRandom;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

class HeirGeneratorTest {

    private final HeirGenerator generator = new HeirGenerator();

    static LongStream seeds() {
        return LongStream.range(0, 300);
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void offersDistinctHeirs_withValidAbilities(long seed) {
        List<Heir> heirs = generator.generate(new GameRandom(seed), 3);
        assertEquals(3, heirs.size());
        Set<String> combos = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Heir h : heirs) {
            assertTrue(h.heroClass().allowedAbilities().contains(h.ability()));
            assertTrue(combos.add(h.heroClass() + "/" + h.ability()), "duplicate class/ability");
            assertTrue(names.add(h.name()), "duplicate name");
        }
    }

    @ParameterizedTest
    @MethodSource("seeds")
    void sameSeed_givesSameOffer(long seed) {
        assertEquals(generator.generate(new GameRandom(seed), 3), generator.generate(new GameRandom(seed), 3));
    }

    @Test
    void offeredTraits_areDistinctWithinOneOffer_wherePossible() {
        for (long seed = 0; seed < 100; seed++) {
            List<Heir> heirs = generator.generate(new GameRandom(seed), 5);
            Set<HeirTrait> traits = new HashSet<>();
            for (Heir heir : heirs) {
                traits.add(heir.trait());
            }
            assertTrue(traits.size() >= 4);
        }
    }

    @Test
    void maxCount_isAvailable_andMoreIsRejected() {
        int max = HeirGenerator.totalCombinations();
        assertEquals(6, max);
        assertEquals(max, generator.generate(new GameRandom(1), max).size());
        assertThrows(IllegalArgumentException.class, () -> generator.generate(new GameRandom(1), max + 1));
        assertThrows(IllegalArgumentException.class, () -> generator.generate(new GameRandom(1), 0));
    }

    @Test
    void heir_withForeignAbility_isRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Heir("X", HeroClass.WARRIOR, Ability.FIREBALL));
    }
}
