package com.heirs.core.engine;

/**
 * Летящий снаряд realtime-боя. Хранит позицию в клеточных координатах, скорость в клетках/с,
 * владельца (герой или id врага), силу атаки и радиус взрыва. Логика движения и попаданий
 * находится в {@link RealtimeDungeon}; класс намеренно не зависит от libGDX.
 */
public final class Projectile {

    private final int id;
    private final ProjectileType type;
    private final int ownerId;
    private final int damage;
    private final float radius;
    private final float aoeRadius;
    private final float vx;
    private final float vy;

    private float x;
    private float y;
    private float life;

    Projectile(
            int id,
            ProjectileType type,
            int ownerId,
            int damage,
            float radius,
            float aoeRadius,
            float x,
            float y,
            float vx,
            float vy,
            float life) {
        this.id = id;
        this.type = type;
        this.ownerId = ownerId;
        this.damage = damage;
        this.radius = radius;
        this.aoeRadius = aoeRadius;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
    }

    public int id() {
        return id;
    }

    public ProjectileType type() {
        return type;
    }

    public int ownerId() {
        return ownerId;
    }

    public int damage() {
        return damage;
    }

    public float radius() {
        return radius;
    }

    public float aoeRadius() {
        return aoeRadius;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public float vx() {
        return vx;
    }

    public float vy() {
        return vy;
    }

    public float life() {
        return life;
    }

    void advance(float delta) {
        x += vx * delta;
        y += vy * delta;
        life -= delta;
    }
}
