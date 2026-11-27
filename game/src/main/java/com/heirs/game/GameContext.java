package com.heirs.game;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.heirs.core.dungeon.Point;
import com.heirs.core.engine.RunFactory;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.PurchaseResult;
import com.heirs.core.meta.UpgradeType;
import com.heirs.core.save.JsonSaveRepository;
import com.heirs.core.save.SaveException;
import com.heirs.core.save.SaveRepository;
import com.heirs.core.session.GameSession;
import com.heirs.game.hub.ShopType;
import com.heirs.game.ui.FontFactory;
import com.heirs.game.ui.UiSkin;
import com.heirs.game.settings.GameSettings;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Clock;

/**
 * Общий контекст приложения: ресурсы отрисовки, сохранение и мета-сессия. Бизнес-правила
 * живут в core-logic; здесь только выбор пути сохранения и реакции UI на ошибки.
 */
public final class GameContext {

    public static final String SAVE_DIRECTORY = ".heirs-of-the-depths";

    public final BalanceConfig balance = BalanceConfig.defaults();
    public final SaveRepository saves;
    public final GameSettings settings = new GameSettings();

    public final SpriteBatch batch = new SpriteBatch();
    public final ShapeRenderer shapes = new ShapeRenderer();
    public final BitmapFont font = FontFactory.create("fonts/DejaVuSans.ttf", 18);
    public final BitmapFont smallFont = FontFactory.create("fonts/DejaVuSans.ttf", 14);
    public final BitmapFont titleFont = FontFactory.create("fonts/DejaVuSans.ttf", 40);
    public final UiSkin ui = new UiSkin();

    /** Мета-сессия; null, пока не начата новая игра или не загружено сохранение. */
    public GameSession session;

    /** Сообщение о проблеме сохранения для главного меню (FR-SAV-04). */
    public String saveMessage;

    /** Лавка, в интерьер которой входит герой; null вне интерьера. */
    public ShopType interiorTarget;

    /** Клетка хаба у двери, к которой вернётся герой после выхода из интерьера. */
    public Point hubReturnCell;

    private MetaProgress loaded;

    public GameContext() {
        Path directory = Paths.get(System.getProperty("user.home"), SAVE_DIRECTORY);
        saves = new JsonSaveRepository(directory, Clock.systemUTC());
    }

    /** Загрузка при старте: валидное сохранение делает «Продолжить» доступным. */
    public void loadSaveAtStartup() {
        try {
            loaded = saves.load().orElse(null);
        } catch (SaveException e) {
            loaded = null;
            saveMessage = e.getMessage();
        }
    }

    public boolean hasContinue() {
        return loaded != null;
    }

    public boolean hasSaveFile() {
        return saves.exists();
    }

    public void continueGame() {
        if (loaded == null) {
            throw new IllegalStateException("no valid save to continue");
        }
        session = new GameSession(loaded, balance, RunFactory.withRoomTemplates());
    }

    /**
     * Новая игра. При существующем файле он сначала сохраняется как meta.json.bak
     * (FR-MENU-03); подтверждение запрашивает меню. Ошибка резервной копии не перезаписывает
     * старое сохранение — исключение уходит в UI.
     */
    public void newGame() {
        if (saves.exists()) {
            saves.backup();
        }
        MetaProgress meta = new MetaProgress(System.nanoTime());
        meta.setHeir(new Heir("Основатель", HeroClass.WARRIOR, Ability.DASH));
        session = new GameSession(meta, balance, RunFactory.withRoomTemplates());
        loaded = meta;
        save();
    }

    /** Автосохранение текущей меты; ошибка записывается в сообщение, но игру не роняет. */
    public void save() {
        if (session == null) {
            return;
        }
        try {
            saves.save(session.meta());
            saveMessage = null;
        } catch (SaveException e) {
            saveMessage = e.getMessage();
        }
    }

    /** Покупка улучшения с автосохранением после успешной операции (FR-SAV-02). */
    public PurchaseResult purchase(UpgradeType type) {
        if (session == null) {
            throw new IllegalStateException("game session is not initialized");
        }
        PurchaseResult result = session.meta().purchase(type);
        if (result == PurchaseResult.OK) {
            save();
        }
        return result;
    }

    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        smallFont.dispose();
        titleFont.dispose();
        ui.dispose();
    }
}
