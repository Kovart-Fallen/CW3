package com.heirs.core.replay;

/** Ошибка чтения или воспроизведения реплея. */
public final class ReplayException extends IllegalArgumentException {

    private static final long serialVersionUID = 1L;

    public ReplayException(String message) {
        super(message);
    }

    public ReplayException(String message, Throwable cause) {
        super(message, cause);
    }
}
