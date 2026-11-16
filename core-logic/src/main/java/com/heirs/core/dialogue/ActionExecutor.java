package com.heirs.core.dialogue;

import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.PurchaseResult;
import com.heirs.core.meta.UpgradeType;
import java.util.Objects;
import java.util.Optional;

/**
 * Действия при выборе варианта (ТЗ, FR-DLG-04): {@code buy:<UPGRADE>} и {@code setFlag:<name>}.
 */
public final class ActionExecutor {

    private ActionExecutor() {
    }

    /** Выполняет действие; {@code null} — действий нет. При покупке возвращает успех операции. */
    public static boolean execute(String action, MetaProgress meta) {
        Objects.requireNonNull(meta, "meta");
        if (action == null) {
            return true;
        }
        if (action.startsWith("buy:")) {
            return meta.purchase(upgrade(argument(action, "buy:"))) == PurchaseResult.OK;
        }
        if (action.startsWith("setFlag:")) {
            meta.setFlag(argument(action, "setFlag:"));
            return true;
        }
        throw new IllegalArgumentException("unknown action: " + action);
    }

    /** Возвращает описание ошибки для загрузчика или пустой Optional. */
    public static Optional<String> validate(String action) {
        if (action == null) {
            return Optional.empty();
        }
        try {
            if (action.startsWith("buy:")) {
                upgrade(argument(action, "buy:"));
            } else if (action.startsWith("setFlag:")) {
                argument(action, "setFlag:");
            } else {
                return Optional.of("unknown action: " + action);
            }
            return Optional.empty();
        } catch (IllegalArgumentException e) {
            return Optional.of("unknown action: " + action + " (" + e.getMessage() + ")");
        }
    }

    private static String argument(String action, String prefix) {
        String value = action.substring(prefix.length());
        if (value.isBlank() || value.contains(":")) {
            throw new IllegalArgumentException("invalid action argument: " + action);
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
