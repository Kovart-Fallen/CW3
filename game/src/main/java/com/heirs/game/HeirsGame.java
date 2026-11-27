package com.heirs.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.heirs.core.flow.GamePhase;
import com.heirs.game.input.ScrollInput;
import com.heirs.game.screens.DungeonScreen;
import com.heirs.game.screens.HeirSelectScreen;
import com.heirs.game.screens.HubScreen;
import com.heirs.game.screens.InteriorScreen;
import com.heirs.game.screens.MainMenuScreen;
import com.heirs.game.screens.RunSummaryScreen;

/** Точка входа libGDX. Экран всегда соответствует текущему состоянию {@link GamePhase}. */
public class HeirsGame extends Game {

    private GameContext ctx;
    private final ScrollInput scrollInput = new ScrollInput();

    public GameContext ctx() {
        return ctx;
    }

    /** Накопленное колесо мыши; экран забирает значение раз в кадр. */
    public float consumeScroll() {
        return scrollInput.consumeY();
    }

    @Override
    public void create() {
        ctx = new GameContext();
        ctx.settings.applyDisplayMode();
        ctx.loadSaveAtStartup();
        Gdx.input.setInputProcessor(scrollInput);
        setScreen(new MainMenuScreen(this));
    }

    @Override
    public void render() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.F11)
                || ((Gdx.input.isKeyPressed(Input.Keys.ALT_LEFT)
                || Gdx.input.isKeyPressed(Input.Keys.ALT_RIGHT))
                && Gdx.input.isKeyJustPressed(Input.Keys.ENTER))) {
            ctx.settings.toggleFullscreen();
            ctx.settings.applyDisplayMode();
            return;
        }
        super.render();
    }

    /**
     * Единственный способ сменить экран. Фаза уже могла быть установлена действием сессии
     * (старт забега, итоги, выбор наследника); иначе переход проверяет автомат состояний.
     */
    public void goTo(GamePhase phase) {
        if (ctx.session == null) {
            throw new IllegalStateException("game session is not initialized");
        }
        if (ctx.session.phase() != phase) {
            ctx.session.transition(phase);
        }
        Screen old = getScreen();
        setScreen(createScreen(phase));
        scrollInput.reset();
        if (old != null) {
            old.dispose();
        }
    }

    private Screen createScreen(GamePhase phase) {
        return switch (phase) {
            case MAIN_MENU -> new MainMenuScreen(this);
            case HUB -> new HubScreen(this);
            case INTERIOR -> new InteriorScreen(this);
            case DUNGEON -> new DungeonScreen(this);
            case RUN_SUMMARY -> new RunSummaryScreen(this);
            case HEIR_SELECT -> new HeirSelectScreen(this);
            case DIALOGUE -> throw new UnsupportedOperationException("DialogueScreen — этап 8 плана");
        };
    }

    @Override
    public void dispose() {
        super.dispose();
        Screen current = getScreen();
        if (current != null) {
            current.dispose();
        }
        if (ctx != null) {
            ctx.dispose();
        }
    }
}
