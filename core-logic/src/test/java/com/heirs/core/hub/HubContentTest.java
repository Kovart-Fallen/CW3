package com.heirs.core.hub;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dialogue.DialogueLoader;
import com.heirs.core.dialogue.DialogueTree;
import com.heirs.core.dialogue.DialogueValidator;
import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import com.heirs.core.map.TmxMapParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** Контентные проверки реальных assets: hub.tmx и все dialogues/*.json (этап 8 плана). */
class HubContentTest {

    private static MapData loadHub() {
        try (InputStream in = HubContentTest.class.getResourceAsStream("/maps/hub.tmx")) {
            assertThat(in).as("asset /maps/hub.tmx").isNotNull();
            return TmxMapParser.parse(in);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static Path dialogueDirectory() {
        Path fromModule = Path.of("..", "assets", "dialogues");
        if (Files.isDirectory(fromModule)) {
            return fromModule;
        }
        return Path.of("assets", "dialogues");
    }

    @Test
    void allDialogueFiles_loadAndValidate_andIdsMatchNames() throws IOException {
        Path directory = dialogueDirectory();
        assertThat(directory).isDirectory();

        try (Stream<Path> files = Files.list(directory)) {
            List<Path> jsonFiles = files
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .sorted()
                    .toList();
            assertThat(jsonFiles).isNotEmpty();
            for (Path file : jsonFiles) {
                String json = Files.readString(file, StandardCharsets.UTF_8);
                DialogueTree tree = new DialogueLoader().load(json);
                String expectedId = file.getFileName().toString().replaceFirst("\\.json$", "");
                assertThat(tree.id()).as("dialogue id in %s", file).isEqualTo(expectedId);
                assertThat(DialogueValidator.validate(tree)).isEmpty();
            }
        }
    }

    @Test
    void everyNpcIdFromHub_hasADialogueFile() throws IOException {
        HubWorld hub = new HubWorld(loadHub());
        Path directory = dialogueDirectory();

        assertThat(hub.npcs().values())
                .containsExactlyInAnyOrder("blacksmith", "alchemist", "keeper");
        for (String npcId : hub.npcs().values()) {
            Path file = directory.resolve(npcId + ".json");
            assertThat(file).as("dialogue for npcId=%s", npcId).exists();
            DialogueTree tree = new DialogueLoader()
                    .load(Files.readString(file, StandardCharsets.UTF_8));
            assertThat(tree.id()).isEqualTo(npcId);
        }
    }

    @Test
    void realHub_hasExpectedSpawnNpcsAndPortal() {
        MapData map = loadHub();
        HubWorld hub = new HubWorld(map);

        assertThat(hub.spawn()).isEqualTo(new Point(20, 15));
        assertThat(hub.heroPosition()).isEqualTo(hub.spawn());
        assertThat(hub.npcs().keySet())
                .containsExactlyInAnyOrder(new Point(6, 11), new Point(15, 19), new Point(28, 11));
        assertThat(hub.portalTargetAt(new Point(36, 10))).contains("dungeon");
        assertThat(hub.portalTarget()).isEmpty();
        assertThat(hub.shopAt(new Point(7, 11))).contains("blacksmith");
        assertThat(hub.shopAt(new Point(16, 19))).contains("alchemist");
        assertThat(hub.shopAt(new Point(29, 11))).contains("keeper");
        assertThat(hub.shopAt(new Point(20, 15))).isEmpty();
        assertThat(hub.zones()).extracting(HubZone::name)
                .containsExactlyInAnyOrder(
                        "Ночная улица", "Кузница", "Алхимическая лавка",
                        "Архив наследников", "Портал в подземелье");
    }

    @Test
    void realHub_zonesCoverCanonicalNpcAreas() {
        HubWorld hub = new HubWorld(loadHub());

        assertThat(hub.zoneAt(new Point(6, 11))).map(HubZone::name).contains("Кузница");
        assertThat(hub.zoneAt(new Point(15, 19))).map(HubZone::name)
                .contains("Алхимическая лавка");
        assertThat(hub.zoneAt(new Point(28, 11))).map(HubZone::name)
                .contains("Архив наследников");
        assertThat(hub.zoneAt(new Point(20, 15))).map(HubZone::name).contains("Ночная улица");
        assertThat(hub.zoneAt(new Point(36, 10))).map(HubZone::name)
                .contains("Портал в подземелье");
    }

    @Test
    void realHub_hasExternalShopProps() {
        MapData map = loadHub();
        var props = map.objectsOfType("prop");

        assertThat(props).hasSize(6);
        assertThat(props).extracting(prop -> prop.property("kind"))
                .containsExactlyInAnyOrder(
                        "anvil", "counter", "cauldron", "potion_shelf",
                        "bookshelf", "cabinet");
        for (var prop : props) {
            assertThat(map.isSolid(map.tileX(prop), map.tileY(prop)))
                    .as("prop %s at %s,%s", prop.name(), map.tileX(prop), map.tileY(prop))
                    .isTrue();
        }
    }

    @Test
    void allUpgradeReferencesInDialogues_areKnownTypes() throws IOException {
        Path directory = dialogueDirectory();
        Set<String> names;
        try (Stream<Path> files = Files.list(directory)) {
            names = files
                    .filter(path -> path.getFileName().toString().endsWith(".json"))
                    .map(path -> {
                        try {
                            return Files.readString(path, StandardCharsets.UTF_8);
                        } catch (IOException e) {
                            throw new java.io.UncheckedIOException(e);
                        }
                    })
                    .collect(Collectors.toSet());
        }

        for (String json : names) {
            // Загрузчик проверяет buy:, cost: и level: и отвергает неизвестные UpgradeType.
            new DialogueLoader().load(json);
        }
    }
}
