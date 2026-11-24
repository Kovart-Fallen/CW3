package com.heirs.game.settings;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/**
 * Пользовательские настройки отображения. Хранятся в libGDX Preferences, поэтому переживают
 * перезапуск игры. Fullscreen применяется к окну, cameraZoom — множитель видимой области
 * подземелья (1.0 = базовые 40×25 клеток).
 */
public final class GameSettings {

    public static final String PREFS_NAME = "heirs-of-the-depths-settings";
    public static final float DEFAULT_CAMERA_ZOOM = 1.0f;
    public static final float MIN_CAMERA_ZOOM = 0.75f;
    public static final float MAX_CAMERA_ZOOM = 1.5f;
    public static final float CAMERA_ZOOM_STEP = 0.05f;
    public static final int WINDOWED_WIDTH = 1024;
    public static final int WINDOWED_HEIGHT = 640;

    private static final String KEY_FULLSCREEN = "fullscreen";
    private static final String KEY_CAMERA_ZOOM = "cameraZoom";

    private final Preferences preferences;

    private boolean fullscreen;
    private float cameraZoom;

    public GameSettings() {
        this(Gdx.app.getPreferences(PREFS_NAME));
    }

    public GameSettings(Preferences preferences) {
        this.preferences = preferences;
        fullscreen = preferences.getBoolean(KEY_FULLSCREEN, false);
        cameraZoom = clampZoom(preferences.getFloat(KEY_CAMERA_ZOOM, DEFAULT_CAMERA_ZOOM));
    }

    public boolean fullscreen() {
        return fullscreen;
    }

    public float cameraZoom() {
        return cameraZoom;
    }

    /** Переключает fullscreen и сохраняет настройку. Режим окна применяет вызывающий слой. */
    public void toggleFullscreen() {
        fullscreen = !fullscreen;
        preferences.putBoolean(KEY_FULLSCREEN, fullscreen);
        preferences.flush();
    }

    public void setFullscreen(boolean enabled) {
        if (fullscreen != enabled) {
            fullscreen = enabled;
            preferences.putBoolean(KEY_FULLSCREEN, fullscreen);
            preferences.flush();
        }
    }

    public void adjustCameraZoom(float delta) {
        setCameraZoom(cameraZoom + delta);
    }

    public void setCameraZoom(float zoom) {
        float clamped = clampZoom(zoom);
        if (Float.compare(cameraZoom, clamped) != 0) {
            cameraZoom = clamped;
            preferences.putFloat(KEY_CAMERA_ZOOM, cameraZoom);
            preferences.flush();
        }
    }

    /** Применяет сохранённый режим окна; вызывается после старта libGDX. */
    public void applyDisplayMode() {
        if (fullscreen) {
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        } else {
            Gdx.graphics.setWindowedMode(WINDOWED_WIDTH, WINDOWED_HEIGHT);
        }
    }

    private static float clampZoom(float zoom) {
        return Math.max(MIN_CAMERA_ZOOM, Math.min(MAX_CAMERA_ZOOM, zoom));
    }
}
