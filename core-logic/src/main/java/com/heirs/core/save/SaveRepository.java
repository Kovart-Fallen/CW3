package com.heirs.core.save;

import com.heirs.core.meta.MetaProgress;
import java.util.Optional;

/**
 * Хранилище мета-сохранения. Контракт (ТЗ, FR-SAV-01..05):
 * <ul>
 *   <li>{@link #load()} возвращает пустой Optional, если сохранения нет;</li>
 *   <li>битый или неподдерживаемый файл НЕ приводит к падению: он переименовывается в
 *       {@code meta.json.corrupt-<время>}, а метод бросает {@link SaveException} с понятным
 *       сообщением (UI предлагает начать новую игру);</li>
 *   <li>{@link #save(MetaProgress)} пишет атомарно: во временный файл, затем перемещение.</li>
 * </ul>
 * Реализация (на Gson) — этап 7 плана. Каталог сохранений передаётся в конструктор реализации.
 */
public interface SaveRepository {

    Optional<MetaProgress> load();

    void save(MetaProgress progress);

    /** Есть ли на диске основной файл сохранения (валидность проверяется при загрузке). */
    boolean exists();

    /** Сохраняет текущий основной файл как {@code meta.json.bak}; если файла нет — ничего. */
    void backup();
}
