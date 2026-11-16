package com.heirs.desktop;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.heirs.game.HeirsGame;

/** Запуск: ./gradlew :desktop:run (рабочая папка — assets/). */
public final class DesktopLauncher {

    private DesktopLauncher() {
    }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Heirs of the Depths");
        config.setWindowedMode(1024, 640);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new HeirsGame(), config);
    }
}
