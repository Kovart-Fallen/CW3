package com.heirs.core.map;

/** Файл карты (TMX) повреждён или не соответствует ожидаемому формату. */
public final class MapFormatException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public MapFormatException(String message) {
        super(message);
    }

    public MapFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
