package com.heirs.core.dialogue;

import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Подстановка плейсхолдеров диалога (ТЗ, FR-DLG-04): {@code {gold}}, {@code {generation}},
 * {@code {bestDepth}}, {@code {cost:<UPGRADE>}} и {@code {level:<UPGRADE>}}.
 */
public final class DialogueText {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}]+)}");

    private DialogueText() {
    }

    /** Подставляет значения из текущей меты; неизвестный плейсхолдер — ошибка. */
    public static String render(String text, MetaProgress meta) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(meta, "meta");
        Optional<String> error = validate(text);
        if (error.isPresent()) {
            throw new IllegalArgumentException(error.get());
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        StringBuilder result = new StringBuilder(text.length() + 16);
        int last = 0;
        while (matcher.find()) {
            result.append(text, last, matcher.start());
            result.append(resolve(matcher.group(1), meta));
            last = matcher.end();
        }
        result.append(text, last, text.length());
        return result.toString();
    }

    /** Возвращает описание ошибки для загрузчика или пустой Optional. */
    public static Optional<String> validate(String text) {
        if (text == null) {
            return Optional.of("text must not be null");
        }
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            try {
                resolveName(matcher.group(1));
            } catch (IllegalArgumentException e) {
                return Optional.of("unknown placeholder: " + matcher.group(1));
            }
        }
        String withoutPlaceholders = matcher.replaceAll("");
        if (withoutPlaceholders.contains("{") || withoutPlaceholders.contains("}")) {
            return Optional.of("malformed placeholder in text: " + text);
        }
        return Optional.empty();
    }

    private static String resolve(String key, MetaProgress meta) {
        String name = resolveName(key);
        return switch (name) {
            case "gold" -> Integer.toString(meta.gold());
            case "generation" -> Integer.toString(meta.generation());
            case "bestDepth" -> Integer.toString(meta.bestDepth());
            default -> {
                int colon = name.indexOf(':');
                UpgradeType type = upgrade(name.substring(colon + 1));
                yield colon >= 0 && name.startsWith("cost:")
                        ? Integer.toString(meta.nextCost(type))
                        : Integer.toString(meta.level(type));
            }
        };
    }

    /** Проверяет имя плейсхолдера и возвращает его нормализованный вид. */
    private static String resolveName(String key) {
        if (key.equals("gold") || key.equals("generation") || key.equals("bestDepth")) {
            return key;
        }
        if (key.startsWith("cost:")) {
            upgrade(key.substring("cost:".length()));
            return key;
        }
        if (key.startsWith("level:")) {
            upgrade(key.substring("level:".length()));
            return key;
        }
        throw new IllegalArgumentException("unknown placeholder: " + key);
    }

    private static UpgradeType upgrade(String name) {
        try {
            return UpgradeType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown upgrade in placeholder: " + name, e);
        }
    }
}
