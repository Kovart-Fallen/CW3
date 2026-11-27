package com.heirs.game.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.heirs.core.dialogue.DialogueChoice;
import com.heirs.core.dialogue.DialogueSession;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.meta.MetaProgress;
import com.heirs.game.GameContext;
import java.util.List;
import java.util.Map;

/**
 * Общая панель диалога для хаба и интерьеров: портрет, реплика и варианты ответов.
 * Экран владеет панелью и решает, когда двигать героя; здесь только ввод и отрисовка.
 */
public final class DialogueOverlay {

    private static final float PANEL_Y = 20f;
    private static final float PANEL_HEIGHT = 240f;
    private static final float CHOICE_HEIGHT = 30f;
    private static final float CHOICE_GAP = 8f;
    private static final float PANEL_MARGIN = 20f;

    private final GameContext ctx;
    private final Map<String, TextureRegion> portraits;

    private DialogueSession session;
    private String npcId;
    private int selected;

    public DialogueOverlay(GameContext ctx, Map<String, TextureRegion> portraits) {
        this.ctx = ctx;
        this.portraits = Map.copyOf(portraits);
    }

    public boolean isOpen() {
        return session != null;
    }

    public void open(DialogueTree tree, String npcId, MetaProgress meta) {
        session = new DialogueSession(tree, meta);
        this.npcId = npcId;
        selected = 0;
    }

    public void close() {
        session = null;
        npcId = null;
    }

    /** Обрабатывает клавиатуру и мышь; координаты указателя — в UI-единицах. */
    public void handleInput(float width, float mouseX, float mouseY) {
        if (session == null) {
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            close();
            return;
        }
        List<DialogueChoice> choices = session.availableChoices();
        if (choices.isEmpty()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                    || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                close();
            }
            return;
        }
        float choicesX = choiceX(width);
        float choicesWidth = choiceWidth(width);
        for (int i = 0; i < choices.size(); i++) {
            if (UiLayout.contains(mouseX, mouseY, choicesX, choiceY(i),
                    choicesWidth, CHOICE_HEIGHT)) {
                selected = i;
                if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
                    choose(i);
                    return;
                }
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP)) {
            selected = (selected + choices.size() - 1) % choices.size();
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN)) {
            selected = (selected + 1) % choices.size();
        }
        for (int i = 0; i < 9 && i < choices.size(); i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                choose(i);
                return;
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            choose(selected);
        }
    }

    /** Рисует панель в UI-координатах; вызывать внутри {@code batch.begin/end}. */
    public void draw(float width) {
        if (session == null) {
            return;
        }
        var node = session.currentNode();
        float portraitSize = portraitSize(width);
        float portraitX = 34f;
        float portraitY = PANEL_Y + PANEL_HEIGHT - portraitSize - 18f;
        float textX = textX(width);
        float choicesX = choiceX(width);
        float choicesWidth = choiceWidth(width);
        float textWidth = choicesX - textX - 24f;

        ctx.ui.panel(ctx.batch, PANEL_MARGIN, PANEL_Y,
                width - PANEL_MARGIN * 2f, PANEL_HEIGHT);
        ctx.ui.slot(ctx.batch, portraitX, portraitY, portraitSize);
        TextureRegion portrait = npcId == null ? null : portraits.get(npcId);
        if (portrait != null) {
            ctx.batch.setColor(Color.WHITE);
            ctx.batch.draw(portrait, portraitX + 10f, portraitY + 10f,
                    portraitSize - 20f, portraitSize - 20f);
        } else {
            ctx.ui.icon(ctx.batch, "talk", portraitX + 16f, portraitY + 16f,
                    portraitSize - 32f);
        }
        if (node.isPresent()) {
            ctx.font.setColor(UiSkin.GOLD);
            ctx.font.draw(ctx.batch, node.get().speaker(), textX, PANEL_Y + PANEL_HEIGHT - 28f);
            ctx.font.setColor(Color.WHITE);
            ctx.font.draw(ctx.batch, session.text(), textX, PANEL_Y + PANEL_HEIGHT - 58f,
                    textWidth, Align.left, true);
        }
        List<String> choices = session.availableChoiceTexts();
        if (choices.isEmpty()) {
            ctx.smallFont.setColor(UiSkin.MUTED);
            ctx.smallFont.draw(ctx.batch, "Enter/ЛКМ — закрыть",
                    0, PANEL_Y + 22f, width, Align.center, false);
            return;
        }
        for (int i = 0; i < choices.size(); i++) {
            boolean active = i == selected;
            ctx.ui.button(ctx.batch, ctx.font, choicesX, choiceY(i),
                    choicesWidth, CHOICE_HEIGHT,
                    (i + 1) + ". " + choices.get(i), null,
                    active ? UiSkin.ButtonStyle.HOVER : UiSkin.ButtonStyle.NORMAL);
        }
        ctx.smallFont.setColor(UiSkin.MUTED);
        ctx.smallFont.draw(ctx.batch, "Esc — закрыть · цифры или мышь — выбрать",
                0, PANEL_Y + 22f, width, Align.center, false);
        ctx.font.setColor(Color.WHITE);
    }

    private void choose(int index) {
        session.choose(index);
        ctx.save();
        selected = 0;
    }

    static float portraitSize(float width) {
        return Math.min(112f, Math.max(76f, width * 0.09f));
    }

    static float textX(float width) {
        return 34f + portraitSize(width) + 20f;
    }

    static float choiceWidth(float width) {
        return Math.min(560f, Math.max(280f, (width - PANEL_MARGIN * 2f) * 0.40f));
    }

    static float choiceX(float width) {
        return width - 44f - choiceWidth(width);
    }

    static float choiceY(int index) {
        float top = PANEL_Y + PANEL_HEIGHT - 28f - index * (CHOICE_HEIGHT + CHOICE_GAP);
        return top - CHOICE_HEIGHT;
    }
}
