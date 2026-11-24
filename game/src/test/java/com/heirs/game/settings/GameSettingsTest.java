package com.heirs.game.settings;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.badlogic.gdx.Preferences;
import org.junit.jupiter.api.Test;

class GameSettingsTest {

    @Test
    void defaultsAreWindowedAndBaseCameraDistance() {
        Preferences prefs = prefs(false, 1.0f);

        GameSettings settings = new GameSettings(prefs);

        assertThat(settings.fullscreen()).isFalse();
        assertThat(settings.cameraZoom()).isEqualTo(GameSettings.DEFAULT_CAMERA_ZOOM);
    }

    @Test
    void storedValuesAreLoadedAndClamped() {
        Preferences prefs = prefs(true, 10.0f);

        GameSettings settings = new GameSettings(prefs);

        assertThat(settings.fullscreen()).isTrue();
        assertThat(settings.cameraZoom()).isEqualTo(GameSettings.MAX_CAMERA_ZOOM);
    }

    @Test
    void fullscreenTogglePersists() {
        Preferences prefs = prefs(false, 1.0f);
        GameSettings settings = new GameSettings(prefs);

        settings.toggleFullscreen();

        assertThat(settings.fullscreen()).isTrue();
        verify(prefs).putBoolean("fullscreen", true);
        verify(prefs).flush();
    }

    @Test
    void cameraZoomIsClampedAndPersisted() {
        Preferences prefs = prefs(false, 1.0f);
        GameSettings settings = new GameSettings(prefs);

        settings.adjustCameraZoom(-10f);
        assertThat(settings.cameraZoom()).isEqualTo(GameSettings.MIN_CAMERA_ZOOM);
        verify(prefs).putFloat("cameraZoom", GameSettings.MIN_CAMERA_ZOOM);

        settings.setCameraZoom(10f);
        assertThat(settings.cameraZoom()).isEqualTo(GameSettings.MAX_CAMERA_ZOOM);
        verify(prefs).putFloat("cameraZoom", GameSettings.MAX_CAMERA_ZOOM);
    }

    @Test
    void cameraZoomStepChangesByConfiguredStep() {
        Preferences prefs = prefs(false, 1.0f);
        GameSettings settings = new GameSettings(prefs);

        settings.adjustCameraZoom(GameSettings.CAMERA_ZOOM_STEP);

        assertThat(settings.cameraZoom())
                .isEqualTo(1.0f + GameSettings.CAMERA_ZOOM_STEP);
    }

    private static Preferences prefs(boolean fullscreen, float zoom) {
        Preferences preferences = mock(Preferences.class);
        when(preferences.getBoolean("fullscreen", false)).thenReturn(fullscreen);
        when(preferences.getFloat("cameraZoom", 1.0f)).thenReturn(zoom);
        return preferences;
    }
}
