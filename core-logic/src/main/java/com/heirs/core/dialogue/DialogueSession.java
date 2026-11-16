package com.heirs.core.dialogue;

import com.heirs.core.meta.MetaProgress;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Сеанс диалога (FR-DLG-02..04): текущий узел, доступные с учётом условий варианты,
 * выполнение действий, подстановка плейсхолдеров и завершение.
 *
 * <p>Индексы {@link #choose(int)} относятся к списку {@link #availableChoices()}, а не к
 * исходному JSON: скрытые условием варианты не сдвигают выбор игрока.
 */
public final class DialogueSession {

    private final DialogueTree tree;
    private final MetaProgress meta;

    private DialogueNode current;
    private boolean finished;

    public DialogueSession(DialogueTree tree, MetaProgress meta) {
        this.tree = Objects.requireNonNull(tree, "tree");
        this.meta = Objects.requireNonNull(meta, "meta");
        List<String> errors = DialogueValidator.validate(tree);
        if (!errors.isEmpty()) {
            throw new DialogueException(errors);
        }
        current = tree.nodes().get(tree.start());
        finished = current.isTerminal();
    }

    public String dialogueId() {
        return tree.id();
    }

    public Optional<DialogueNode> currentNode() {
        return Optional.ofNullable(current);
    }

    public boolean isFinished() {
        return finished;
    }

    /** Текущая реплика с подставленными значениями. */
    public String text() {
        if (current == null) {
            throw new IllegalStateException("dialogue is finished");
        }
        return DialogueText.render(current.text(), meta);
    }

    /** Варианты, прошедшие проверку условий, в порядке JSON. */
    public List<DialogueChoice> availableChoices() {
        if (current == null || finished && current.isTerminal()) {
            return List.of();
        }
        List<DialogueChoice> available = new ArrayList<>();
        for (DialogueChoice choice : current.choices()) {
            if (ConditionEvaluator.isSatisfied(choice.condition(), meta)) {
                available.add(choice);
            }
        }
        return List.copyOf(available);
    }

    /** Тексты доступных вариантов с подставленными плейсхолдерами. */
    public List<String> availableChoiceTexts() {
        return availableChoices().stream()
                .map(choice -> DialogueText.render(choice.text(), meta))
                .toList();
    }

    /**
     * Выбирает доступный вариант, выполняет его действие и переходит к следующему узлу.
     * {@code next: null} или конечный узел завершают диалог.
     */
    public void choose(int index) {
        if (current == null || finished) {
            throw new IllegalStateException("dialogue is finished");
        }
        List<DialogueChoice> available = availableChoices();
        if (index < 0 || index >= available.size()) {
            throw new IllegalArgumentException("choice index out of range: " + index);
        }
        DialogueChoice choice = available.get(index);
        if (choice.action() != null && !ActionExecutor.execute(choice.action(), meta)) {
            throw new IllegalStateException("dialogue action failed: " + choice.action());
        }
        if (choice.next() == null) {
            current = null;
            finished = true;
            return;
        }
        current = tree.nodes().get(choice.next());
        finished = current.isTerminal();
    }
}
