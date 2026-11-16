package com.heirs.core.dialogue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DialogueValidatorTest {

    private static DialogueChoice choice(String next) {
        return new DialogueChoice("...", next, null, null);
    }

    private static DialogueNode node(String id, DialogueChoice... choices) {
        return new DialogueNode(id, "NPC", "text", List.of(choices));
    }

    private static DialogueTree tree(String start, DialogueNode... nodes) {
        Map<String, DialogueNode> map = new java.util.HashMap<>();
        for (DialogueNode n : nodes) {
            map.put(n.id(), n);
        }
        return new DialogueTree("t", start, map);
    }

    @Test
    void validTree_hasNoErrors() {
        DialogueTree t = tree("a",
                node("a", choice("b"), choice(null)),
                node("b", choice("a")));
        assertEquals(List.of(), DialogueValidator.validate(t));
    }

    @Test
    void terminalNode_countsAsExit() {
        DialogueTree t = tree("a", node("a", choice("end")), node("end"));
        assertEquals(List.of(), DialogueValidator.validate(t));
    }

    @Test
    void missingStartNode_isReported() {
        List<String> errors = DialogueValidator.validate(tree("zzz", node("a")));
        assertEquals(1, errors.size());
        assertTrue(errors.get(0).contains("start node"));
    }

    @Test
    void unknownNext_isReported() {
        DialogueTree t = tree("a", node("a", choice("ghost"), choice(null)));
        assertTrue(DialogueValidator.validate(t).stream().anyMatch(e -> e.contains("unknown node 'ghost'")));
    }

    @Test
    void unreachableNode_isReported() {
        DialogueTree t = tree("a", node("a", choice(null)), node("island", choice(null)));
        assertTrue(DialogueValidator.validate(t).stream().anyMatch(e -> e.contains("'island' is unreachable")));
    }

    @Test
    void trapWithoutExit_isReported() {
        DialogueTree t = tree("a",
                node("a", choice("b"), choice(null)),
                node("b", choice("c")),
                node("c", choice("b")));
        List<String> errors = DialogueValidator.validate(t);
        assertTrue(errors.stream().anyMatch(e -> e.contains("'b' has no way to finish")));
        assertTrue(errors.stream().anyMatch(e -> e.contains("'c' has no way to finish")));
    }
}
