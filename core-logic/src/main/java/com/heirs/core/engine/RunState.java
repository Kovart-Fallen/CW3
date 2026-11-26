package com.heirs.core.engine;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.fov.FovState;
import com.heirs.core.item.FloorItem;
import com.heirs.core.item.Inventory;
import com.heirs.core.item.ItemType;
import com.heirs.core.rng.GameRandom;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
    private final List<FloorItem> floorItems = new ArrayList<>();
    private final Inventory inventory = new Inventory();
    private final FovState fov = new FovState();

    private DungeonLevel level;
    private Hero hero;
    private GameRandom random;
    private int depth;
    private long turn;
    private int gold;
    private int kills;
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
            int kills,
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
        this.kills = kills;
        this.finished = finished;
        updateFov();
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

    /** Предметы на текущем этаже. */
    public List<FloorItem> floorItems() {
        return Collections.unmodifiableList(floorItems);
    }

    public Inventory inventory() {
        return inventory;
    }

    /** Туман войны текущего этажа (видимые и когда-либо исследованные клетки). */
    public FovState fov() {
        return fov;
    }

    /** Пересчитать обзор по позиции героя и его черте. */
    void updateFov() {
        fov.update(grid(), hero.position(), hero.trait().visionRadius(8));
    }

    public Optional<FloorItem> itemAt(Point position) {
        Objects.requireNonNull(position, "position");
        return floorItems.stream().filter(item -> item.position().equals(position)).findFirst();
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

    /** Число убитых врагов за забег (для итогов, FR-HRS-01). */
    public int kills() {
        return kills;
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

    void addFloorItems(List<FloorItem> items) {
        floorItems.addAll(Objects.requireNonNull(items, "items"));
    }

    void removeFloorItem(FloorItem item) {
        floorItems.remove(item);
    }

    void addGold(int amount) {
        gold += amount;
    }

    void recordKill() {
        kills++;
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
        replaceFloor(newLevel, newDepth, newRandom, newEnemies, newGoldPiles, List.of());
    }

    void replaceFloor(
            DungeonLevel newLevel,
            int newDepth,
            GameRandom newRandom,
            List<Enemy> newEnemies,
            List<GoldPile> newGoldPiles,
            List<FloorItem> newFloorItems) {
        this.level = Objects.requireNonNull(newLevel, "newLevel");
        this.depth = newDepth;
        this.random = Objects.requireNonNull(newRandom, "newRandom");
        this.enemies.clear();
        this.enemies.addAll(Objects.requireNonNull(newEnemies, "newEnemies"));
        this.goldPiles.clear();
        this.goldPiles.addAll(Objects.requireNonNull(newGoldPiles, "newGoldPiles"));
        this.floorItems.clear();
        this.floorItems.addAll(Objects.requireNonNull(newFloorItems, "newFloorItems"));
        hero.moveTo(newLevel.start());
        fov.reset();
        updateFov();
    }

    /**
     * Хэш состояния по алгоритму FNV-1a 64 бита (ТЗ, этап 2) от канонического строкового
     * представления. Одинаковые seed и команды обязаны давать одинаковый хэш, а любое
     * значимое изменение состояния — другой (с точностью до коллизии 64 бит).
     */
    public long stateHash() {
        byte[] bytes = canonicalForm().getBytes(StandardCharsets.UTF_8);
        long hash = 0xcbf29ce484222325L;
        for (byte b : bytes) {
            hash ^= b & 0xFFL;
            hash *= 0x100000001b3L;
        }
        return hash;
    }

    /** Хэш в виде 16 шестнадцатеричных цифр — формат replay-файлов (ТЗ, 7.4). */
    public String stateHashHex() {
        String hex = Long.toHexString(stateHash());
        return "0".repeat(Math.max(0, 16 - hex.length())) + hex;
    }

    /**
     * Каноническое представление состояния: фиксированный порядок полей, сортировка сущностей
     * по id/координатам и length-prefix для строк. Не зависит от порядка списков и локали.
     */
    public String canonicalForm() {
        StringBuilder sb = new StringBuilder(4096);
        append(sb, "format", "heirs-run-v1");
        append(sb, "runSeed", runSeed);
        append(sb, "depth", depth);
        append(sb, "floorSeed", level.seed());
        append(sb, "turn", turn);
        append(sb, "gold", gold);
        append(sb, "kills", kills);
        append(sb, "finished", finished);
        append(sb, "randomState", random.state());

        append(sb, "gridWidth", level.grid().width());
        append(sb, "gridHeight", level.grid().height());
        sb.append("grid=");
        for (int y = 0; y < level.grid().height(); y++) {
            for (int x = 0; x < level.grid().width(); x++) {
                sb.append(tileCode(level.grid().get(x, y)));
            }
            sb.append('/');
        }
        sb.append('\n');

        append(sb, "hero.name", hero.name());
        append(sb, "hero.class", hero.heroClass().name());
        append(sb, "hero.ability", hero.ability().name());
        append(sb, "hero.trait", hero.trait().name());
        append(sb, "hero.x", hero.position().x());
        append(sb, "hero.y", hero.position().y());
        append(sb, "hero.hp", hero.hp());
        append(sb, "hero.maxHp", hero.maxHp());
        append(sb, "hero.atk", hero.atk());
        append(sb, "hero.def", hero.def());
        append(sb, "hero.level", hero.level());
        append(sb, "hero.xp", hero.xp());
        append(sb, "hero.cooldown", hero.abilityCooldown());
        append(sb, "hero.shieldAbsorb", hero.shieldAbsorb());
        append(sb, "hero.shieldTurns", hero.shieldTurns());

        List<Enemy> sortedEnemies = enemies.stream()
                .sorted(Comparator.comparingInt(Enemy::id)
                        .thenComparingInt(e -> e.position().y())
                        .thenComparingInt(e -> e.position().x()))
                .toList();
        append(sb, "enemyCount", sortedEnemies.size());
        for (Enemy enemy : sortedEnemies) {
            append(sb, "enemy.id", enemy.id());
            append(sb, "enemy.type", enemy.type().name());
            if (enemy.isBoss()) {
                append(sb, "enemy.boss", enemy.bossType().name());
            }
            append(sb, "enemy.x", enemy.position().x());
            append(sb, "enemy.y", enemy.position().y());
            append(sb, "enemy.hp", enemy.hp());
            append(sb, "enemy.maxHp", enemy.maxHp());
            append(sb, "enemy.atk", enemy.atk());
            append(sb, "enemy.def", enemy.def());
        }

        List<GoldPile> sortedGold = goldPiles.stream()
                .sorted(Comparator.comparingInt((GoldPile g) -> g.position().y())
                        .thenComparingInt(g -> g.position().x())
                        .thenComparingInt(GoldPile::amount))
                .toList();
        append(sb, "goldCount", sortedGold.size());
        for (GoldPile pile : sortedGold) {
            append(sb, "gold.x", pile.position().x());
            append(sb, "gold.y", pile.position().y());
            append(sb, "gold.amount", pile.amount());
        }

        append(sb, "itemCount", floorItems.size());
        for (FloorItem item : floorItems.stream()
                .sorted(Comparator.comparingInt((FloorItem i) -> i.position().y())
                        .thenComparingInt(i -> i.position().x())
                        .thenComparing(i -> i.item().name()))
                .toList()) {
            append(sb, "item.x", item.position().x());
            append(sb, "item.y", item.position().y());
            append(sb, "item.type", item.item().name());
        }
        append(sb, "inventoryCount", inventory.size());
        for (ItemType item : inventory.items()) {
            append(sb, "inventory.item", item.name());
        }
        return sb.toString();
    }

    private static char tileCode(Tile tile) {
        return switch (tile) {
            case WALL -> 'W';
            case FLOOR -> 'F';
            case STAIRS_DOWN -> 'S';
        };
    }

    private static void append(StringBuilder sb, String tag, long value) {
        sb.append(tag).append('=').append(value).append('\n');
    }

    private static void append(StringBuilder sb, String tag, boolean value) {
        sb.append(tag).append('=').append(value).append('\n');
    }

    private static void append(StringBuilder sb, String tag, String value) {
        sb.append(tag).append('=').append(value.length()).append(':').append(value).append('\n');
    }
}
