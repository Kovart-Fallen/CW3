package com.heirs.core.replay;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;
import com.heirs.core.meta.Ability;
import com.heirs.core.meta.Heir;
import com.heirs.core.meta.HeirTrait;
import com.heirs.core.meta.HeroClass;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Загрузчик golden-реплеев из JSON (ТЗ, 7.4). */
public final class ReplayLoader {

    private static final Gson GSON = new GsonBuilder().create();

    public Replay load(String json) {
        Objects.requireNonNull(json, "json");
        ReplayDto dto;
        try {
            dto = GSON.fromJson(json, ReplayDto.class);
        } catch (JsonParseException e) {
            throw new ReplayException("invalid replay JSON", e);
        }
        if (dto == null) {
            throw new ReplayException("invalid replay JSON");
        }
        try {
            return toReplay(dto);
        } catch (RuntimeException e) {
            throw new ReplayException("invalid replay structure: " + e.getMessage(), e);
        }
    }

    public Replay load(Reader reader) {
        Objects.requireNonNull(reader, "reader");
        ReplayDto dto;
        try {
            dto = GSON.fromJson(reader, ReplayDto.class);
        } catch (JsonParseException e) {
            throw new ReplayException("invalid replay JSON", e);
        }
        if (dto == null) {
            throw new ReplayException("invalid replay JSON");
        }
        try {
            return toReplay(dto);
        } catch (RuntimeException e) {
            throw new ReplayException("invalid replay structure: " + e.getMessage(), e);
        }
    }

    public Replay load(InputStream input) throws IOException {
        Objects.requireNonNull(input, "input");
        return load(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    private static Replay toReplay(ReplayDto dto) {
        if (dto.formatVersion == null
                || dto.name == null
                || dto.seed == null
                || dto.depth == null
                || dto.heir == null
                || dto.commands == null
                || dto.expectedHash == null) {
            throw new IllegalArgumentException("missing required fields");
        }
        if (dto.heir.name == null || dto.heir.name.isBlank()) {
            throw new IllegalArgumentException("missing heir name");
        }
        HeroClass heroClass;
        Ability ability;
        HeirTrait trait;
        try {
            heroClass = HeroClass.valueOf(dto.heir.heroClass);
            ability = Ability.valueOf(dto.heir.ability);
            trait = dto.heir.trait == null ? HeirTrait.NONE : HeirTrait.valueOf(dto.heir.trait);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("invalid heir class, ability or trait", e);
        }
        Heir heir = new Heir(dto.heir.name, heroClass, ability, trait);
        List<String> commands = new ArrayList<>();
        for (String command : dto.commands) {
            if (command == null) {
                throw new IllegalArgumentException("command must not be null");
            }
            commands.add(command);
        }
        return new Replay(
                dto.formatVersion,
                dto.name,
                dto.seed,
                dto.depth,
                heir,
                commands,
                dto.expectedHash);
    }

    private static final class ReplayDto {
        Integer formatVersion;
        String name;
        Long seed;
        Integer depth;
        HeirDto heir;
        List<String> commands;
        String expectedHash;
    }

    private static final class HeirDto {
        String name;
        @SerializedName("class")
        String heroClass;
        String ability;
        String trait;
    }
}
