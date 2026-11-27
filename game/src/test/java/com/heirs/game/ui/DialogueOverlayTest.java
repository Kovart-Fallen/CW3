package com.heirs.game.ui;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class DialogueOverlayTest {

    @ParameterizedTest
    @ValueSource(floats = {960f, 1024f, 1280f, 1600f, 1920f})
    void choicesStayInsidePanel_andDoNotOverlapPortraitText(float width) {
        float choicesX = DialogueOverlay.choiceX(width);
        float choicesWidth = DialogueOverlay.choiceWidth(width);

        assertThat(choicesX).isGreaterThan(DialogueOverlay.textX(width));
        assertThat(choicesX).isGreaterThanOrEqualTo(20f);
        assertThat(choicesX + choicesWidth).isLessThanOrEqualTo(width - 20f);
        assertThat(DialogueOverlay.choiceY(0)).isGreaterThan(DialogueOverlay.choiceY(1));
        assertThat(DialogueOverlay.choiceY(3)).isGreaterThan(20f);
    }

    @Test
    void portraitSize_isClampedForSmallAndLargeWindows() {
        assertThat(DialogueOverlay.portraitSize(320f)).isEqualTo(76f);
        assertThat(DialogueOverlay.portraitSize(1280f)).isBetween(76f, 112f);
        assertThat(DialogueOverlay.portraitSize(4000f)).isEqualTo(112f);
    }
}
