package com.heirs.core.session;

import com.heirs.core.engine.Command;
import com.heirs.core.engine.RunFactory;
import com.heirs.core.engine.RunState;
import com.heirs.core.engine.TurnProcessor;
import com.heirs.core.engine.TurnResult;
import com.heirs.core.flow.GameFlow;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirGenerator;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.rng.GameRandom;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Полный мета-цикл без libGDX: автомат {@link GameFlow}, казна и улучшения {@link MetaProgress},
 * текущий забег {@link RunState} и выбор наследника. Экраны только вызывают методы сессии и
 * переключают сцену; бизнес-правил в слое game нет.
 *
 * <p>Переходы в DUNGEON, RUN_SUMMARY и HEIR_SELECT выполняются только действиями сессии
 * ({@link #startRun()}, {@link #finishRun()}, {@link #openHeirSelection()}); слой game
 * вызывает {@link #transition(GamePhase)} для остальных переходов. Пропустить выбор наследника
 * нельзя: из HEIR_SELECT нет выхода, кроме {@link #chooseHeir(int)}.
 */
public final class GameSession {

    private final MetaProgress meta;
    private final BalanceConfig balance;
    private final RunStarter starter;
    private final HeirGenerator heirGenerator;
    private final RunFactory runFactory;
    private final GameFlow flow = new GameFlow();

    private RunState run;
    private TurnProcessor processor;
    private RunSummary summary;
    private List<Heir> offers = List.of();

    public GameSession(MetaProgress meta, BalanceConfig balance) {
        this(meta, balance, new RunFactory());
    }

    /** Сессия с внедрённой фабрикой этажей (например, с шаблонами Tiled). */
    public GameSession(MetaProgress meta, BalanceConfig balance, RunFactory runFactory) {
        this(meta, balance, runFactory, runFactory::startRun, new HeirGenerator());
    }

    /** Конструктор с внедрением источника забега и генератора наследников (тесты, сохранения). */
    public GameSession(
            MetaProgress meta,
            BalanceConfig balance,
            RunStarter starter,
            HeirGenerator heirGenerator) {
        this(meta, balance, new RunFactory(), starter, heirGenerator);
    }

    private GameSession(
            MetaProgress meta,
            BalanceConfig balance,
            RunFactory runFactory,
            RunStarter starter,
            HeirGenerator heirGenerator) {
        this.meta = Objects.requireNonNull(meta, "meta");
        this.balance = Objects.requireNonNull(balance, "balance");
        this.runFactory = Objects.requireNonNull(runFactory, "runFactory");
        this.starter = Objects.requireNonNull(starter, "starter");
        this.heirGenerator = Objects.requireNonNull(heirGenerator, "heirGenerator");
    }

    public MetaProgress meta() {
        return meta;
    }

    public BalanceConfig balance() {
        return balance;
    }

    /** Фабрика этажей, используемая сессией (нужна realtime-слою для спуска). */
    public RunFactory runFactory() {
        return runFactory;
    }

    public GamePhase phase() {
        return flow.current();
    }

    public Optional<RunState> run() {
        return Optional.ofNullable(run);
    }

    public Optional<RunSummary> lastSummary() {
        return Optional.ofNullable(summary);
    }

    /** Предложение наследников текущего поколения; пусто вне HEIR_SELECT. */
    public List<Heir> heirOffers() {
        return offers;
    }

    /**
     * Переходы, не входящие в жизненный цикл забега (меню, хаб, интерьер, диалог). Вход в забег, итоги
     * и выбор наследника выполняются только методами сессии.
     */
    public void transition(GamePhase target) {
        Objects.requireNonNull(target, "target");
        if (target == GamePhase.DUNGEON
                || target == GamePhase.RUN_SUMMARY
                || target == GamePhase.HEIR_SELECT) {
            throw new IllegalStateException(
                    "phase " + target + " is entered only through GameSession actions");
        }
        if (target == GamePhase.HUB && flow.current() == GamePhase.HEIR_SELECT) {
            throw new IllegalStateException("heir selection cannot be skipped");
        }
        flow.transition(target);
    }

    /**
     * Начинает забег из хаба. Seed выводится из (masterSeed, generation), поэтому одинаковые
     * мета-данные дают одинаковый забег; улучшения применяются к стартовым характеристикам.
     */
    public RunState startRun() {
        requirePhase(GamePhase.HUB);
        Heir heir = meta.heir();
        if (heir == null) {
            throw new IllegalStateException("heir must be chosen before starting a run");
        }
        long runSeed = GameRandom.derive(meta.masterSeed(), "run", meta.generation()).nextLong();
        run = starter.start(runSeed, heir, meta);
        processor = new TurnProcessor(runFactory, balance);
        summary = null;
        offers = List.of();
        flow.transition(GamePhase.DUNGEON);
        return run;
    }

    /**
     * Применяет команду в текущем забеге. Смерть героя или завершённое состояние сразу
     * оформляет итоги и переводит сессию в RUN_SUMMARY.
     */
    public TurnResult turn(Command command) {
        requirePhase(GamePhase.DUNGEON);
        TurnResult result = processor.apply(run, command);
        if (run.isFinished()) {
            finishRun();
        }
        return result;
    }

    /**
     * Завершает забег (поражение или выход): переводит золото в казну, фиксирует глубину и
     * создаёт {@link RunSummary}. Повторный вызов после перехода в RUN_SUMMARY ничего не
     * добавляет в казну и возвращает те же итоги.
     */
    public RunSummary finishRun() {
        if (flow.current() == GamePhase.RUN_SUMMARY && summary != null) {
            return summary;
        }
        requirePhase(GamePhase.DUNGEON);
        int before = meta.gold();
        meta.depositRunGold(run.gold(), balance);
        meta.recordDepth(run.depth());
        summary = new RunSummary(
                run.depth(),
                run.kills(),
                run.gold(),
                run.hero().totalXp(),
                meta.gold() - before,
                meta.gold());
        flow.transition(GamePhase.RUN_SUMMARY);
        return summary;
    }

    /** Генерирует предложение наследников и переводит в HEIR_SELECT. */
    public List<Heir> openHeirSelection() {
        requirePhase(GamePhase.RUN_SUMMARY);
        int count = meta.heirChoices(balance);
        GameRandom random = GameRandom.derive(meta.masterSeed(), "heirs", meta.generation());
        offers = List.copyOf(heirGenerator.generate(random, count));
        flow.transition(GamePhase.HEIR_SELECT);
        return offers;
    }

    /** Выбор обязателен: переводит в HUB и увеличивает поколение. */
    public Heir chooseHeir(int index) {
        requirePhase(GamePhase.HEIR_SELECT);
        if (index < 0 || index >= offers.size()) {
            throw new IllegalArgumentException("heir index out of range: " + index);
        }
        Heir chosen = offers.get(index);
        meta.setHeir(chosen);
        meta.advanceGeneration();
        offers = List.of();
        run = null;
        processor = null;
        flow.transition(GamePhase.HUB);
        return chosen;
    }

    private void requirePhase(GamePhase expected) {
        if (flow.current() != expected) {
            throw new IllegalStateException(
                    "expected phase " + expected + ", current " + flow.current());
        }
    }
}
