package com.heirs.game.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.flow.GamePhase;
import com.heirs.core.meta.Heir;
import com.heirs.game.HeirsGame;
import com.heirs.game.ui.Labels;
import com.heirs.game.ui.UiLayout;
import com.heirs.game.ui.UiSkin;
import java.util.List;

/** Выбор наследника (FR-HRS-03, FR-HRS-04): пропустить выбор нельзя. Клавиши 1..N или мышь. */
public final class HeirSelectScreen extends BaseScreen {

    private static final float CARD_WIDTH = 680f;
    private static final float CARD_HEIGHT = 92f;
    private static final float CARD_GAP = 12f;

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
        hovered = -1;
        for (int i = 0; i < offer.size(); i++) {
            if (UiLayout.contains(mouse.x, mouse.y, cardX(w), cardTop(i, h) - CARD_HEIGHT,
                    CARD_WIDTH, CARD_HEIGHT)) {
                hovered = i;
            }
        }
        if (hovered >= 0 && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            chooseHeir(hovered);
            return;
        }
        clear(0.05f, 0.07f, 0.10f);
        drawUi(() -> {
            ctx.ui.background(ctx.batch, w, h);
            ctx.ui.panel(ctx.batch, w / 2f - 300f, h * 0.76f, 600f, 88f);
            ctx.titleFont.setColor(UiSkin.GOLD);
            ctx.titleFont.draw(ctx.batch, "Выберите наследника", 0, h * 0.84f, w, Align.center, false);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Клавиши 1–3 или мышь", 0, h * 0.78f, w, Align.center, false);
            for (int i = 0; i < offer.size(); i++) {
                drawCard(i, w, h);
            }
            ctx.ui.panel(ctx.batch, w / 2f - 330f, 24f, 660f, 30f);
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Наследник определяет класс, способность и черту",
                    0, 46f, w, Align.center, false);
            ctx.font.setColor(Color.WHITE);
        });
    }

    private void drawCard(int index, float width, float height) {
        Heir heir = offer.get(index);
        float x = cardX(width);
        float y = cardTop(index, height) - CARD_HEIGHT;
        ctx.ui.button(ctx.batch, x, y, CARD_WIDTH, CARD_HEIGHT,
                index == hovered ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
        ctx.ui.icon(ctx.batch, classIcon(heir), x + 18f, y + 22f, 48f);
        ctx.font.setColor(index == hovered ? UiSkin.GOLD : Color.WHITE);
        ctx.font.draw(ctx.batch, (index + 1) + ". " + heir.name() + " — "
                + Labels.heroClass(heir.heroClass()), x + 84f, y + 62f);
        ctx.smallFont.setColor(UiSkin.MUTED);
        ctx.smallFont.draw(ctx.batch, "Способность: " + Labels.ability(heir.ability()),
                x + 84f, y + 38f);
        ctx.smallFont.draw(ctx.batch, "Черта: " + Labels.trait(heir.trait()),
                x + 84f, y + 20f);
        ctx.font.setColor(Color.WHITE);
    }

    private static float cardX(float width) {
        return width / 2f - CARD_WIDTH / 2f;
    }

    private static float cardTop(int index, float height) {
        return height * 0.64f - index * (CARD_HEIGHT + CARD_GAP);
    }

    private static String classIcon(Heir heir) {
        return switch (heir.heroClass()) {
            case WARRIOR -> "sword";
            case ARCHER -> "bow";
            case MAGE -> "staff";
        };
    }

    private void chooseHeir(int index) {
        ctx.session.chooseHeir(index);
        ctx.save();
        game.goTo(GamePhase.HUB);
    }
}
