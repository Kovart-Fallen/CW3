package com.heirs.core.meta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class HeirTraitTest {

    @Test
    void myopia_reducesVisionAndRaisesGold() {
        assertThat(HeirTrait.MYOPIA.visionRadius(8)).isEqualTo(6);
        assertThat(HeirTrait.MYOPIA.applyGold(5)).isEqualTo(6);
        assertThat(HeirTrait.MYOPIA.applyGold(10)).isEqualTo(13);
    }

    @Test
    void nightVision_increasesVision_andGreedRaisesGold() {
        assertThat(HeirTrait.NIGHT_VISION.visionRadius(8)).isEqualTo(10);
        assertThat(HeirTrait.NIGHT_VISION.applyGold(5)).isEqualTo(5);
        assertThat(HeirTrait.GREED.applyGold(10)).isEqualTo(15);
        assertThat(HeirTrait.NONE.visionRadius(8)).isEqualTo(8);
        assertThat(HeirTrait.NONE.applyGold(5)).isEqualTo(5);
    }

    @Test
    void visionRadius_neverDropsBelowOne_andGoldRejectsNegative() {
        assertThat(HeirTrait.MYOPIA.visionRadius(1)).isEqualTo(1);
        assertThatThrownBy(() -> HeirTrait.MYOPIA.applyGold(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void heirWithTrait_isValid_andDefaultIsNone() {
        Heir plain = new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH);
        Heir myopic = new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH, HeirTrait.MYOPIA);

        assertThat(plain.trait()).isEqualTo(HeirTrait.NONE);
        assertThat(myopic.trait()).isEqualTo(HeirTrait.MYOPIA);
        assertThatThrownBy(() -> new Heir(
                        "Эрик", HeroClass.WARRIOR, Ability.FIREBALL, HeirTrait.MYOPIA))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
