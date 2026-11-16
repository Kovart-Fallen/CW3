package com.heirs.game;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.session.GameSession;
import com.heirs.game.ui.FontFactory;

/**
 * Общий контекст приложения: ресурсы отрисовки и мета-сессия. Бизнес-правил здесь быть не
 * должно — автомат состояний, казна, забег и наследники живут в {@link GameSession} из core-logic.
 */
public final class GameContext {

    public final BalanceConfig balance = BalanceConfig.defaults();

    public final SpriteBatch batch = new SpriteBatch();
    public final ShapeRenderer shapes = new ShapeRenderer();
    public final BitmapFont font = FontFactory.create("fonts/DejaVuSans.ttf", 18);
    public final BitmapFont titleFont = FontFactory.create("fonts/DejaVuSans.ttf", 40);

    /** Мета-сессия; null, пока не начата новая игра или не загружено сохранение. */
    public GameSession session;

    /** Новая игра: чистый мета-прогресс и стартовый наследник. */
    public void newGame() {
        // системное время допустимо только в слое game: это единственный «недетерминированный» вход
        MetaProgress meta = new MetaProgress(System.nanoTime());
        meta.setHeir(new Heir("Основатель", HeroClass.WARRIOR, Ability.DASH));
        session = new GameSession(meta, balance);
    }

    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        titleFont.dispose();
    }
}
