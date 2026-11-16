package com.heirs.core.map;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Читает .tmx (Tiled) в {@link MapData} средствами JDK, без libGDX.
 *
 * <p>Поддерживается: тайловые слои с кодировкой CSV, объектные слои (точки и прямоугольники),
 * пользовательские свойства. У объекта тип читается из атрибута {@code class} (Tiled ≥ 1.9)
 * или {@code type} (старые версии). DOCTYPE запрещён (защита от XXE).
 */
public final class TmxMapParser {

    private static final long GID_MASK = 0x1FFFFFFFL;   // старшие биты — флаги отражения

    private TmxMapParser() {
    }

    public static MapData parse(InputStream in) {
        Document doc = readXml(in);
        Element map = doc.getDocumentElement();
        if (!"map".equals(map.getTagName())) {
            throw new MapFormatException("root element must be <map>, found <" + map.getTagName() + ">");
        }
        int width = intAttr(map, "width");
        int height = intAttr(map, "height");
        int tileWidth = intAttr(map, "tilewidth");
        int tileHeight = intAttr(map, "tileheight");

        Map<String, int[]> layers = new LinkedHashMap<>();
        List<MapObject> objects = new ArrayList<>();

        for (Element child : childElements(map)) {
            switch (child.getTagName()) {
                case "layer" -> {
                    String name = child.getAttribute("name");
                    layers.put(name, parseLayerData(child, name, width, height));
                }
                case "objectgroup" -> {
                    for (Element obj : childElements(child)) {
                        if ("object".equals(obj.getTagName())) {
                            objects.add(parseObject(obj));
                        }
                    }
                }
                default -> { /* tileset, properties и др. не нужны логике */ }
            }
        }
        return new MapData(width, height, tileWidth, tileHeight, layers, objects);
    }

    private static Document readXml(InputStream in) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            DocumentBuilder builder = f.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());   // без вывода в stderr; фатальные ошибки — исключения
            return builder.parse(in);
        } catch (SAXException | IOException e) {
            throw new MapFormatException("cannot read TMX: " + e.getMessage(), e);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("XML parser is misconfigured", e);
        }
    }

    private static int[] parseLayerData(Element layer, String name, int width, int height) {
        Element data = null;
        for (Element e : childElements(layer)) {
            if ("data".equals(e.getTagName())) {
                data = e;
            }
        }
        if (data == null) {
            throw new MapFormatException("layer '" + name + "' has no <data>");
        }
        String encoding = data.getAttribute("encoding");
        if (!"csv".equals(encoding)) {
            throw new MapFormatException("layer '" + name + "': only CSV encoding is supported, found '"
                    + encoding + "' (Tiled: Map Properties -> Tile Layer Format -> CSV)");
        }
        String text = data.getTextContent().trim();
        String[] parts = text.isEmpty() ? new String[0] : text.split("[,\\s]+");
        if (parts.length != width * height) {
            throw new MapFormatException("layer '" + name + "': expected " + (width * height)
                    + " cells, found " + parts.length);
        }
        int[] gids = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            try {
                gids[i] = (int) (Long.parseLong(parts[i]) & GID_MASK);
            } catch (NumberFormatException e) {
                throw new MapFormatException("layer '" + name + "': bad cell value '" + parts[i] + "'", e);
            }
        }
        return gids;
    }

    private static MapObject parseObject(Element obj) {
        String type = obj.hasAttribute("class") ? obj.getAttribute("class") : obj.getAttribute("type");
        Map<String, String> props = new HashMap<>();
        for (Element e : childElements(obj)) {
            if ("properties".equals(e.getTagName())) {
                for (Element p : childElements(e)) {
                    if ("property".equals(p.getTagName())) {
                        String value = p.hasAttribute("value") ? p.getAttribute("value") : p.getTextContent();
                        props.put(p.getAttribute("name"), value);
                    }
                }
            }
        }
        return new MapObject(
                intAttr(obj, "id"),
                obj.getAttribute("name"),
                type,
                doubleAttr(obj, "x", 0),
                doubleAttr(obj, "y", 0),
                doubleAttr(obj, "width", 0),
                doubleAttr(obj, "height", 0),
                props);
    }

    private static List<Element> childElements(Element parent) {
        List<Element> result = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e) {
                result.add(e);
            }
        }
        return result;
    }

    private static int intAttr(Element e, String name) {
        String v = e.getAttribute(name);
        if (v.isEmpty()) {
            throw new MapFormatException("<" + e.getTagName() + "> is missing attribute '" + name + "'");
        }
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException ex) {
            throw new MapFormatException("<" + e.getTagName() + "> attribute '" + name
                    + "' is not an integer: '" + v + "'", ex);
        }
    }

    private static double doubleAttr(Element e, String name, double fallback) {
        String v = e.getAttribute(name);
        if (v.isEmpty()) {
            return fallback;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException ex) {
            throw new MapFormatException("<" + e.getTagName() + "> attribute '" + name
                    + "' is not a number: '" + v + "'", ex);
        }
    }
}
