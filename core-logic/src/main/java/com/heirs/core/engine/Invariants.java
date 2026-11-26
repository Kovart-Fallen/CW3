package com.heirs.core.engine;

import com.heirs.core.dungeon.Point;
import com.heirs.core.entity.Enemy;
import com.heirs.core.entity.GoldPile;
import com.heirs.core.entity.Hero;
import com.heirs.core.entity.EnemyType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Инварианты состояния забега I1–I8 из ТЗ, раздел 9.3. Вызывается в тестах после каждой
 * команды (и в fuzz-тестах после каждого хода).
 *
 * <p>{@link #violations(RunState)} собирает все нарушения и удобен для диагностики;
 * {@link #check(RunState)} бросает {@link InvariantViolationException}, если есть хотя бы одно.
 */
public final class Invariants {

    private Invariants() {
    }

    /** Проверяет все инварианты и бросает исключение со списком нарушений. */
    public static void check(RunState state) {
        List<String> violations = violations(state);
        if (!violations.isEmpty()) {
            throw new InvariantViolationException(violations);
        }
    }

    /** Возвращает список нарушений в порядке I1–I8; пустой список — состояние корректно. */
    public static List<String> violations(RunState state) {
        Objects.requireNonNull(state, "state");
        List<String> violations = new ArrayList<>();
        Hero hero = state.hero();

        // I1: HP в пределах [0, maxHP] для каждой сущности с HP.
        checkHp("hero", hero.hp(), hero.maxHp(), violations);
        for (Enemy enemy : state.enemies()) {
            checkHp("enemy#" + enemy.id(), enemy.hp(), enemy.maxHp(), violations);
        }

        // I4 проверяется до I2, чтобы сущность за границей не давала двух сообщений.
        if (!state.grid().inBounds(hero.position())) {
            violations.add("I4: hero is outside the grid at " + hero.position());
        }
        for (Enemy enemy : state.enemies()) {
            if (!state.grid().inBounds(enemy.position())) {
                violations.add("I4: enemy#" + enemy.id() + " is outside the grid at "
                        + enemy.position());
            }
        }
        for (GoldPile pile : state.goldPiles()) {
            if (!state.grid().inBounds(pile.position())) {
                violations.add("I4: gold pile is outside the grid at " + pile.position());
            }
        }

        // I2: ни одна сущность не стоит на непроходимой клетке.
        checkWalkable(state, hero.position(), "hero", violations);
        for (Enemy enemy : state.enemies()) {
            checkWalkable(state, enemy.position(), "enemy#" + enemy.id(), violations);
        }
        for (GoldPile pile : state.goldPiles()) {
            checkWalkable(state, pile.position(), "gold pile", violations);
        }

        // I3: две живые сущности не занимают одну клетку.
        Map<Point, List<String>> occupied = new HashMap<>();
        if (hero.isAlive()) {
            occupied.computeIfAbsent(hero.position(), p -> new ArrayList<>()).add("hero");
        }
        for (Enemy enemy : state.enemies()) {
            if (enemy.isAlive()) {
                occupied.computeIfAbsent(enemy.position(), p -> new ArrayList<>())
                        .add("enemy#" + enemy.id());
            }
        }
        occupied.forEach((point, entities) -> {
            if (entities.size() > 1) {
                violations.add("I3: several living entities at " + point + ": " + entities);
            }
        });

        // I5: глубина, золото и перезарядка в допустимых пределах.
        if (state.depth() < 1) {
            violations.add("I5: depth must be >= 1: " + state.depth());
        }
        if (state.gold() < 0) {
            violations.add("I5: run gold must be >= 0: " + state.gold());
        }
        if (hero.abilityCooldown() < 0 || hero.abilityCooldown() > hero.ability().cooldown()) {
            violations.add("I5: ability cooldown out of range: " + hero.abilityCooldown());
        }
        if (hero.shieldAbsorb() < 0 || hero.shieldAbsorb() > Hero.SHIELD_ABSORPTION) {
            violations.add("I5: shield absorption out of range: " + hero.shieldAbsorb());
        }
        if (hero.shieldTurns() < 0 || hero.shieldTurns() > Hero.SHIELD_TURNS) {
            violations.add("I5: shield turns out of range: " + hero.shieldTurns());
        }
        if ((hero.shieldTurns() == 0) != (hero.shieldAbsorb() == 0)) {
            violations.add("I5: shield state is inconsistent: absorb="
                    + hero.shieldAbsorb() + ", turns=" + hero.shieldTurns());
        }

        // I6: суммарная стоимость обычных врагов не превышает бюджет угрозы глубины.
        // Босс — отдельная угроза этапа, в бюджет не входит.
        if (state.depth() >= 1) {
            int cost = state.enemies().stream()
                    .filter(enemy -> !enemy.isBoss())
                    .mapToInt(enemy -> enemy.type().threatCost())
                    .sum();
            int budget = EnemyType.threatBudget(state.depth());
            if (cost > budget) {
                violations.add("I6: enemy threat " + cost + " exceeds budget " + budget
                        + " at depth " + state.depth());
            }
        }

        // I7: уровень и накопленный опыт.
        if (hero.level() < 1) {
            violations.add("I7: hero level must be >= 1: " + hero.level());
        } else if (hero.xp() < 0 || hero.xp() >= Hero.xpToNext(hero.level())) {
            violations.add("I7: hero xp " + hero.xp() + " is outside [0, "
                    + Hero.xpToNext(hero.level()) + ") at level " + hero.level());
        }

        // I8: живой герой стоит на проходимой клетке.
        if (hero.isAlive() && !state.grid().isWalkable(hero.position())) {
            violations.add("I8: living hero is not on a walkable tile at " + hero.position());
        }
        return violations;
    }

    private static void checkHp(String label, int hp, int maxHp, List<String> violations) {
        if (hp < 0 || hp > maxHp) {
            violations.add("I1: " + label + " hp " + hp + " is outside [0, " + maxHp + "]");
        }
    }

    private static void checkWalkable(
            RunState state, Point position, String label, List<String> violations) {
        if (state.grid().inBounds(position) && !state.grid().isWalkable(position)) {
            violations.add("I2: " + label + " stands on a non-walkable tile at " + position);
        }
    }
}
