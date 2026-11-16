package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.heirs.core.dialogue.DialogueLoader;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.hub.HubWorld;
import com.heirs.core.map.MapData;
import com.heirs.core.map.TmxMapParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

/** Загрузка игровых ассетов через {@link FileHandle}; отделена для headless-тестов. */
public final class GameAssets {

    private GameAssets() {
    }

    public static MapData loadMap(FileHandle file) {
        try (InputStream in = file.read()) {
            return TmxMapParser.parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать карту " + file.path(), e);
        }
    }

    public static HubWorld loadHub(FileHandle file) {
        return new HubWorld(loadMap(file));
    }

    public static DialogueTree loadDialogue(FileHandle file) {
        try (InputStream in = file.read()) {
            return new DialogueLoader().load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось прочитать диалог " + file.path(), e);
        }
    }

    public static FileHandle internal(String path) {
        return Gdx.files.internal(path);
    }
}
