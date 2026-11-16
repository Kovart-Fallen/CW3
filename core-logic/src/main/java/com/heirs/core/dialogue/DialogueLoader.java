package com.heirs.core.dialogue;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Загрузчик диалогов из JSON формата ТЗ 7.2 (FR-DLG-01). После разбора вызывается
 * {@link DialogueValidator}; ошибки условий, действий и плейсхолдеров также отвергают файл.
 */
public final class DialogueLoader {

    private static final Gson GSON = new GsonBuilder().create();

    public DialogueTree load(String json) {
        Objects.requireNonNull(json, "json");
        DialogueDto dto;
        try {
            dto = GSON.fromJson(json, DialogueDto.class);
        } catch (JsonParseException e) {
            throw new DialogueException("invalid dialogue JSON", e);
        }
        if (dto == null) {
            throw new DialogueException("invalid dialogue JSON");
        }
        DialogueTree tree;
        try {
            tree = toTree(dto);
        } catch (RuntimeException e) {
            throw new DialogueException("invalid dialogue structure: " + e.getMessage(), e);
        }
        List<String> errors = DialogueValidator.validate(tree);
        if (!errors.isEmpty()) {
            throw new DialogueException(errors);
        }
        return tree;
    }

    public DialogueTree load(Reader reader) {
        Objects.requireNonNull(reader, "reader");
        DialogueDto dto;
        try {
            dto = GSON.fromJson(reader, DialogueDto.class);
        } catch (JsonParseException e) {
            throw new DialogueException("invalid dialogue JSON", e);
        }
        if (dto == null) {
            throw new DialogueException("invalid dialogue JSON");
        }
        DialogueTree tree;
        try {
            tree = toTree(dto);
        } catch (RuntimeException e) {
            throw new DialogueException("invalid dialogue structure: " + e.getMessage(), e);
        }
        List<String> errors = DialogueValidator.validate(tree);
        if (!errors.isEmpty()) {
            throw new DialogueException(errors);
        }
        return tree;
    }

    public DialogueTree load(InputStream input) throws IOException {
        Objects.requireNonNull(input, "input");
        return load(new InputStreamReader(input, StandardCharsets.UTF_8));
    }

    private static DialogueTree toTree(DialogueDto dto) {
        if (dto.id == null || dto.start == null || dto.nodes == null) {
            throw new IllegalArgumentException("id, start and nodes are required");
        }
        Map<String, DialogueNode> nodes = new LinkedHashMap<>();
        for (Map.Entry<String, NodeDto> entry : dto.nodes.entrySet()) {
            String id = entry.getKey();
            NodeDto node = entry.getValue();
            if (node == null) {
                throw new IllegalArgumentException("node '" + id + "' is null");
            }
            List<DialogueChoice> choices = new ArrayList<>();
            if (node.choices != null) {
                for (ChoiceDto choice : node.choices) {
                    if (choice == null) {
                        throw new IllegalArgumentException("node '" + id + "' has null choice");
                    }
                    choices.add(new DialogueChoice(
                            choice.text, choice.next, choice.condition, choice.action));
                }
            }
            nodes.put(id, new DialogueNode(id, node.speaker, node.text, choices));
        }
        return new DialogueTree(dto.id, dto.start, nodes);
    }

    private static final class DialogueDto {
        String id;
        String start;
        Map<String, NodeDto> nodes;
    }

    private static final class NodeDto {
        String speaker;
        String text;
        List<ChoiceDto> choices;
    }

    private static final class ChoiceDto {
        String text;
        String next;
        String condition;
        String action;
    }
}
