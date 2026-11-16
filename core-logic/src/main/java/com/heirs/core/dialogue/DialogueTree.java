package com.heirs.core.dialogue;

import java.util.Map;
import java.util.Objects;

/** Дерево (на деле — граф) диалога одного NPC. */
public record DialogueTree(String id, String start, Map<String, DialogueNode> nodes) {

    public DialogueTree {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(start, "start");
        nodes = Map.copyOf(nodes);
    }
}
