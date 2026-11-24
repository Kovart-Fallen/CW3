package com.heirs.core.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class TmxMapParserTest {

    private static MapData loadHub() {
        try (InputStream in = TmxMapParserTest.class.getResourceAsStream("/maps/hub.tmx")) {
            assertNotNull(in, "assets/maps/hub.tmx must be on the test classpath");
            return TmxMapParser.parse(in);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static MapData parse(String xml) {
        return TmxMapParser.parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)));
    }

    private static String mapWith(String layerData, int w, int h) {
        return "<map width=\"" + w + "\" height=\"" + h + "\" tilewidth=\"16\" tileheight=\"16\">"
                + "<layer name=\"ground\" width=\"" + w + "\" height=\"" + h + "\">"
                + layerData + "</layer></map>";
    }

    // ---------- реальный файл хаба ----------

    @Test
    void hubMap_hasExpectedDimensionsAndLayers() {
        MapData hub = loadHub();
        assertEquals(40, hub.width());
        assertEquals(28, hub.height());
        assertEquals(16, hub.tileWidth());
        assertTrue(hub.hasLayer("ground"));
        assertTrue(hub.hasLayer("decor"));
        assertTrue(hub.hasLayer("collision"));
    }

    @Test
    void hubMap_hasSpawnThreeNpcsPortalAndZones() {
        MapData hub = loadHub();
        assertEquals(1, hub.objectsOfType("spawn").size());
        assertEquals(3, hub.objectsOfType("npc").size());
        assertEquals(1, hub.objectsOfType("portal").size());
        assertEquals(5, hub.objectsOfType("zone").size());
    }

    @Test
    void hubMap_passesContractValidation() {
        assertEquals(java.util.List.of(), HubMapValidator.validate(loadHub()));
    }

    @Test
    void hubMap_borderIsSolid_andSpawnIsNot() {
        MapData hub = loadHub();
        assertTrue(hub.isSolid(0, 0));
        assertTrue(hub.isSolid(39, 27));
        assertTrue(hub.isSolid(-1, 5));
        MapObject spawn = hub.objectsOfType("spawn").get(0);
        assertTrue(!hub.isSolid(hub.tileX(spawn), hub.tileY(spawn)));
    }

    // ---------- некорректный ввод ----------

    @Test
    void validMinimalMap_isParsed() {
        MapData m = parse(mapWith("<data encoding=\"csv\">1,0,\n0,2</data>", 2, 2));
        assertEquals(1, m.gid("ground", 0, 0));
        assertEquals(2, m.gid("ground", 1, 1));
    }

    @Test
    void emptyInput_isRejected() {
        assertThrows(MapFormatException.class, () -> parse(""));
    }

    @Test
    void notXml_isRejected() {
        assertThrows(MapFormatException.class, () -> parse("hello, this is not xml"));
    }

    @Test
    void wrongRootElement_isRejected() {
        assertThrows(MapFormatException.class, () -> parse("<tileset/>"));
    }

    @Test
    void missingSizeAttribute_isRejected() {
        assertThrows(MapFormatException.class, () -> parse("<map height=\"2\" tilewidth=\"16\" tileheight=\"16\"/>"));
    }

    @Test
    void nonCsvEncoding_isRejected() {
        String xml = mapWith("<data encoding=\"base64\">AAAA</data>", 2, 2);
        MapFormatException e = assertThrows(MapFormatException.class, () -> parse(xml));
        assertTrue(e.getMessage().contains("CSV"));
    }

    @Test
    void wrongCellCount_isRejected() {
        assertThrows(MapFormatException.class,
                () -> parse(mapWith("<data encoding=\"csv\">1,1,1</data>", 2, 2)));
    }

    @Test
    void nonNumericCell_isRejected() {
        assertThrows(MapFormatException.class,
                () -> parse(mapWith("<data encoding=\"csv\">1,x,1,1</data>", 2, 2)));
    }

    @Test
    void doctype_isRejected_xxeProtection() {
        String xml = "<?xml version=\"1.0\"?><!DOCTYPE map [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>"
                + "<map width=\"1\" height=\"1\" tilewidth=\"16\" tileheight=\"16\"/>";
        assertThrows(MapFormatException.class, () -> parse(xml));
    }

    @Test
    void objectType_isReadFromClassOrTypeAttribute() {
        String xml = "<map width=\"1\" height=\"1\" tilewidth=\"16\" tileheight=\"16\"><objectgroup>"
                + "<object id=\"1\" class=\"npc\" x=\"1\" y=\"1\"/>"
                + "<object id=\"2\" type=\"portal\" x=\"1\" y=\"1\"/></objectgroup></map>";
        MapData m = parse(xml);
        assertEquals(1, m.objectsOfType("npc").size());
        assertEquals(1, m.objectsOfType("portal").size());
    }
}
