package com.heirs.core.dialogue;

import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.util.Objects;
import java.util.Optional;

/**
 * Проверка условий вариантов диалога (ТЗ, FR-DLG-03):
 * {@code canAfford:<UPGRADE>}, {@code notMaxed:<UPGRADE>}, {@code flag:<name>}, {@code !flag:<name>}.
 */
public final class ConditionEvaluator {

    private ConditionEvaluator() {
    }

    /** true, если условие выполнено; {@code null} значит «без условия». */
    public static boolean isSatisfied(String condition, MetaProgress meta) {
        Objects.requireNonNull(meta, "meta");
        if (condition == null) {
            return true;
        }
        if (condition.startsWith("!flag:")) {
            return !meta.hasFlag(argument(condition, "!flag:"));
        }
        if (condition.startsWith("flag:")) {
            return meta.hasFlag(argument(condition, "flag:"));
        }
        if (condition.startsWith("canAfford:")) {
            return meta.canAfford(upgrade(argument(condition, "canAfford:")));
        }
        if (condition.startsWith("notMaxed:")) {
            return meta.notMaxed(upgrade(argument(condition, "notMaxed:")));
        }
        throw new IllegalArgumentException("unknown condition: " + condition);
    }

    /** Возвращает описание ошибки для загрузчика или пустой Optional. */
    public static Optional<String> validate(String condition) {
        if (condition == null) {
            return Optional.empty();
        }
        try {
            if (condition.startsWith("!flag:")) {
                argument(condition, "!flag:");
            } else if (condition.startsWith("flag:")) {
                argument(condition, "flag:");
            } else if (condition.startsWith("canAfford:")) {
                upgrade(argument(condition, "canAfford:"));
            } else if (condition.startsWith("notMaxed:")) {
                upgrade(argument(condition, "notMaxed:"));
            } else {
                return Optional.of("unknown condition: " + condition);
            }
            return Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.of("unknown condition: " + condition + " (" + e.getMessage() + ")");
        }
    }

    private static String argument(String condition, String prefix) {
        String value = condition.substring(prefix.length());
        if (value.isBlank() || value.contains(":")) {
            throw new IllegalArgumentException("invalid condition argument: " + condition);
        }
        return value;
    }

    private static UpgradeType upgrade(String name) {
        try {
            return UpgradeType.valueOf(name);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown upgrade: " + name, e);
        }
    }
}
