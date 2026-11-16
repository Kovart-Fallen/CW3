package com.heirs.core.dialogue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Структурная проверка диалога (ТЗ, FR-DLG-05). Пустой результат — диалог корректен. */
public final class DialogueValidator {

    private DialogueValidator() {
    }

    public static List<String> validate(DialogueTree tree) {
        List<String> errors = new ArrayList<>();

        if (!tree.nodes().containsKey(tree.start())) {
            errors.add("start node '" + tree.start() + "' does not exist");
            return errors;                         // дальше проверять нечего
        }

        // 1. все ссылки next существуют, условия/действия/плейсхолдеры известны,
        //    в каждом непустом узле есть вариант без условия (FR-DLG-05, ТЗ 7.2)
        for (DialogueNode node : tree.nodes().values()) {
            if (node.id() == null || node.id().isBlank()) {
                errors.add("node with blank id");
            }
            if (node.speaker() == null || node.speaker().isBlank()) {
                errors.add("node '" + node.id() + "': speaker is required");
            }
            if (node.text() == null || node.text().isBlank()) {
                errors.add("node '" + node.id() + "': text must not be null or blank");
            } else {
                DialogueText.validate(node.text())
                        .ifPresent(error -> errors.add("node '" + node.id() + "': " + error));
            }
            boolean hasUnconditional = false;
            for (DialogueChoice c : node.choices()) {
                if (c.next() != null && !tree.nodes().containsKey(c.next())) {
                    errors.add("node '" + node.id() + "': choice leads to unknown node '" + c.next() + "'");
                }
                if (c.condition() == null) {
                    hasUnconditional = true;
                } else {
                    ConditionEvaluator.validate(c.condition())
                            .ifPresent(error -> errors.add("node '" + node.id() + "': " + error));
                }
                ActionExecutor.validate(c.action())
                        .ifPresent(error -> errors.add("node '" + node.id() + "': " + error));
                if (c.text() == null || c.text().isBlank()) {
                    errors.add("node '" + node.id() + "': choice text must not be null or blank");
                } else {
                    DialogueText.validate(c.text())
                            .ifPresent(error -> errors.add("node '" + node.id() + "': " + error));
                }
            }
            if (!node.choices().isEmpty() && !hasUnconditional) {
                errors.add("node '" + node.id() + "': no unconditional choice (player can be trapped)");
            }
        }

        // 2. все узлы достижимы из стартового
        Set<String> reachable = new HashSet<>();
        ArrayDeque<String> queue = new ArrayDeque<>();
        queue.add(tree.start());
        reachable.add(tree.start());
        while (!queue.isEmpty()) {
            DialogueNode node = tree.nodes().get(queue.poll());
            for (DialogueChoice c : node.choices()) {
                if (c.next() != null && tree.nodes().containsKey(c.next()) && reachable.add(c.next())) {
                    queue.add(c.next());
                }
            }
        }
        for (String id : new TreeSet<>(tree.nodes().keySet())) {
            if (!reachable.contains(id)) {
                errors.add("node '" + id + "' is unreachable");
            }
        }

        // 3. из каждого достижимого узла можно выйти из диалога (нет «ловушек»)
        Set<String> canEnd = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (DialogueNode node : tree.nodes().values()) {
                if (canEnd.contains(node.id())) {
                    continue;
                }
                boolean ends = node.isTerminal();
                for (DialogueChoice c : node.choices()) {
                    if (c.next() == null || canEnd.contains(c.next())) {
                        ends = true;
                    }
                }
                if (ends) {
                    canEnd.add(node.id());
                    changed = true;
                }
            }
        }
        for (String id : new TreeSet<>(reachable)) {
            if (!canEnd.contains(id)) {
                errors.add("node '" + id + "' has no way to finish the dialogue");
            }
        }
        return errors;
    }
}
