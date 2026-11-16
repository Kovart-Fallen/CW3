package com.heirs.core.dialogue;

import java.util.List;
import java.util.Objects;

/** Узел диалога: реплика NPC и варианты ответа. Узел без вариантов — конечный. */
public record DialogueNode(String id, String speaker, String text, List<DialogueChoice> choices) {

    public DialogueNode {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(text, "text");
        choices = choices == null ? List.of() : List.copyOf(choices);
    }

    public boolean isTerminal() {
        return choices.isEmpty();
    }
}
