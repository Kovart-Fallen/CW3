package com.heirs.core.engine;

import com.heirs.core.dungeon.DungeonLevel;
import com.heirs.core.dungeon.Grid;
import com.heirs.core.dungeon.Point;
import com.heirs.core.dungeon.Room;
import com.heirs.core.dungeon.Tile;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.rng.GameRandom;
import java.util.List;

/** Маленький детерминированный этаж для тестов движка (без генератора и графики). */
final class TestStates {

    static final int WIDTH = 10;
    static final int HEIGHT = 8;
    static final Point START = new Point(1, 1);
    static final Point STAIRS = new Point(8, 6);
    static final Heir HEIR = new Heir("Тест", HeroClass.WARRIOR, Ability.DASH);
    static final long RUN_SEED = 42L;

    /** Бой без ГСЧ: удобно проверять точные значения урона и порядок событий. */
    static final BalanceConfig FIXED_COMBAT = new BalanceConfig(1.0, 3, 0.0, 2, 0);

    private TestStates() {
    }

    static DungeonLevel level(long seed) {
        return level(seed, START, STAIRS);
    }

    static DungeonLevel level(long seed, Point start, Point stairs) {
        Grid grid = new Grid(WIDTH, HEIGHT);
        for (int y = 1; y < HEIGHT - 1; y++) {
            for (int x = 1; x < WIDTH - 1; x++) {
                grid.set(x, y, Tile.FLOOR);
            }
        }
        grid.set(stairs, Tile.STAIRS_DOWN);
        return new DungeonLevel(seed, grid, List.of(new Room(1, 1, WIDTH - 2, HEIGHT - 2)), start, stairs);
    }

    static Hero warrior(Point position) {
        return new Hero(HEIR, position);
    }

    static Hero hero(Point position, int maxHp, int hp, int atk, int def) {
        return new Hero(
                "Тест", HeroClass.WARRIOR, Ability.DASH, position, maxHp, hp, atk, def, 1, 0, 0);
    }

    static TurnProcessor processor() {
        return processor((state, depth) -> {
            throw new AssertionError("unexpected descend to depth " + depth);
        });
    }

    static TurnProcessor processor(FloorTransition transition) {
        return processor(transition, FIXED_COMBAT);
    }

    static TurnProcessor processor(FloorTransition transition, BalanceConfig balance) {
        return new TurnProcessor(transition, balance);
    }

    static RunState state() {
        return state(level(100), warrior(START), List.of(), List.of());
    }

    static RunState state(
            DungeonLevel level, Hero hero, List<Enemy> enemies, List<GoldPile> goldPiles) {
        return new RunState(
                level, hero, enemies, goldPiles, RUN_SEED, 1, new GameRandom(RUN_SEED), 0, 0, 0, false);
    }

    static RunState state(
            DungeonLevel level,
            Hero hero,
            List<Enemy> enemies,
            List<GoldPile> goldPiles,
            long turn,
            int gold,
            boolean finished) {
        return new RunState(
                level,
                hero,
                enemies,
                goldPiles,
                RUN_SEED,
                1,
                new GameRandom(RUN_SEED),
                turn,
                gold,
                0,
                finished);
    }
}
