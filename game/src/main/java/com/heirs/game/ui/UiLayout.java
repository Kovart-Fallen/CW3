package com.heirs.game.ui;

/** Чистая геометрия UI: доли полос и попадания указателя. */
public final class UiLayout {

    private UiLayout() {
    }

    /** Доля 0..1 с защитой от нулевого и отрицательного максимума. */
    public static float fraction(int value, int max) {
        if (max <= 0) {
            return 0f;
        }
        return clamp01(value / (float) max);
    }

    public static float clamp01(float value) {
        if (value <= 0f) {
            return 0f;
        }
        return Math.min(value, 1f);
    }

    /** Попадание точки в прямоугольник (x, y — левый нижний угол). */
    public static boolean contains(
            float pointX, float pointY, float x, float y, float width, float height) {
        return pointX >= x && pointX <= x + width
                && pointY >= y && pointY <= y + height;
    }
}
