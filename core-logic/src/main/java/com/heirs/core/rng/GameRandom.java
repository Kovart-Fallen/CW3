package com.heirs.core.rng;

import java.util.List;

/**
 * Единственный источник случайности в игровой логике.
 *
 * <p>Реализует алгоритм SplitMix64: результат полностью определяется начальным значением (seed)
 * и не зависит от версии JDK. Это делает любой забег воспроизводимым (replay-тесты, отладка).
 *
 * <p>Использовать {@code Math.random()}, {@code new java.util.Random()} и системное время
 * в пакете {@code com.heirs.core} запрещено.
 */
public final class GameRandom {

    private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private long state;

    public GameRandom(long seed) {
        this.state = seed;
    }

    /**
     * Создаёт независимый поток случайных чисел, детерминированно выведенный из базового seed.
     * Пример: {@code derive(masterSeed, "heirs", generation)}.
     */
    public static GameRandom derive(long baseSeed, String stream, long index) {
        long h = baseSeed ^ ((long) stream.hashCode() * GOLDEN_GAMMA);
        h = mix(h + GOLDEN_GAMMA * (index + 1));
        return new GameRandom(h);
    }

    /** Текущее внутреннее состояние (для сохранения/восстановления). */
    public long state() {
        return state;
    }

    /** Восстанавливает генератор из ранее сохранённого состояния. */
    public static GameRandom fromState(long state) {
        return new GameRandom(state);
    }

    public long nextLong() {
        state += GOLDEN_GAMMA;
        return mix(state);
    }

    /** Равномерное целое в диапазоне [0, bound). */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive: " + bound);
        }
        int bits;
        int val;
        do {
            bits = (int) (nextLong() >>> 33);       // 31 неотрицательный бит
            val = bits % bound;
        } while (bits - val + (bound - 1) < 0);     // отбрасываем смещённый хвост
        return val;
    }

    /** Равномерное целое в диапазоне [minInclusive, maxInclusive]. */
    public int nextInt(int minInclusive, int maxInclusive) {
        if (minInclusive > maxInclusive) {
            throw new IllegalArgumentException(
                    "min > max: " + minInclusive + " > " + maxInclusive);
        }
        long span = (long) maxInclusive - minInclusive + 1;
        if (span > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("range too wide");
        }
        return minInclusive + nextInt((int) span);
    }

    public boolean nextBoolean() {
        return (nextLong() & 1L) != 0L;
    }

    /** Равномерное число в диапазоне [0, 1). */
    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    /** Возвращает true с вероятностью {@code probability} (0..1). Всегда расходует одно число. */
    public boolean chance(double probability) {
        double d = nextDouble();
        return d < probability;
    }

    public <T> T pick(List<T> items) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("cannot pick from an empty list");
        }
        return items.get(nextInt(items.size()));
    }

    /** Независимая копия-ответвление: изменения не влияют на исходный генератор после вызова. */
    public GameRandom fork() {
        return new GameRandom(nextLong());
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
