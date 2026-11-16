package com.heirs.core.save;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.SerializedName;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeroClass;
import com.heirs.core.meta.MetaProgress;
import com.heirs.core.meta.UpgradeType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Clock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.LongSupplier;

/**
 * JSON-хранилище мета-прогресса (ТЗ, раздел 7.3 и FR-SAV-01..05).
 *
 * <p>Запись атомарна: JSON пишется в {@code meta.json.tmp}, затем перемещается на место
 * {@code meta.json}. Битый или неподдерживаемый файл переименовывается в
 * {@code meta.json.corrupt-<время>} и заменяется исключением {@link SaveException}; время
 * приходит через внедрённый {@link Clock}, а не из системных вызовов в core-logic.
 */
public final class JsonSaveRepository implements SaveRepository {

    public static final String FILE_NAME = "meta.json";
    public static final String TEMP_FILE_NAME = "meta.json.tmp";
    public static final String BACKUP_FILE_NAME = "meta.json.bak";
    public static final int FORMAT_VERSION = 1;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path directory;
    private final LongSupplier timeSource;

    public JsonSaveRepository(Path directory, Clock clock) {
        this.directory = Objects.requireNonNull(directory, "directory");
        Objects.requireNonNull(clock, "clock");
        this.timeSource = clock::millis;
    }

    /** Тестовый конструктор: время как функция миллисекунд. */
    JsonSaveRepository(Path directory, LongSupplier timeSource) {
        this.directory = Objects.requireNonNull(directory, "directory");
        this.timeSource = Objects.requireNonNull(timeSource, "timeSource");
    }

    @Override
    public boolean exists() {
        return Files.isRegularFile(file());
    }

    @Override
    public Optional<MetaProgress> load() {
        Path file = file();
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new SaveException("Не удалось прочитать сохранение " + file, e);
        }
        try {
            SaveDto dto = GSON.fromJson(json, SaveDto.class);
            return Optional.of(toMeta(dto));
        } catch (RuntimeException e) {
            Path quarantined = quarantine(file);
            throw new SaveException(
                    "Сохранение повреждено и перемещено в " + quarantined.getFileName(), e);
        }
    }

    @Override
    public void save(MetaProgress progress) {
        Objects.requireNonNull(progress, "progress");
        if (progress.heir() == null) {
            throw new SaveException("Нельзя сохранить прогресс без наследника");
        }
        Path temp = directory.resolve(TEMP_FILE_NAME);
        try {
            Files.createDirectories(directory);
            Files.deleteIfExists(temp);
            String json = GSON.toJson(toDto(progress));
            Files.writeString(
                    temp,
                    json,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            replace(temp, file());
        } catch (IOException e) {
            throw new SaveException("Не удалось записать сохранение " + file(), e);
        }
    }

    @Override
    public void backup() {
        Path file = file();
        if (!Files.isRegularFile(file)) {
            return;
        }
        Path backup = directory.resolve(BACKUP_FILE_NAME);
        Path temp = directory.resolve(BACKUP_FILE_NAME + ".tmp");
        try {
            Files.copy(file, temp, StandardCopyOption.REPLACE_EXISTING);
            replace(temp, backup);
        } catch (IOException e) {
            throw new SaveException("Не удалось создать резервную копию " + backup, e);
        }
    }

    private static void replace(Path source, Path target) throws IOException {
        try {
            Files.move(
                    source,
                    target,
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private Path quarantine(Path file) {
        String base = FILE_NAME + ".corrupt-" + timeSource.getAsLong();
        Path target = directory.resolve(base);
        int suffix = 1;
        while (Files.exists(target)) {
            target = directory.resolve(base + "-" + suffix++);
        }
        try {
            Files.move(file, target, StandardCopyOption.REPLACE_EXISTING);
            return target;
        } catch (IOException e) {
            throw new SaveException("Не удалось переместить повреждённое сохранение " + file, e);
        }
    }

    private Path file() {
        return directory.resolve(FILE_NAME);
    }

    private static SaveDto toDto(MetaProgress progress) {
        SaveDto dto = new SaveDto();
        dto.formatVersion = FORMAT_VERSION;
        dto.masterSeed = progress.masterSeed();
        dto.gold = progress.gold();
        dto.generation = progress.generation();
        dto.bestDepth = progress.bestDepth();
        Heir heir = progress.heir();
        dto.heir = new HeirDto();
        dto.heir.name = heir.name();
        dto.heir.heroClass = heir.heroClass().name();
        dto.heir.ability = heir.ability().name();
        dto.upgrades = new LinkedHashMap<>();
        for (UpgradeType type : UpgradeType.values()) {
            dto.upgrades.put(type.name(), progress.level(type));
        }
        dto.flags = new ArrayList<>(progress.flags());
        return dto;
    }

    private static MetaProgress toMeta(SaveDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("save is empty");
        }
        if (dto.formatVersion == null || dto.formatVersion != FORMAT_VERSION) {
            throw new IllegalArgumentException("unsupported formatVersion: " + dto.formatVersion);
        }
        if (dto.masterSeed == null
                || dto.gold == null
                || dto.generation == null
                || dto.bestDepth == null) {
            throw new IllegalArgumentException("missing required fields");
        }
        if (dto.heir == null || dto.heir.name == null || dto.heir.name.isBlank()) {
            throw new IllegalArgumentException("missing heir");
        }
        HeroClass heroClass;
        Ability ability;
        try {
            heroClass = HeroClass.valueOf(dto.heir.heroClass);
            ability = Ability.valueOf(dto.heir.ability);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invalid heir class or ability", e);
        }
        Heir heir = new Heir(dto.heir.name, heroClass, ability);

        Map<UpgradeType, Integer> levels = new EnumMap<>(UpgradeType.class);
        if (dto.upgrades != null) {
            for (Map.Entry<String, Integer> entry : dto.upgrades.entrySet()) {
                if (entry.getKey() == null || entry.getValue() == null) {
                    throw new IllegalArgumentException("invalid upgrade entry");
                }
                UpgradeType type;
                try {
                    type = UpgradeType.valueOf(entry.getKey());
                } catch (IllegalArgumentException e) {
                    throw new IllegalArgumentException("unknown upgrade: " + entry.getKey(), e);
                }
                levels.put(type, entry.getValue());
            }
        }
        Set<String> flags = new TreeSet<>();
        if (dto.flags != null) {
            for (String flag : dto.flags) {
                if (flag == null) {
                    throw new IllegalArgumentException("flag must not be null");
                }
                flags.add(flag);
            }
        }
        return MetaProgress.restore(
                dto.masterSeed,
                dto.gold,
                dto.generation,
                dto.bestDepth,
                heir,
                levels,
                flags);
    }

    private static final class SaveDto {
        Integer formatVersion;
        Long masterSeed;
        Integer gold;
        Integer generation;
        Integer bestDepth;
        HeirDto heir;
        Map<String, Integer> upgrades;
        List<String> flags;
    }

    private static final class HeirDto {
        String name;
        @SerializedName("class")
        String heroClass;
        String ability;
    }
}
