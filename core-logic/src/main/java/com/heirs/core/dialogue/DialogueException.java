package com.heirs.core.dialogue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Диалог не загружен: ошибки структуры, условий, действий или плейсхолдеров. */
public final class DialogueException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    private final ArrayList<String> errors;

    public DialogueException(String message) {
        super(message);
        this.errors = new ArrayList<>(List.of(message));
    }

    public DialogueException(String message, Throwable cause) {
        super(message, cause);
        this.errors = new ArrayList<>(List.of(message));
    }

    public DialogueException(List<String> errors) {
        super("invalid dialogue: " + String.join("; ", errors));
        this.errors = new ArrayList<>(errors);
    }

    public List<String> errors() {
        return Collections.unmodifiableList(errors);
    }
}
