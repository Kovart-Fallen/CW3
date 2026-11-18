package com.heirs.game.sprites;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * Лист анимаций актёра: 3 ряда по 4 кадра 32×32 (idle, walk, attack).
 * Кадры атаки уже содержат оружие/эффект; экран только выбирает кадр по таймеру.
 */
public final class ActorSprite {

    public static final int FRAME_SIZE = 32;
    private static final int COLUMNS = 4;
    private static final float WALK_FRAME = 0.12f;
    private static final float IDLE_FRAME = 0.22f;

    private final Texture texture;
    private final TextureRegion[][] rows;
    private final TextureRegion[][] flippedRows;
    private float stateTime;

    public ActorSprite(String path) {
        texture = new Texture(Gdx.files.internal(path));
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        rows = new TextureRegion[3][COLUMNS];
        flippedRows = new TextureRegion[3][COLUMNS];
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                TextureRegion region = new TextureRegion(
                        texture, column * FRAME_SIZE, row * FRAME_SIZE, FRAME_SIZE, FRAME_SIZE);
                rows[row][column] = region;
                TextureRegion flipped = new TextureRegion(region);
                flipped.flip(true, false);
                flippedRows[row][column] = flipped;
            }
        }
    }

    public void update(float delta) {
        stateTime += delta;
    }

    /**
     * @param moving идёт ли актёр
     * @param attacking играет ли анимация атаки
     * @param attackProgress 0..1 — прогресс атаки
     * @param flip отразить ли спрайт по горизонтали
     */
    public TextureRegion frame(
            boolean moving, boolean attacking, float attackProgress, boolean flip) {
        if (attacking) {
            int index = Math.min(COLUMNS - 1, Math.max(0, (int) (attackProgress * COLUMNS)));
            return (flip ? flippedRows : rows)[2][index];
        }
        float frameDuration = moving ? WALK_FRAME : IDLE_FRAME;
        int index = ((int) (stateTime / frameDuration)) % COLUMNS;
        return (flip ? flippedRows : rows)[moving ? 1 : 0][index];
    }

    public void dispose() {
        texture.dispose();
    }
}
