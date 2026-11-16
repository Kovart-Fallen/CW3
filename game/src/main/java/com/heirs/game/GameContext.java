package com.heirs.game;

import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.heirs.core.flow.GameFlow;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.BalanceConfig;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.rng.GameRandom;
import com.heirs.game.ui.FontFactory;

/**
 * Общий контекст приложения: автомат состояний, мета-прогресс, ресурсы отрисовки и данные
 * текущего забега. Бизнес-правил здесь быть не должно — они живут в core-logic.
 */
public final class GameContext {

    public final GameFlow flow = new GameFlow();
    public final BalanceConfig balance = BalanceConfig.defaults();

    public final SpriteBatch batch = new SpriteBatch();
    public final ShapeRenderer shapes = new ShapeRenderer();
    public final BitmapFont font = FontFactory.create("fonts/DejaVuSans.ttf", 18);
    public final BitmapFont titleFont = FontFactory.create("fonts/DejaVuSans.ttf", 40);

    /** Мета-прогресс; null, пока не начата новая игра или не загружено сохранение. */
    public MetaProgress meta;

    // --- данные текущего забега (временно; на этапе 2 переедут в RunState из core-logic) ---
    public int depth;
    public int runGold;
    public long runSeed;

    /** Новая игра: чистый мета-прогресс и стартовый наследник. */
    public void newGame() {
        // системное время допустимо только в слое game: это единственный «недетерминированный» вход
        meta = new MetaProgress(System.nanoTime());
        meta.setHeir(new Heir("Основатель", HeroClass.WARRIOR, Ability.DASH));
    }

    public void startRun() {
        depth = 1;
        runGold = 0;
        runSeed = GameRandom.derive(meta.masterSeed(), "run", meta.generation()).nextLong();
    }

    /** Завершение забега: золото уходит в казну, фиксируется достигнутая глубина. */
    public void finishRun() {
        meta.depositRunGold(runGold, balance);
        meta.recordDepth(depth);
    }

    public void dispose() {
        batch.dispose();
        shapes.dispose();
        font.dispose();
        titleFont.dispose();
    }
}
