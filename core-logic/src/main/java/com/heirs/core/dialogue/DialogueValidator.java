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

        // 1. все ссылки next существуют
        for (DialogueNode node : tree.nodes().values()) {
            for (DialogueChoice c : node.choices()) {
                if (c.next() != null && !tree.nodes().containsKey(c.next())) {
                    errors.add("node '" + node.id() + "': choice leads to unknown node '" + c.next() + "'");
                }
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
