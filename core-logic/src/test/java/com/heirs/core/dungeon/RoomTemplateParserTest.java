package com.heirs.core.dungeon;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.heirs.core.map.MapFormatException;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class RoomTemplateParserTest {

    private final RoomTemplateParser parser = new RoomTemplateParser();

    @Test
    void parsesSevenBySevenTemplate() {
        RoomTemplate template = parser.parse("room-7x7", resource("/rooms/room-7x7.tmx"));

        assertThat(template.name()).isEqualTo("room-7x7");
        assertThat(template.width()).isEqualTo(7);
        assertThat(template.height()).isEqualTo(7);
        assertThat(template.doors()).containsExactlyInAnyOrder(
                new Point(0, 3), new Point(6, 3));
        assertThat(template.enemySlots()).containsExactlyInAnyOrder(
                new Point(2, 2), new Point(4, 4));
        assertThat(template.chestSlots()).containsExactly(new Point(3, 5));
        assertThat(template.isWalkable(0, 3)).as("дверь проходима").isTrue();
        assertThat(template.isWalkable(6, 3)).as("дверь проходима").isTrue();
        assertThat(template.isWalkable(0, 0)).as("рамка — стена").isFalse();
        assertThat(template.isWalkable(3, 3)).as("центр проходим").isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"room-7x7.tmx", "room-9x9.tmx", "room-11x7.tmx"})
    void everyBundledTemplateParsesAndValidates(String file) {
        RoomTemplate template = parser.parse(file, resource("/rooms/" + file));

        RoomTemplateValidator.validate(template, 11);

        assertThat(template.doors()).isNotEmpty();
        assertThat(template.doors()).allMatch(template::isBoundary);
        assertThat(template.doors()).allMatch(template::isWalkable);
        for (Point slot : template.enemySlots()) {
            assertThat(template.isWalkable(slot)).isTrue();
        }
        for (Point slot : template.chestSlots()) {
            assertThat(template.isWalkable(slot)).isTrue();
        }
    }

    @Test
    void missingFloorLayer_isRejected() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <map width="3" height="3" tilewidth="16" tileheight="16">
                  <layer name="collision" width="3" height="3">
                    <data encoding="csv">0,0,0,0,0,0,0,0,0</data>
                  </layer>
                </map>
                """;

        assertThatThrownBy(() -> parser.parse("broken", stream(xml)))
                .isInstanceOf(MapFormatException.class)
                .hasMessageContaining("floor");
    }

    @Test
    void missingCollisionLayer_isRejected() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <map width="3" height="3" tilewidth="16" tileheight="16">
                  <layer name="floor" width="3" height="3">
                    <data encoding="csv">0,0,0,0,0,0,0,0,0</data>
                  </layer>
                </map>
                """;

        assertThatThrownBy(() -> parser.parse("broken", stream(xml)))
                .isInstanceOf(MapFormatException.class)
                .hasMessageContaining("collision");
    }

    @Test
    void objectOutsideTemplate_isRejected() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <map width="3" height="3" tilewidth="16" tileheight="16">
                  <layer name="floor" width="3" height="3">
                    <data encoding="csv">0,0,0,0,1,0,0,0,0</data>
                  </layer>
                  <layer name="collision" width="3" height="3">
                    <data encoding="csv">0,0,0,0,0,0,0,0,0</data>
                  </layer>
                  <objectgroup name="markers">
                    <object id="1" name="door" type="door" x="48" y="16"/>
                  </objectgroup>
                </map>
                """;

        assertThatThrownBy(() -> parser.parse("broken", stream(xml)))
                .isInstanceOf(MapFormatException.class)
                .hasMessageContaining("outside");
    }

    @Test
    void objectWithNegativeCoordinate_isRejected() {
        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <map width="3" height="3" tilewidth="16" tileheight="16">
                  <layer name="floor" width="3" height="3">
                    <data encoding="csv">0,0,0,0,1,0,0,0,0</data>
                  </layer>
                  <layer name="collision" width="3" height="3">
                    <data encoding="csv">0,0,0,0,0,0,0,0,0</data>
                  </layer>
                  <objectgroup name="markers">
                    <object id="1" name="door" type="door" x="-8" y="16"/>
                  </objectgroup>
                </map>
                """;

        assertThatThrownBy(() -> parser.parse("broken", stream(xml)))
                .isInstanceOf(MapFormatException.class)
                .hasMessageContaining("outside");
    }

    private static InputStream resource(String path) {
        InputStream in = RoomTemplateParserTest.class.getResourceAsStream(path);
        assertThat(in).as("resource %s", path).isNotNull();
        return in;
    }

    private static InputStream stream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }
}
