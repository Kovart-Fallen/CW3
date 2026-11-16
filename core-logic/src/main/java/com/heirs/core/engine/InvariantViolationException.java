package com.heirs.core.engine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Нарушение одного или нескольких инвариантов состояния (ТЗ, раздел 9.3). */
public final class InvariantViolationException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    private final ArrayList<String> violations;

    public InvariantViolationException(List<String> violations) {
        super("invariant violation: " + String.join("; ", violations));
        this.violations = new ArrayList<>(violations);
    }

    /** Все найденные нарушения, а не только первое. */
    public List<String> violations() {
        return Collections.unmodifiableList(violations);
    }
}
