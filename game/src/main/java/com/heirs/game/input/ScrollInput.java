package com.heirs.game.input;

import com.badlogic.gdx.InputAdapter;

/** Накапливает колесо мыши между кадрами; экран забирает значение через {@link #consumeY()}. */
public final class ScrollInput extends InputAdapter {

    private float accumulatedY;

    @Override
    public boolean scrolled(float amountX, float amountY) {
        accumulatedY += amountY;
        return true;
    }

    /** Возвращает накопленное значение и очищает его. */
    public float consumeY() {
        float value = accumulatedY;
        accumulatedY = 0f;
        return value;
    }

    public void reset() {
        accumulatedY = 0f;
    }
}
