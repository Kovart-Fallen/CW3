package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Единый пиксельный UI-кит: панели, кнопки, слоты, полосы и иконки.
 * Атлас — {@code assets/ui/ui.png}, раскладка повторяет {@code tools/generate_ui_atlas.py}.
 */
public final class UiSkin implements Disposable {

    public static final String ATLAS = "ui/ui.png";
    public static final Color GOLD = Color.valueOf("e8c44a");
    public static final Color MUTED = Color.valueOf("9aa4c0");
    public static final Color HP = Color.valueOf("d63746");
    public static final Color XP = Color.valueOf("e8c44a");
    public static final Color READY = Color.valueOf("6edc82");
    public static final Color DANGER = Color.valueOf("e57373");
    private static final Color DISABLED_TEXT = Color.valueOf("737a8c");
    private static final float BACKGROUND_TILE = 96f;

    private static final String[] ICON_ORDER = {
        "heart", "star", "coin", "skull", "stairs", "potion", "sword", "bow",
        "staff", "boots", "shield", "flame", "gear", "door", "clock", "scroll",
        "book", "chest", "key", "talk", "map", "pause", "play", "check",
        "cross", "hourglass", "crown", "gem"};
    private static final String[] RAVEN_ORDER = {
        "star", "coin", "skull", "potion", "sword", "bow", "shield", "flame",
        "gear", "scroll", "book", "chest", "key", "gem", "orb"};

    /** Состояние визуальной кнопки. */
    public enum ButtonStyle {
        NORMAL, HOVER, DISABLED
    }

    private final Texture texture;
    private final Texture ravenTexture;
    private final Texture barTexture;
    private final NinePatch panel;
    private final NinePatch normal;
    private final NinePatch hover;
    private final NinePatch disabled;
    private final NinePatch slot;
    private final NinePatch barBackground;
    private final NinePatch barFill;
    private final NinePatch runewoodBar;
    private final TextureRegion background;
    private final Map<String, TextureRegion> icons = new LinkedHashMap<>();
    private final Map<String, TextureRegion> ravenIcons = new LinkedHashMap<>();

    public UiSkin() {
        this(Gdx.files.internal(ATLAS));
    }

    UiSkin(FileHandle atlas) {
        texture = new Texture(atlas);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        panel = ninePatch(0, 0, 24, 24, 7);
        normal = ninePatch(32, 0, 24, 24, 6);
        hover = ninePatch(64, 0, 24, 24, 6);
        disabled = ninePatch(96, 0, 24, 24, 6);
        slot = ninePatch(128, 0, 20, 20, 5);
        barBackground = ninePatch(152, 0, 8, 8, 2);
        barFill = ninePatch(164, 0, 8, 8, 2);
        background = region(0, 112, 96, 96);
        for (int index = 0; index < ICON_ORDER.length; index++) {
            int column = index % 8;
            int row = index / 8;
            icons.put(ICON_ORDER[index], region(column * 16, 32 + row * 16, 16, 16));
        }
        ravenTexture = new Texture(Gdx.files.internal("ui/raven_icons.png"));
        ravenTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        for (int index = 0; index < RAVEN_ORDER.length; index++) {
            ravenIcons.put(RAVEN_ORDER[index],
                    new TextureRegion(ravenTexture, index * 32, 0, 32, 32));
        }
        barTexture = new Texture(Gdx.files.internal("ui/runewood_bar.png"));
        barTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        runewoodBar = new NinePatch(new TextureRegion(barTexture), 8, 8, 6, 6);
    }

    private NinePatch ninePatch(int x, int y, int width, int height, int split) {
        return new NinePatch(region(x, y, width, height), split, split, split, split);
    }

    private TextureRegion region(int x, int y, int width, int height) {
        return new TextureRegion(texture, x, y, width, height);
    }

