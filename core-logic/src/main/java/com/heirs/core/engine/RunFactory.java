package com.heirs.core.engine;

import com.heirs.core.dungeon.DungeonGenerator;
import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.DungeonParams;
import com.heirs.core.dungeon.EnemySpawner;
import com.heirs.core.dungeon.GoldPlacer;
import com.heirs.core.dungeon.ItemPlacer;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.item.FloorItem;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Создаёт забег и загружает этажи (ТЗ, FR-DNG-04). Seed этажа выводится только из seed забега
 * и глубины: {@code GameRandom.derive(runSeed, "floor", depth)}. В качестве long-seed
 * используется состояние этого производного генератора; отдельный поток
 * {@code derive(runSeed, "turn", depth)} отдаётся игровому ГСЧ состояния.
 *
 * <p>После генерации этаж населяется врагами и золотом (этап 4). Поток размещения выводится
 * из seed этажа: {@code GameRandom.derive(level.seed(), "spawn", depth)}, поэтому состав
 * этажа полностью воспроизводим и входит в {@link RunState#stateHash()}.
 */
public final class RunFactory implements FloorTransition {

    private final DungeonGenerator generator;

    public RunFactory() {
        this(new DungeonGenerator());
    }

    public RunFactory(DungeonGenerator generator) {
        this.generator = Objects.requireNonNull(generator, "generator");
    }

    /** Фабрика с шаблонами комнат из Tiled (этап 13) и заданной вероятностью замены. */
    public static RunFactory withRoomTemplates(double templateChance) {
        return new RunFactory(
                DungeonGenerator.withBundledTemplates(templateChance, true));
    }

    /** Фабрика с шаблонами и вероятностью по умолчанию ({@value DungeonGenerator#DEFAULT_TEMPLATE_CHANCE}). */
    public static RunFactory withRoomTemplates() {
        return withRoomTemplates(DungeonGenerator.DEFAULT_TEMPLATE_CHANCE);
    }

    /**
     * Seed этажа. {@link GameRandom#derive(long, String, long)} возвращает генератор; его
     * начальное состояние и есть детерминированный seed, из которого генерируется сетка.
     */
    public static long floorSeed(long runSeed, int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + depth);
        }
        return GameRandom.derive(runSeed, "floor", depth).state();
    }

    /** Создаёт новый забег на глубине 1 без мета-улучшений. */
    public RunState startRun(long runSeed, Heir heir) {
        return startRun(runSeed, heir, new MetaProgress(runSeed));
    }

    /**
     * Создаёт новый забег на глубине 1 с героем в стартовой клетке. Улучшения мета-прогресса
     * добавляются к характеристикам класса (ТЗ, раздел 6.5).
     */
    public RunState startRun(long runSeed, Heir heir, MetaProgress meta) {
        Objects.requireNonNull(heir, "heir");
        Objects.requireNonNull(meta, "meta");
        int depth = 1;
        DungeonLevel level = generateFloor(runSeed, depth);
        Population population = populate(level, depth);
        Hero hero = Hero.fromMeta(heir, level.start(), meta);
        RunState state = new RunState(
                level,
                hero,
                population.enemies(),
                population.gold(),
                runSeed,
                depth,
                turnRandom(runSeed, depth),
                0L,
                0,
                0,
                false);
        state.addFloorItems(population.items());
        Invariants.check(state);
        return state;
    }

    /**
     * Загружает следующий этаж. Глубина обязана увеличиваться ровно на 1: спуск выполняет
     * {@link TurnProcessor#apply} по команде {@link Command.Descend}.
     */
    @Override
    public void enterFloor(RunState state, int newDepth) {
        Objects.requireNonNull(state, "state");
        if (newDepth < 1) {
            throw new IllegalArgumentException("depth must be >= 1: " + newDepth);
        }
        if (newDepth != state.depth() + 1) {
            throw new IllegalArgumentException(
                    "next depth must be " + (state.depth() + 1) + ", got " + newDepth);
        }
        DungeonLevel level = generateFloor(state.runSeed(), newDepth);
        Population population = populate(level, newDepth);
        state.replaceFloor(
                level,
                newDepth,
                turnRandom(state.runSeed(), newDepth),
                population.enemies(),
                population.gold(),
                population.items());
        Invariants.check(state);
    }

    private DungeonLevel generateFloor(long runSeed, int depth) {
        DungeonParams params = EnemySpawner.isBossFloor(depth)
                ? DungeonParams.bossFloorForDepth(depth)
                : DungeonParams.forDepth(depth);
        return generator.generate(floorSeed(runSeed, depth), params);
    }

    private static Population populate(DungeonLevel level, int depth) {
        GameRandom random = GameRandom.derive(level.seed(), "spawn", depth);
        List<Enemy> enemies = new ArrayList<>(EnemySpawner.spawn(level, depth, random));
        if (EnemySpawner.isBossFloor(depth)) {
            enemies.add(EnemySpawner.spawnBoss(level, depth, enemies.size() + 1));
        }
        List<GoldPile> gold = GoldPlacer.place(level, depth, random, enemies);
        List<FloorItem> items = ItemPlacer.place(level, depth, random, enemies, gold);
        return new Population(enemies, gold, items);
    }

    private static GameRandom turnRandom(long runSeed, int depth) {
        return GameRandom.derive(runSeed, "turn", depth);
    }

    private record Population(List<Enemy> enemies, List<GoldPile> gold, List<FloorItem> items) {
    }
}
