package com.heirs.core.engine;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.rng.GameRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Состояние текущего забега: этаж, герой, враги, золото, глубина, seed забега, генератор
 * случайных чисел и счётчик ходов (ТЗ, разделы 4.5 и 5.5).
 *
 * <p>Состояние изменяется только движком ({@link TurnProcessor}) и {@link RunFactory};
 * списки сущностей доступны снаружи только для чтения. Инварианты раздела 9.3 проверяет
 * {@link Invariants}; конструктор намеренно не навязывает их, чтобы тесты могли строить
 * заведомо некорректные состояния и проверять диагностику.
 */
public final class RunState {

    private final long runSeed;
    private final List<Enemy> enemies;
    private final List<GoldPile> goldPiles;

    private DungeonLevel level;
    private Hero hero;
    private GameRandom random;
    private int depth;
    private long turn;
    private int gold;
    private boolean finished;

    RunState(
            DungeonLevel level,
            Hero hero,
            List<Enemy> enemies,
            List<GoldPile> goldPiles,
            long runSeed,
            int depth,
            GameRandom random,
            long turn,
            int gold,
            boolean finished) {
        this.level = Objects.requireNonNull(level, "level");
        this.hero = Objects.requireNonNull(hero, "hero");
        this.enemies = new ArrayList<>(Objects.requireNonNull(enemies, "enemies"));
        this.goldPiles = new ArrayList<>(Objects.requireNonNull(goldPiles, "goldPiles"));
        this.runSeed = runSeed;
        this.depth = depth;
        this.random = Objects.requireNonNull(random, "random");
        this.turn = turn;
        this.gold = gold;
        this.finished = finished;
    }

    public long runSeed() {
        return runSeed;
    }

    public DungeonLevel level() {
        return level;
    }

    public Grid grid() {
        return level.grid();
    }

    /** Seed текущего этажа (результат {@code GameRandom.derive(runSeed, "floor", depth)}). */
    public long floorSeed() {
        return level.seed();
    }

    public int depth() {
        return depth;
    }

    public Hero hero() {
        return hero;
    }

    /** Неизменяемый вид списка врагов; порядок хранения не является порядком ходов. */
    public List<Enemy> enemies() {
        return Collections.unmodifiableList(enemies);
    }

    /** Неизменяемый вид списка кучек золота. */
    public List<GoldPile> goldPiles() {
        return Collections.unmodifiableList(goldPiles);
    }

    public GameRandom random() {
        return random;
    }

    /** Номер завершённых ходов (ходов игрока, которые были засчитаны). */
    public long turn() {
        return turn;
    }

    /** Золото, подобранное в текущем забеге. */
    public int gold() {
        return gold;
    }

    /** Забег завершён: герой погиб или игра явно остановлена. */
    public boolean isFinished() {
        return finished || !hero.isAlive();
    }

    /** Живой враг на клетке, если он есть. */
    public Optional<Enemy> enemyAt(Point position) {
        Objects.requireNonNull(position, "position");
        return enemies.stream()
                .filter(Enemy::isAlive)
                .filter(e -> e.position().equals(position))
                .findFirst();
    }

    /** Кучка золота на клетке, если она есть. */
    public Optional<GoldPile> goldAt(Point position) {
        Objects.requireNonNull(position, "position");
        return goldPiles.stream().filter(g -> g.position().equals(position)).findFirst();
    }

    void removeEnemy(Enemy enemy) {
        enemies.remove(enemy);
    }

    void removeGoldPile(GoldPile pile) {
        goldPiles.remove(pile);
    }

    void addGold(int amount) {
        gold += amount;
    }

    void incrementTurn() {
        turn++;
    }

    void markFinished() {
        finished = true;
    }

    /**
     * Заменяет этаж при спуске: новые сетка, глубина, сущности и поток ГСЧ; герой переносится
     * на старт нового этажа. Золото забега, счётчик ходов и характеристики героя сохраняются.
     */
    void replaceFloor(
            DungeonLevel newLevel,
            int newDepth,
            GameRandom newRandom,
            List<Enemy> newEnemies,
            List<GoldPile> newGoldPiles) {
        this.level = Objects.requireNonNull(newLevel, "newLevel");
        this.depth = newDepth;
        this.random = Objects.requireNonNull(newRandom, "newRandom");
        this.enemies.clear();
        this.enemies.addAll(Objects.requireNonNull(newEnemies, "newEnemies"));
        this.goldPiles.clear();
        this.goldPiles.addAll(Objects.requireNonNull(newGoldPiles, "newGoldPiles"));
        hero.moveTo(newLevel.start());
    }
}
