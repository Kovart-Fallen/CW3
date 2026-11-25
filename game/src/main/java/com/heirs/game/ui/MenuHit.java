package com.heirs.game.ui;

/**
 * Геометрия кликов по вертикальному меню в UI-координатах: начало — левый нижний угол,
 * текст пункта рисуется от {@code topY} вниз, поэтому строка занимает
 * отрезок [{@code topY - rowHeight}, {@code topY}].
 */
public final class MenuHit {

    private MenuHit() {
    }

    /** Попадает ли указатель в строку меню. */
    public static boolean inRow(
            float mouseX, float mouseY, float width, float topY, float rowHeight) {
        return mouseX >= 0f && mouseX <= width
                && mouseY <= topY && mouseY >= topY - rowHeight;
    }

    /**
     * Индекс пункта под указателем.
     *
     * @param firstTopY верх первого пункта
     * @param spacing расстояние между верхними краями соседних пунктов
     * @return индекс пункта или -1, если указатель вне меню
     */
    public static int rowAt(
            float mouseX, float mouseY, float width,
            float firstTopY, float spacing, float rowHeight, int count) {
        if (spacing <= 0f || rowHeight <= 0f) {
            throw new IllegalArgumentException("spacing and rowHeight must be positive");
        }
        if (count <= 0 || mouseX < 0f || mouseX > width) {
            return -1;
        }
        for (int i = 0; i < count; i++) {
            if (inRow(mouseX, mouseY, width, firstTopY - i * spacing, rowHeight)) {
                return i;
            }
        }
        return -1;
    }
}
