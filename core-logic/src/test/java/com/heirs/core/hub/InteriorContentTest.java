package com.heirs.core.hub;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import com.heirs.core.map.TmxMapParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Контентные проверки трёх разных интерьеров лавок и их триггеров в реальном hub.tmx. */
class InteriorContentTest {

    /** Ожидаемая раскладка: размер, появление, выход, место NPC и предметы с коллизией. */
    private record Layout(int width, int height, Point spawn, Point exit, Point npc,
                          List<String> propKinds) {
    }

    private static final Map<String, Layout> LAYOUTS = Map.of(
            "blacksmith", new Layout(20, 13, new Point(10, 11), new Point(10, 12),
                    new Point(10, 4), List.of("anvil")),
            "alchemist", new Layout(18, 11, new Point(9, 9), new Point(9, 10),
                    new Point(8, 4), List.of("cauldron", "cauldron")),
            "keeper", new Layout(22, 11, new Point(10, 9), new Point(10, 10),
                    new Point(10, 2), List.of()));

    private static MapData load(String resource) {
        try (InputStream in = InteriorContentTest.class.getResourceAsStream(resource)) {
            assertThat(in).as("asset %s", resource).isNotNull();
            return TmxMapParser.parse(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static InteriorMap loadInterior(String shopId) {
        return new InteriorMap(load("/maps/shops/" + shopId + ".tmx"));
    }

    @Test
    void everyShopInterior_matchesItsDesignedLayout() {
        for (Map.Entry<String, Layout> entry : LAYOUTS.entrySet()) {
            String shopId = entry.getKey();
            Layout layout = entry.getValue();
            InteriorMap interior = loadInterior(shopId);

            assertThat(interior.map().width()).as(shopId).isEqualTo(layout.width());
            assertThat(interior.map().height()).as(shopId).isEqualTo(layout.height());
            assertThat(interior.spawn()).as(shopId).isEqualTo(layout.spawn());
            assertThat(interior.exit()).as(shopId).isEqualTo(layout.exit());
            assertThat(interior.npcCell()).as(shopId).isEqualTo(layout.npc());
            assertThat(interior.npcId()).as(shopId).isEqualTo(shopId);
            assertThat(interior.props())
                    .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                    .containsExactlyInAnyOrderElementsOf(layout.propKinds());
            assertThat(interior.map().isSolid(layout.exit().x(), layout.exit().y()))
                    .as(shopId + ": дверь должна быть проходимой").isFalse();
            assertThat(InteriorMap.validate(interior.map())).as(shopId).isEmpty();
        }
    }

    @Test
    void shopInteriors_areNotIdenticalTemplates() {
        assertThat(LAYOUTS.values().stream().map(Layout::width).distinct().count())
                .as("разные комнаты — разные размеры").isGreaterThan(1);
        assertThat(loadInterior("keeper").props()).isEmpty();
        assertThat(loadInterior("alchemist").props()).hasSize(2);
    }

    @Test
    void rawTmx_hasNoTrailingCommaInCsv_likeTiledWrites() throws IOException {
        for (String shopId : LAYOUTS.keySet()) {
            String resource = "/maps/shops/" + shopId + ".tmx";
            try (InputStream in = InteriorContentTest.class.getResourceAsStream(resource)) {
                assertThat(in).as("asset %s", resource).isNotNull();
                String xml = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                assertThat(xml).as("%s: Tiled считает запятую перед </data> повреждением",
                        shopId).doesNotContainPattern(",\\s*</data>");
            }
        }
    }

    @Test
    void hubTriggers_pointToExistingInteriors_andStandNextToTheirNpc() {
        HubWorld hub = new HubWorld(load("/maps/hub.tmx"));

        assertThat(hub.shops()).containsOnly(
                Map.entry(new Point(7, 11), "blacksmith"),
                Map.entry(new Point(16, 19), "alchemist"),
                Map.entry(new Point(29, 11), "keeper"));
        for (Map.Entry<Point, String> shop : hub.shops().entrySet()) {
            Point trigger = shop.getKey();
            String shopId = shop.getValue();
            assertThat(loadInterior(shopId).npcId()).isEqualTo(shopId);
            assertThat(hub.map().isSolid(trigger.x(), trigger.y()))
                    .as(shopId + ": триггер должен быть проходимым").isFalse();
            assertThat(hub.npcs().keySet())
                    .as(shopId + ": NPC должен стоять рядом с дверью")
                    .anyMatch(npc -> npc.manhattan(trigger) == 1);
        }
    }
}