    /** Тайловый фон меню/диалогов. */
    public void background(SpriteBatch batch, float width, float height) {
        batch.setColor(Color.WHITE);
        int columns = (int) Math.ceil(width / BACKGROUND_TILE);
        int rows = (int) Math.ceil(height / BACKGROUND_TILE);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                batch.draw(background, column * BACKGROUND_TILE, row * BACKGROUND_TILE,
                        BACKGROUND_TILE, BACKGROUND_TILE);
            }
        }
    }

    public void panel(SpriteBatch batch, float x, float y, float width, float height) {
        batch.setColor(Color.WHITE);
        panel.draw(batch, x, y, Math.max(12f, width), Math.max(12f, height));
    }

    public void button(
            SpriteBatch batch, float x, float y, float width, float height, ButtonStyle style) {
        batch.setColor(Color.WHITE);
        NinePatch patch = switch (style) {
            case HOVER -> hover;
            case DISABLED -> disabled;
            default -> normal;
        };
        patch.draw(batch, x, y, Math.max(12f, width), Math.max(12f, height));
    }

    /** Кнопка с иконкой и подписью по центру. */
    public void button(
            SpriteBatch batch, BitmapFont font, float x, float y, float width, float height,
            String label, String iconId, ButtonStyle style) {
        button(batch, x, y, width, height, style);
        float textX = x;
        float textWidth = width;
        if (iconId != null) {
            icon(batch, iconId, x + 10f, y + (height - 18f) / 2f, 18f);
            textX = x + 34f;
            textWidth = width - 44f;
        }
        font.setColor(style == ButtonStyle.DISABLED ? DISABLED_TEXT
                : style == ButtonStyle.HOVER ? GOLD : Color.WHITE);
        font.draw(batch, label, textX, y + height / 2f + font.getCapHeight() / 2f,
                textWidth, Align.center, false);
    }

    public void slot(SpriteBatch batch, float x, float y, float size) {
        batch.setColor(Color.WHITE);
        slot.draw(batch, x, y, Math.max(10f, size), Math.max(10f, size));
    }

    /** Полоса прогресса в стиле Runewood: латунная рамка BDragon + заливка. */
    public void bar(
            SpriteBatch batch, float x, float y, float width, float height,
            float fraction, Color fill) {
        batch.setColor(Color.WHITE);
        runewoodBar.draw(batch, x, y, width, height);
        float innerWidth = Math.max(0f, width - 16f);
        float innerHeight = Math.max(0f, height - 12f);
        float fillWidth = innerWidth * UiLayout.clamp01(fraction);
        if (fillWidth > 1f) {
            batch.setColor(fill);
            barFill.draw(batch, x + 8f, y + 6f, fillWidth, innerHeight);
        }
        batch.setColor(Color.WHITE);
    }

    /** Компактная полоса для XP и других узких индикаторов. */
    public void barSmall(
            SpriteBatch batch, float x, float y, float width, float height,
            float fraction, Color fill) {
        batch.setColor(Color.WHITE);
        barBackground.draw(batch, x, y, width, height);
        float fillWidth = width * UiLayout.clamp01(fraction);
        if (fillWidth > 1f) {
            batch.setColor(fill);
            barFill.draw(batch, x, y, fillWidth, height);
        }
        batch.setColor(Color.WHITE);
    }

    public void icon(SpriteBatch batch, String id, float x, float y, float size) {
        TextureRegion region = iconRegion(id);
        if (region == null) {
            return;
        }
        batch.setColor(Color.WHITE);
        batch.draw(region, x, y, size, size);
    }

    /** Иконка с подкраской (например, приглушённая во время перезарядки). */
    public void icon(SpriteBatch batch, String id, float x, float y, float size, Color tint) {
        TextureRegion region = iconRegion(id);
        if (region == null) {
            return;
        }
        batch.setColor(tint);
        batch.draw(region, x, y, size, size);
        batch.setColor(Color.WHITE);
    }

    private TextureRegion iconRegion(String id) {
        TextureRegion raven = ravenIcons.get(id);
        return raven != null ? raven : icons.get(id);
    }

    @Override
    public void dispose() {
        texture.dispose();
        ravenTexture.dispose();
        barTexture.dispose();
    }
}
