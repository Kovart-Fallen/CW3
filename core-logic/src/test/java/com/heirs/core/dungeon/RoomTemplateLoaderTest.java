package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import org.junit.jupiter.api.Test;

class RoomTemplateLoaderTest {

    @Test
    void loadBundled_readsAllTemplatesFromClasspath() {
        List<RoomTemplate> templates = RoomTemplateLoader.loadBundled();

        assertThat(templates).hasSize(3);
        assertThat(templates).extracting(RoomTemplate::name)
                .containsExactly("room-7x7", "room-9x9", "room-11x7");
        assertThat(templates).allMatch(template -> !template.doors().isEmpty());
    }

    @Test
    void missingResource_isReported() {
        assertThatThrownBy(() -> RoomTemplateLoader.load("rooms/missing.tmx"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("rooms/missing.tmx");
    }
}
