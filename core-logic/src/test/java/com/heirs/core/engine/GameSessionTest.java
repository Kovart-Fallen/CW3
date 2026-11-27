package com.heirs.core.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.EnemyType;
import com.heirs.core.entity.Hero;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirGenerator;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import com.heirs.core.session.GameSession;
import com.heirs.core.session.RunSummary;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class GameSessionTest {

    private static final Heir FOUNDER = new Heir("Основатель", HeroClass.WARRIOR, Ability.DASH);

    private static MetaProgress meta(long seed) {
        MetaProgress meta = new MetaProgress(seed);
        meta.setHeir(FOUNDER);
        return meta;
    }

    private static GameSession session(MetaProgress meta) {
        return new GameSession(meta, BalanceConfig.defaults());
    }

    private static GameSession session(MetaProgress meta, RunState run) {
        return new GameSession(
                meta,
                BalanceConfig.defaults(),
                (seed, heir, progress) -> run,
                new HeirGenerator());
    }

    private static GameSession session(MetaProgress meta, BalanceConfig balance, RunState run) {
        return new GameSession(
                meta, balance, (seed, heir, progress) -> run, new HeirGenerator());
    }

    @Test
    void exposesMetaAndBalance() {
        MetaProgress meta = meta(1L);
        BalanceConfig balance = BalanceConfig.defaults();
        GameSession session = new GameSession(meta, balance);

        assertThat(session.meta()).isSameAs(meta);
        assertThat(session.balance()).isSameAs(balance);
    }

    @Test
    void startsInMainMenu_andRunRequiresHub() {
        GameSession session = session(meta(1L));

        assertThat(session.phase()).isEqualTo(GamePhase.MAIN_MENU);
        assertThat(session.run()).isEmpty();
        assertThatThrownBy(session::startRun).isInstanceOf(IllegalStateException.class);

        session.transition(GamePhase.HUB);
        RunState run = session.startRun();

        assertThat(session.phase()).isEqualTo(GamePhase.DUNGEON);
        assertThat(session.run()).contains(run);
    }

    @Test
    void shopInterior_isTransientHubPhase() {
        GameSession session = session(meta(1L));

        session.transition(GamePhase.HUB);
        session.transition(GamePhase.INTERIOR);

        assertThat(session.phase()).isEqualTo(GamePhase.INTERIOR);
        assertThat(session.run()).isEmpty();
        assertThatThrownBy(session::startRun).isInstanceOf(IllegalStateException.class);

        session.transition(GamePhase.HUB);
        assertThat(session.phase()).isEqualTo(GamePhase.HUB);
    }

    @Test
    void injectedRunFactory_isUsedForNewRunAndDescent() {
        RunFactory templated = RunFactory.withRoomTemplates(1.0);
        GameSession session = new GameSession(
                meta(5L), BalanceConfig.defaults(), templated);

        session.transition(GamePhase.HUB);
        RunState run = session.startRun();

        assertThat(session.runFactory()).isSameAs(templated);
        assertThat(run.level().templateRooms()).isNotEmpty();
    }

    @Test
    void startRun_isDeterministicFromMasterSeedAndGeneration() {
        GameSession first = session(meta(77L));
        first.transition(GamePhase.HUB);
        RunState firstRun = first.startRun();

        GameSession second = session(meta(77L));
        second.transition(GamePhase.HUB);
        RunState secondRun = second.startRun();

        assertThat(secondRun.runSeed()).isEqualTo(firstRun.runSeed());
        assertThat(secondRun.stateHash()).isEqualTo(firstRun.stateHash());
    }

    @Test
    void startRun_withoutHeir_isRejected() {
        MetaProgress meta = new MetaProgress(1L);
        GameSession session = session(meta);
        session.transition(GamePhase.HUB);

        assertThatThrownBy(session::startRun).isInstanceOf(IllegalStateException.class);
        assertThat(session.phase()).isEqualTo(GamePhase.HUB);
    }

    @Test
    void turnOutsideDungeon_isRejected() {
        GameSession session = session(meta(1L));

        assertThatThrownBy(() -> session.turn(new Command.Wait()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void businessPhasesCannotBeEnteredDirectly() {
        GameSession session = session(meta(1L));

        assertThatThrownBy(() -> session.transition(GamePhase.DUNGEON))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(session::finishRun).isInstanceOf(IllegalStateException.class);

        session.transition(GamePhase.HUB);
        assertThatThrownBy(session::openHeirSelection)
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(session::finishRun).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void finishRun_depositsGoldOnce_andBuildsSummary() {
        RunState run = TestStates.state();
        run.addGold(40);
        run.recordKill();
        run.recordKill();
        run.hero().gainXp(10);
        MetaProgress meta = meta(5L);
        GameSession session = session(meta, run);
        session.transition(GamePhase.HUB);
        session.startRun();

        RunSummary summary = session.finishRun();

        assertThat(summary.depth()).isEqualTo(1);
        assertThat(summary.kills()).isEqualTo(2);
        assertThat(summary.gold()).isEqualTo(40);
        assertThat(summary.xp()).isEqualTo(10);
        assertThat(summary.inheritedGold()).isEqualTo(40);
        assertThat(summary.treasury()).isEqualTo(40);
        assertThat(meta.gold()).isEqualTo(40);
        assertThat(meta.bestDepth()).isEqualTo(1);
        assertThat(session.phase()).isEqualTo(GamePhase.RUN_SUMMARY);

        RunSummary repeated = session.finishRun();
        assertThat(repeated).isEqualTo(summary);
        assertThat(meta.gold()).isEqualTo(40);
    }

    @Test
    void finishRun_inheritsOnlyNewGold_whenTreasuryAlreadyHasGold() {
        RunState run = TestStates.state();
        run.addGold(40);
        MetaProgress meta = meta(6L);
        meta.depositRunGold(100, BalanceConfig.defaults());
        GameSession session = session(meta, run);
        session.transition(GamePhase.HUB);
        session.startRun();

        RunSummary summary = session.finishRun();

        assertThat(summary.gold()).isEqualTo(40);
        assertThat(summary.inheritedGold()).isEqualTo(40);
        assertThat(summary.treasury()).isEqualTo(140);
        assertThat(meta.gold()).isEqualTo(140);
    }

    @Test
    void finishRun_appliesInheritanceRateWithFloor() {
        RunState run = TestStates.state();
        run.addGold(5);
        MetaProgress meta = meta(6L);
        BalanceConfig half = new BalanceConfig(0.5, 3);
        GameSession session = session(meta, half, run);
        session.transition(GamePhase.HUB);
        session.startRun();

        RunSummary summary = session.finishRun();

        assertThat(summary.gold()).isEqualTo(5);
        assertThat(summary.inheritedGold()).isEqualTo(2);
        assertThat(summary.treasury()).isEqualTo(2);
        assertThat(meta.gold()).isEqualTo(2);
    }

    @Test
    void deathImmediatelyBuildsSummary_andHeirMustBeChosenBeforeHub() {
        Hero hero = TestStates.hero(new Point(2, 2), 30, 1, 5, 2);
        Enemy killer = new Enemy(1, EnemyType.RAT, new Point(3, 2), 6, 6, 99, 0);
        RunState run = TestStates.state(
                TestStates.level(1, new Point(2, 2), TestStates.STAIRS),
                hero,
                List.of(killer),
                List.of(),
                0,
                12,
                false);
        MetaProgress meta = meta(8L);
        GameSession session = session(meta, run);
        session.transition(GamePhase.HUB);
        session.startRun();

        TurnResult deathTurn = session.turn(new Command.Wait());

        assertThat(deathTurn.turnConsumed()).isTrue();
        assertThat(deathTurn.events()).anyMatch(GameEvent.PlayerDied.class::isInstance);
        assertThat(hero.isAlive()).isFalse();
        assertThat(session.phase()).isEqualTo(GamePhase.RUN_SUMMARY);
        assertThat(session.lastSummary()).get().extracting(RunSummary::gold).isEqualTo(12);
        assertThat(meta.gold()).isEqualTo(12);

        assertThatThrownBy(() -> session.chooseHeir(0))
                .isInstanceOf(IllegalStateException.class);
        List<Heir> offers = session.openHeirSelection();
        assertThat(offers).hasSize(3);
        assertThat(session.heirOffers()).isEqualTo(offers);
        assertThat(session.phase()).isEqualTo(GamePhase.HEIR_SELECT);
        assertThatThrownBy(() -> session.chooseHeir(99))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> session.chooseHeir(-1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(session.phase()).isEqualTo(GamePhase.HEIR_SELECT);
        assertThatThrownBy(() -> session.transition(GamePhase.HUB))
                .isInstanceOf(IllegalStateException.class);

        Heir chosen = session.chooseHeir(0);
        assertThat(chosen).isEqualTo(offers.get(0));
        assertThat(meta.heir()).isEqualTo(chosen);
        assertThat(meta.generation()).isEqualTo(2);
        assertThat(session.phase()).isEqualTo(GamePhase.HUB);
        assertThat(session.heirOffers()).isEmpty();
        assertThatThrownBy(() -> session.chooseHeir(0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void heirOffers_areDeterministicForSeedAndGeneration_andGrowWithUpgrade() {
        MetaProgress firstMeta = meta(123L);
        MetaProgress secondMeta = meta(123L);
        GameSession first = session(firstMeta);
        GameSession second = session(secondMeta);
        first.transition(GamePhase.HUB);
        second.transition(GamePhase.HUB);
        first.startRun();
        second.startRun();
        first.finishRun();
        second.finishRun();

        assertThat(first.openHeirSelection()).isEqualTo(second.openHeirSelection());

        MetaProgress upgraded = meta(123L);
        upgraded.depositRunGold(150, BalanceConfig.defaults());
        upgraded.purchase(UpgradeType.HEIR_SLOTS);
        GameSession upgradedSession = session(upgraded);
        upgradedSession.transition(GamePhase.HUB);
        upgradedSession.startRun();
        upgradedSession.finishRun();

        assertThat(upgradedSession.openHeirSelection()).hasSize(4);
    }

    @Test
    void chosenHeirAndGeneration_areUsedByNextRun() {
        List<Long> seeds = new ArrayList<>();
        List<Heir> heirs = new ArrayList<>();
        MetaProgress meta = meta(42L);
        GameSession session = new GameSession(
                meta,
                BalanceConfig.defaults(),
                (seed, heir, progress) -> {
                    seeds.add(seed);
                    heirs.add(heir);
                    return TestStates.state();
                },
                new HeirGenerator());
        session.transition(GamePhase.HUB);
        session.startRun();
        session.finishRun();
        session.openHeirSelection();
        Heir chosen = session.chooseHeir(1);

        assertThat(meta.generation()).isEqualTo(2);
        session.startRun();

        assertThat(heirs).containsExactly(FOUNDER, chosen);
        assertThat(seeds).hasSize(2);
        assertThat(seeds.get(0)).isNotEqualTo(seeds.get(1));
    }

    @Test
    void purchasedUpgrades_surviveHeirCycle_andApplyToNextHero() {
        MetaProgress meta = meta(56L);
        meta.depositRunGold(10_000, BalanceConfig.defaults());
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.HP);
        GameSession session = session(meta);
        session.transition(GamePhase.HUB);
        session.startRun();
        session.finishRun();
        session.openHeirSelection();
        session.chooseHeir(0);

        RunState next = session.startRun();
        Heir chosen = meta.heir();

        assertThat(next.hero().atk()).isEqualTo(chosen.heroClass().baseAtk() + 1);
        assertThat(next.hero().maxHp()).isEqualTo(chosen.heroClass().baseHp() + 5);
    }

    @Test
    void purchasedUpgrades_applyToNextHeroThroughSession() {
        MetaProgress meta = meta(55L);
        meta.depositRunGold(10_000, BalanceConfig.defaults());
        meta.purchase(UpgradeType.ATK);
        meta.purchase(UpgradeType.HP);
        GameSession session = session(meta);
        session.transition(GamePhase.HUB);

        RunState run = session.startRun();

        assertThat(run.hero().atk()).isEqualTo(HeroClass.WARRIOR.baseAtk() + 1);
        assertThat(run.hero().maxHp()).isEqualTo(HeroClass.WARRIOR.baseHp() + 5);
        assertThat(run.hero().hp()).isEqualTo(run.hero().maxHp());
    }
}
