package com.heirs.core.dialogue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class DialogueLoaderTest {

    private static DialogueTree load(String id) {
        try (InputStream in = DialogueLoaderTest.class.getResourceAsStream("/dialogues/" + id + ".json")) {
            assertThat(in).as("asset /dialogues/%s.json", id).isNotNull();
            return new DialogueLoader().load(in);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static DialogueTree parse(String json) {
        return new DialogueLoader().load(json);
    }

    @Test
    void realAssets_loadAndValidate() {
        for (String id : List.of("blacksmith", "alchemist", "keeper")) {
            DialogueTree tree = load(id);
            assertThat(tree.id()).isEqualTo(id);
            assertThat(tree.nodes()).containsKey(tree.start());
            assertThat(DialogueValidator.validate(tree)).isEmpty();
        }
    }

    @Test
    void minimalValidDialogue_loads() {
        DialogueTree tree = parse("""
                {
                  "id": "mini",
                  "start": "a",
                  "nodes": {
                    "a": { "speaker": "NPC", "text": "Привет", "choices": [
                      { "text": "Уйти", "next": null }
                    ] }
                  }
                }
                """);

        assertThat(tree.id()).isEqualTo("mini");
        assertThat(tree.nodes().get("a").isTerminal()).isFalse();
        assertThat(tree.nodes().get("a").choices()).hasSize(1);
    }

    @Test
    void malformedOrEmptyJson_isRejected() {
        assertThatThrownBy(() -> parse("{not json"))
                .isInstanceOf(DialogueException.class);
        assertThatThrownBy(() -> parse("null"))
                .isInstanceOf(DialogueException.class);
        assertThatThrownBy(() -> parse("{}"))
                .isInstanceOf(DialogueException.class);
    }

    @Test
    void unknownConditionActionAndPlaceholder_areRejectedAtLoad() {
        String json = """
                {
                  "id": "bad",
                  "start": "a",
                  "nodes": {
                    "a": { "speaker": "NPC", "text": "{unknown}", "choices": [
                      { "text": "x", "next": null, "condition": "canAfford:LUCK", "action": "sell:ATK" }
                    ] }
                  }
                }
                """;

        assertThatThrownBy(() -> parse(json))
                .isInstanceOf(DialogueException.class)
                .satisfies(error -> assertThat(((DialogueException) error).errors())
                        .anyMatch(message -> message.contains("unknown placeholder"))
                        .anyMatch(message -> message.contains("unknown condition"))
                        .anyMatch(message -> message.contains("unknown action")));
    }

    @Test
    void nodeWithoutUnconditionalChoice_isRejected() {
        String json = """
                {
                  "id": "trap",
                  "start": "a",
                  "nodes": {
                    "a": { "speaker": "NPC", "text": "x", "choices": [
                      { "text": "x", "next": null, "condition": "flag:met_keeper" }
                    ] }
                  }
                }
                """;

        assertThatThrownBy(() -> parse(json))
                .isInstanceOf(DialogueException.class)
                .hasMessageContaining("no unconditional choice");
    }

    @Test
    void unknownNextNode_isRejected() {
        String json = """
                {
                  "id": "ghost",
                  "start": "a",
                  "nodes": {
                    "a": { "speaker": "NPC", "text": "x", "choices": [
                      { "text": "x", "next": "missing" }
                    ] }
                  }
                }
                """;

        assertThatThrownBy(() -> parse(json))
                .isInstanceOf(DialogueException.class)
                .hasMessageContaining("unknown node 'missing'");
    }

    @Test
    void readerOverload_acceptsUtf8() {
        DialogueTree tree = new DialogueLoader().load(new java.io.StringReader("""
                {"id":"r","start":"a","nodes":{"a":{"speaker":"НПС","text":"Привет"}}}
                """));

        assertThat(tree.nodes().get("a").isTerminal()).isTrue();
        assertThat(tree.nodes().get("a").speaker()).isEqualTo("НПС");
    }

    @Test
    void nonAsciiBytes_areDecodedAsUtf8() throws IOException {
        String json = "{\"id\":\"u\",\"start\":\"a\",\"nodes\":{\"a\":{\"speaker\":\"НПС\",\"text\":\"Привет\"}}}";
        try (InputStream in = new java.io.ByteArrayInputStream(
                json.getBytes(StandardCharsets.UTF_8))) {
            assertThat(new DialogueLoader().load(in).nodes().get("a").text()).isEqualTo("Привет");
        }
    }
}
