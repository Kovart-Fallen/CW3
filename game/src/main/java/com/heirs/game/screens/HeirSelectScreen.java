package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirGenerator;
import com.heirs.core.rng.GameRandom;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.Labels;
import java.util.List;

/** Выбор наследника (FR-HRS-03, FR-HRS-04): пропустить выбор нельзя. Клавиши 1..N. */
public final class HeirSelectScreen extends BaseScreen {

    private final List<Heir> offer;

    public HeirSelectScreen(HeirsGame game) {
        super(game, 640, 360);
        GameRandom rnd = GameRandom.derive(ctx.meta.masterSeed(), "heirs", ctx.meta.generation());
        offer = new HeirGenerator().generate(rnd, ctx.meta.heirChoices(ctx.balance));
    }

    @Override
    public void render(float delta) {
        for (int i = 0; i < offer.size(); i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                ctx.meta.setHeir(offer.get(i));
                ctx.meta.advanceGeneration();
                game.goTo(GamePhase.HUB);
                return;
            }
        }
        clear(0.05f, 0.07f, 0.10f);
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Выберите наследника", 0, h * 0.8f, w, Align.center, false);
            for (int i = 0; i < offer.size(); i++) {
                Heir heir = offer.get(i);
                String line = (i + 1) + ". " + heir.name() + " — " + Labels.heroClass(heir.heroClass())
                        + ", " + Labels.ability(heir.ability());
                ctx.font.draw(ctx.batch, line, 0, h * 0.6f - i * 36f, w, Align.center, false);
            }
        });
    }
}
