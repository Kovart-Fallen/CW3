package com.heirs.core.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class HeroTest {

    static Stream<Arguments> classes() {
        return Stream.of(
                Arguments.of(HeroClass.WARRIOR, Ability.DASH, 30, 5, 2),
                Arguments.of(HeroClass.ARCHER, Ability.ARROW_VOLLEY, 22, 6, 1),
                Arguments.of(HeroClass.MAGE, Ability.FIREBALL, 18, 7, 0));
    }

    @ParameterizedTest
    @MethodSource("classes")
    void heroFromHeir_hasClassBaseStats(
            HeroClass heroClass, Ability ability, int hp, int atk, int def) {
        Hero hero = new Hero(new Heir("Эрик", heroClass, ability), new Point(3, 4));

        assertThat(hero.id()).isZero();
        assertThat(hero.name()).isEqualTo("Эрик");
        assertThat(hero.heroClass()).isEqualTo(heroClass);
        assertThat(hero.ability()).isEqualTo(ability);
        assertThat(hero.trait()).isEqualTo(com.heirs.core.meta.HeirTrait.NONE);
        assertThat(hero.position()).isEqualTo(new Point(3, 4));
        assertThat(hero.maxHp()).isEqualTo(hp);
        assertThat(hero.hp()).isEqualTo(hp);
        assertThat(hero.atk()).isEqualTo(atk);
        assertThat(hero.def()).isEqualTo(def);
        assertThat(hero.level()).isEqualTo(1);
        assertThat(hero.xp()).isZero();
        assertThat(hero.abilityCooldown()).isZero();
        assertThat(hero.isAlive()).isTrue();
    }

    @Test
    void fromMeta_addsPurchasedUpgradesToClassBase() {
        MetaProgress meta = new MetaProgress(1L);
        meta.depositRunGold(10_000, BalanceConfig.defaults());
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.DEF);
        meta.purchase(UpgradeType.HP);
        meta.purchase(UpgradeType.HP);
        meta.purchase(UpgradeType.HP);

        Hero hero = Hero.fromMeta(
                new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(2, 3), meta);

        assertThat(hero.position()).isEqualTo(new Point(2, 3));
        assertThat(hero.maxHp()).isEqualTo(45);
        assertThat(hero.hp()).isEqualTo(45);
        assertThat(hero.atk()).isEqualTo(7);
        assertThat(hero.def()).isEqualTo(3);
        assertThat(hero.level()).isEqualTo(1);
        assertThat(hero.xp()).isZero();
    }

    @Test
    void fromMeta_copiesTraitFromHeir() {
        Hero hero = Hero.fromMeta(
                new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH, HeirTrait.MYOPIA),
                new Point(1, 1),
                new MetaProgress(1L));

        assertThat(hero.trait()).isEqualTo(HeirTrait.MYOPIA);
    }

    @Test
    void fromMeta_withoutUpgrades_equalsBaseHero() {
        Hero base = new Hero(new Heir("Эрик", HeroClass.ARCHER, Ability.DASH), new Point(1, 1));
        Hero upgraded = Hero.fromMeta(
                new Heir("Эрик", HeroClass.ARCHER, Ability.DASH),
                new Point(1, 1),
                new MetaProgress(1L));

        assertThat(upgraded.maxHp()).isEqualTo(base.maxHp());
        assertThat(upgraded.atk()).isEqualTo(base.atk());
        assertThat(upgraded.def()).isEqualTo(base.def());
        assertThat(upgraded.level()).isEqualTo(base.level());
    }

    @Test
    void fromMeta_andGainXp_combineMetaAndRunLevelBonuses() {
        MetaProgress meta = new MetaProgress(1L);
        meta.depositRunGold(10_000, BalanceConfig.defaults());
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.HP);

        Hero hero = Hero.fromMeta(
                new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1), meta);
        hero.gainXp(10);

        assertThat(hero.maxHp()).isEqualTo(40);
        assertThat(hero.hp()).isEqualTo(40);
        assertThat(hero.atk()).isEqualTo(7);
        assertThat(hero.def()).isEqualTo(3);
    }

    @Test
    void fromMeta_rejectsNullHeirOrMeta() {
        assertThatThrownBy(() -> Hero.fromMeta(
                        null, new Point(1, 1), new MetaProgress(1L)))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> Hero.fromMeta(
                        new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void damage_atExactHp_reachesZeroAndKills() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        hero.damage(29);
        assertThat(hero.hp()).isEqualTo(1);
        assertThat(hero.isAlive()).isTrue();

        hero.damage(1);
        assertThat(hero.hp()).isZero();
        assertThat(hero.isAlive()).isFalse();
    }

    @Test
    void damage_aboveHp_isClampedToZero() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        hero.damage(1000);

        assertThat(hero.hp()).isZero();
    }

    @Test
    void heal_neverExceedsMaxHp() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));
        hero.damage(10);

        hero.heal(9);
        assertThat(hero.hp()).isEqualTo(29);

        hero.heal(1000);
        assertThat(hero.hp()).isEqualTo(30);
    }

    @Test
    void negativeDamageOrHeal_isRejected() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThatThrownBy(() -> hero.damage(-1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> hero.heal(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void zeroDamageHealAndShieldHit_areAllowed() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.SHIELD), new Point(1, 1));

        hero.damage(0);
        hero.heal(0);
        assertThat(hero.hp()).isEqualTo(30);

        hero.activateShield();
        assertThat(hero.absorbWithShield(0)).isZero();
        assertThat(hero.shieldAbsorb()).isEqualTo(Hero.SHIELD_ABSORPTION);
    }

    @Test
    void constructorRejectsNonPositiveMaxHp() {
        assertThatThrownBy(() -> new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                0, 0, 5, 0, 1, 0, 0, HeirTrait.NONE))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("maxHp");
    }

    @Test
    void cooldown_startsAtN_andDecrementsOnlyToZero() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.SHIELD), new Point(1, 1));

        hero.startCooldown();
        assertThat(hero.abilityCooldown()).isEqualTo(Ability.SHIELD.cooldown());

        for (int i = 0; i < Ability.SHIELD.cooldown(); i++) {
            hero.tickCooldown();
        }
        assertThat(hero.abilityCooldown()).isZero();

        hero.tickCooldown();
        assertThat(hero.abilityCooldown()).isZero();
    }

    @Test
    void shield_startsWithTenAbsorptionForFiveTurns() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.SHIELD), new Point(1, 1));

        hero.activateShield();

        assertThat(hero.shieldAbsorb()).isEqualTo(10);
        assertThat(hero.shieldTurns()).isEqualTo(5);
    }

    @Test
    void shield_absorbsExactlyTen_andEndsWhenExhausted() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.SHIELD), new Point(1, 1));
        hero.activateShield();

        assertThat(hero.absorbWithShield(6)).isEqualTo(6);
        assertThat(hero.shieldAbsorb()).isEqualTo(4);
        assertThat(hero.shieldTurns()).isEqualTo(5);

        assertThat(hero.absorbWithShield(5)).isEqualTo(4);
        assertThat(hero.shieldAbsorb()).isZero();
        assertThat(hero.shieldTurns()).isZero();
        assertThat(hero.absorbWithShield(5)).isZero();
    }

    @Test
    void shield_expiresAfterFiveTicks_andIgnoresNegativeDamage() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.SHIELD), new Point(1, 1));
        hero.activateShield();

        for (int i = 0; i < Hero.SHIELD_TURNS; i++) {
            hero.tickShield();
        }

        assertThat(hero.shieldTurns()).isZero();
        assertThat(hero.shieldAbsorb()).isZero();
        assertThat(hero.absorbWithShield(1)).isZero();
        assertThatThrownBy(() -> hero.absorbWithShield(-1))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void xpToNext_isTenTimesLevel() {
        assertThat(Hero.xpToNext(1)).isEqualTo(10);
        assertThat(Hero.xpToNext(7)).isEqualTo(70);
        assertThatThrownBy(() -> Hero.xpToNext(0)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void gainXp_oneBelowThreshold_doesNotLevel() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(9)).isEmpty();
        assertThat(hero.level()).isEqualTo(1);
        assertThat(hero.xp()).isEqualTo(9);
        assertThat(hero.maxHp()).isEqualTo(30);
        assertThat(hero.atk()).isEqualTo(5);
        assertThat(hero.def()).isEqualTo(2);
    }

    @Test
    void gainXp_exactlyThreshold_levelsUp_andResetsXp() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(10)).containsExactly(2);
        assertThat(hero.level()).isEqualTo(2);
        assertThat(hero.xp()).isZero();
        assertThat(hero.maxHp()).isEqualTo(35);
        assertThat(hero.hp()).isEqualTo(35);
        assertThat(hero.atk()).isEqualTo(6);
        assertThat(hero.def()).isEqualTo(3);
    }

    @Test
    void gainXp_carriesExcessToNextLevel() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(25)).containsExactly(2);
        assertThat(hero.level()).isEqualTo(2);
        assertThat(hero.xp()).isEqualTo(15);
        assertThat(hero.totalXp()).isEqualTo(25);
    }

    @Test
    void totalXp_sumsPassedThresholdsAndRemainder() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.totalXp()).isZero();
        hero.gainXp(60);
        assertThat(hero.level()).isEqualTo(4);
        assertThat(hero.totalXp()).isEqualTo(60);
        hero.gainXp(5);
        assertThat(hero.totalXp()).isEqualTo(65);
    }

    @Test
    void gainXp_canRaiseSeveralLevelsAtOnce_withAllBonuses() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(60)).containsExactly(2, 3, 4);
        assertThat(hero.level()).isEqualTo(4);
        assertThat(hero.xp()).isZero();
        assertThat(hero.maxHp()).isEqualTo(45);
        assertThat(hero.hp()).isEqualTo(45);
        assertThat(hero.atk()).isEqualTo(8);
        assertThat(hero.def()).isEqualTo(4);
    }

    @Test
    void gainXp_oddLevel_doesNotAddDefence() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(30)).containsExactly(2, 3);
        assertThat(hero.def()).isEqualTo(3);
    }

    @Test
    void gainXp_healsFiveButNeverAboveMaxHp() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));
        hero.damage(10);

        hero.gainXp(10);
        assertThat(hero.maxHp()).isEqualTo(35);
        assertThat(hero.hp()).isEqualTo(25);

        hero.gainXp(20);
        assertThat(hero.maxHp()).isEqualTo(40);
        assertThat(hero.hp()).isEqualTo(30);
    }

    @Test
    void gainXp_zeroChangesNothing_andNegativeIsRejected() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        assertThat(hero.gainXp(0)).isEmpty();
        assertThat(hero.level()).isEqualTo(1);
        assertThat(hero.xp()).isZero();
        assertThatThrownBy(() -> hero.gainXp(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void moveTo_updatesPosition_andRejectsNull() {
        Hero hero = new Hero(new Heir("Эрик", HeroClass.WARRIOR, Ability.DASH), new Point(1, 1));

        hero.moveTo(new Point(2, 3));

        assertThat(hero.position()).isEqualTo(new Point(2, 3));
        assertThatThrownBy(() -> hero.moveTo(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void fullConstructor_rejectsInvalidStats() {
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                        10, 11, 5, 2, 1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                        10, -1, 5, 2, 1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                        10, 10, 5, 2, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                        10, 10, 5, 2, 1, -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.WARRIOR, Ability.DASH, new Point(1, 1),
                        10, 10, 5, 2, 1, 0, Ability.DASH.cooldown() + 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Hero(
                        "Эрик", HeroClass.MAGE, Ability.DASH, new Point(1, 1),
                        10, 10, 5, 2, 1, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everyClassHasExactlyTwoAbilities_andAllPairsAreDistinct() {
        Set<String> pairs = EnumSet.allOf(HeroClass.class).stream()
                .flatMap(c -> c.allowedAbilities().stream().map(a -> c + "/" + a))
                .collect(java.util.stream.Collectors.toSet());

        assertThat(pairs).hasSize(6);
        for (HeroClass heroClass : HeroClass.values()) {
            assertThat(heroClass.allowedAbilities()).hasSize(2);
        }
    }
}
