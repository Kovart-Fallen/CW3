package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;

/**
 * Шрифты с кириллицей. Глифы генерируются в 4× разрешении и уменьшаются через
 * {@link BitmapFont#getData()}, поэтому fullscreen/масштабирование UI не даёт пикселизации.
 */
public final class FontFactory {

    /** Во сколько раз текстура шрифта больше логического размера. */
    public static final int SUPERSAMPLE = 4;

    private static final String CYRILLIC =
            "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя№—«»…↑↓←→";

    private FontFactory() {
    }

    public static BitmapFont create(String internalPath, int sizePx) {
        return create(Gdx.files.internal(internalPath), sizePx);
    }

    public static BitmapFont create(FileHandle font, int sizePx) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(font);
        try {
            FreeTypeFontParameter p = new FreeTypeFontParameter();
            p.size = sizePx * SUPERSAMPLE;
            p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + CYRILLIC;
            p.minFilter = Texture.TextureFilter.Linear;
            p.magFilter = Texture.TextureFilter.Linear;
            BitmapFont result = generator.generateFont(p);
            result.getData().setScale(1f / SUPERSAMPLE);
            return result;
        } finally {
            generator.dispose();
        }
    }
}
