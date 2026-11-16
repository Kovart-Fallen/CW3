package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator.FreeTypeFontParameter;

/**
 * Шрифты с кириллицей. Стандартный шрифт libGDX русских букв не содержит, поэтому используется
 * FreeType и DejaVu Sans (assets/fonts).
 */
public final class FontFactory {

    private static final String CYRILLIC =
            "АБВГДЕЁЖЗИЙКЛМНОПРСТУФХЦЧШЩЪЫЬЭЮЯабвгдеёжзийклмнопрстуфхцчшщъыьэюя№—«»…";

    private FontFactory() {
    }

    public static BitmapFont create(String internalPath, int sizePx) {
        return create(Gdx.files.internal(internalPath), sizePx);
    }

    public static BitmapFont create(FileHandle font, int sizePx) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(font);
        try {
            FreeTypeFontParameter p = new FreeTypeFontParameter();
            p.size = sizePx;
            p.characters = FreeTypeFontGenerator.DEFAULT_CHARS + CYRILLIC;
            return generator.generateFont(p);
        } finally {
            generator.dispose();
        }
    }
}
