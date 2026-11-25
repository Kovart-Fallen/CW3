package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.Heir;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.Labels;
import com.heirs.game.ui.MenuHit;
import java.util.List;

/** Выбор наследника (FR-HRS-03, FR-HRS-04): пропустить выбор нельзя. Клавиши 1..N или мышь. */
public final class HeirSelectScreen extends BaseScreen {

    private static final float ROW_SPACING = 36f;

    private final List<Heir> offer;
    private int hovered = -1;

    public HeirSelectScreen(HeirsGame game) {
        super(game, 640, 360);
        offer = ctx.session.heirOffers();
        if (offer.isEmpty()) {
            throw new IllegalStateException("heir selection requires a generated offer");
        }
    }

    @Override
    public void render(float delta) {
        for (int i = 0; i < offer.size(); i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                chooseHeir(i);
                return;
            }
        }
        float w = uiViewport.getWorldWidth();
        float h = uiViewport.getWorldHeight();
        var mouse = pointerUi();
        hovered = MenuHit.rowAt(
                mouse.x, mouse.y, w, h * 0.6f, ROW_SPACING, ROW_SPACING, offer.size());
        if (hovered >= 0 && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            chooseHeir(hovered);
            return;
        }
        clear(0.05f, 0.07f, 0.10f);
        drawUi(() -> {
            ctx.font.setColor(Color.WHITE);
            ctx.titleFont.draw(ctx.batch, "Выберите наследника", 0, h * 0.8f, w, Align.center, false);
            for (int i = 0; i < offer.size(); i++) {
                Heir heir = offer.get(i);
                String line = (i + 1) + ". " + heir.name() + " — " + Labels.heroClass(heir.heroClass())
                        + ", " + Labels.ability(heir.ability())
                        + ", черта: " + Labels.trait(heir.trait());
                ctx.font.setColor(i == hovered ? Color.GOLD : Color.WHITE);
                ctx.font.draw(ctx.batch, line, 0, h * 0.6f - i * ROW_SPACING, w, Align.center, false);
            }
        });
    }

    private void chooseHeir(int index) {
        ctx.session.chooseHeir(index);
        ctx.save();
        game.goTo(GamePhase.HUB);
    }
}
