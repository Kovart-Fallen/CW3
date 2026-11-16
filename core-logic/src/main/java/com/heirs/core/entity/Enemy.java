package com.heirs.core.entity;

import com.heirs.core.dungeon.Point;
import java.util.Objects;

/**
 * Враг этажа. Характеристики создаются из {@link EnemyType} с масштабированием по глубине
 * (ТЗ, раздел 6.4). Идентификатор положительный и уникален в пределах этажа.
 */
public final class Enemy {

    private final int id;
    private final EnemyType type;
    private final int maxHp;
    private final int atk;
    private final int def;

    private Point position;
    private int hp;

    /** Враг с базовыми (немасштабированными) характеристиками. */
    public Enemy(int id, EnemyType type, Point position) {
        this(id, type, position, type.baseHp(), type.baseHp(), type.baseAtk(), type.baseDef());
    }

    /** Враг с характеристиками, масштабированными по глубине. */
    public static Enemy atDepth(int id, EnemyType type, Point position, int depth) {
        int maxHp = type.hpAtDepth(depth);
        return new Enemy(id, type, position, maxHp, maxHp, type.atkAtDepth(depth), type.baseDef());
    }

    /** Полный конструктор для восстановления состояния и тестов граничных значений. */
    public Enemy(
            int id,
            EnemyType type,
            Point position,
            int maxHp,
            int hp,
            int atk,
            int def) {
        if (id <= 0) {
            throw new IllegalArgumentException("enemy id must be positive: " + id);
        }
        this.id = id;
        this.type = Objects.requireNonNull(type, "type");
        this.position = Objects.requireNonNull(position, "position");
        if (maxHp < 1) {
            throw new IllegalArgumentException("maxHp must be >= 1: " + maxHp);
        }
        if (hp < 0 || hp > maxHp) {
            throw new IllegalArgumentException("hp must be in [0, maxHp]: " + hp + " / " + maxHp);
        }
        if (atk < 0 || def < 0) {
            throw new IllegalArgumentException("atk and def must be >= 0");
        }
        this.maxHp = maxHp;
        this.hp = hp;
        this.atk = atk;
        this.def = def;
    }

    public int id() {
        return id;
    }

    public EnemyType type() {
        return type;
    }

    public Point position() {
        return position;
    }

    public void moveTo(Point position) {
        this.position = Objects.requireNonNull(position, "position");
    }

    public int hp() {
        return hp;
    }

    public int maxHp() {
        return maxHp;
    }

    public int atk() {
        return atk;
    }

    public int def() {
        return def;
    }

    public boolean isAlive() {
        return hp > 0;
    }

    /** Наносит урон; HP не опускается ниже 0 (ТЗ, раздел 6.1). */
    public void damage(int amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("damage must be >= 0: " + amount);
        }
        hp = Math.max(0, hp - amount);
    }
}
