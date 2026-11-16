package com.heirs.core.dialogue;

/**
 * Вариант ответа игрока.
 *
 * @param text      текст варианта (поддерживает плейсхолдеры, см. ТЗ 7.2)
 * @param next      id следующего узла; {@code null} — диалог завершается
 * @param condition условие показа варианта или {@code null} (всегда доступен)
 * @param action    действие при выборе или {@code null}
 */
public record DialogueChoice(String text, String next, String condition, String action) {
}
