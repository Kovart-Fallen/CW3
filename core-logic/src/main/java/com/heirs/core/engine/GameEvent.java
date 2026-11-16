package com.heirs.core.engine;

import com.heirs.core.dungeon.Point;
import java.util.Objects;

/**
 * Событие, произошедшее за ход. Список событий возвращается в {@link TurnResult} и
 * используется интерфейсом для журнала и анимаций; сами события состояние не меняют.
 */
public sealed interface GameEvent
        permits GameEvent.Moved,
                GameEvent.Attacked,
                GameEvent.Damaged,
                GameEvent.Died,
                GameEvent.GoldPicked,
                GameEvent.Descended,
                GameEvent.LevelUp,
                GameEvent.PlayerDied {

    /** Сущность переместилась на свободную клетку. */
    record Moved(int entityId, Point from, Point to) implements GameEvent {
        public Moved {
            checkEntityId(entityId);
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
        }
    }

    /** Сущность атаковала другую сущность. */
    record Attacked(int attackerId, int targetId) implements GameEvent {
        public Attacked {
            checkEntityId(attackerId);
            checkEntityId(targetId);
            if (attackerId == targetId) {
                throw new IllegalArgumentException("entity cannot attack itself: " + attackerId);
            }
        }
    }

    /** Сущность получила урон; {@code remainingHp} — HP после применения урона. */
    record Damaged(int entityId, int amount, int remainingHp) implements GameEvent {
        public Damaged {
            checkEntityId(entityId);
            if (amount < 0) {
                throw new IllegalArgumentException("amount must be >= 0: " + amount);
            }
            if (remainingHp < 0) {
                throw new IllegalArgumentException("remainingHp must be >= 0: " + remainingHp);
            }
        }
    }

    /** Сущность погибла. */
    record Died(int entityId) implements GameEvent {
        public Died {
            checkEntityId(entityId);
        }
    }

    /** Герой подобрал кучку золота, войдя на её клетку. */
    record GoldPicked(Point position, int amount) implements GameEvent {
        public GoldPicked {
            Objects.requireNonNull(position, "position");
            if (amount <= 0) {
                throw new IllegalArgumentException("amount must be positive: " + amount);
            }
        }
    }

    /** Герой спустился на следующий этаж. */
    record Descended(int fromDepth, int toDepth) implements GameEvent {
        public Descended {
            if (fromDepth < 1 || toDepth != fromDepth + 1) {
                throw new IllegalArgumentException(
                        "depth must increase by one: " + fromDepth + " -> " + toDepth);
            }
        }
    }

    /** Герой получил новый уровень (этап 3). */
    record LevelUp(int heroId, int newLevel) implements GameEvent {
        public LevelUp {
            checkEntityId(heroId);
            if (newLevel < 2) {
                throw new IllegalArgumentException("newLevel must be >= 2: " + newLevel);
            }
        }
    }

    /** Герой погиб; забег завершён (ТЗ, FR-CMB-02). */
    record PlayerDied() implements GameEvent {
    }

    private static void checkEntityId(int entityId) {
        if (entityId < 0) {
            throw new IllegalArgumentException("entityId must be >= 0: " + entityId);
        }
    }
}
