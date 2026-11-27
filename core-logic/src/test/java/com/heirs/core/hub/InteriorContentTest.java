package com.heirs.core.hub;

import static org.assertj.core.api.Assertions.assertThat;

import com.heirs.core.dungeon.Point;
import com.heirs.core.map.MapData;
import com.heirs.core.map.TmxMapParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Контентные проверки интерьеров лавок и их триггеров в реальном hub.tmx. */
class InteriorContentTest {

    private static final List<String> SHOPS = List.of("blacksmith", "alchemist", "keeper");
    private static final List<String> PROP_KINDS = List.of(
            "anvil", "cauldron", "potion_shelf", "bookshelf", "cabinet", "counter",
            "table", "stool", "barrel", "chest", "armor", "weapon_rack",
            "crystal_ball", "shelf", "bookshelf2", "bookshelf3", "bookshelf4",
            "table_cloth", "forge");

    private record Expected(int width, int height, Point spawn, Point exit, Point npc) {
    }

    private static final Map<String, Expected> EXPECTED = Map.of(
            "blacksmith", new Expected(22, 14,
                    new Point(10, 11), new Point(10, 13), new Point(7, 4)),
            "alchemist", new Expected(20, 13,
                    new Point(10, 10), new Point(10, 12), new Point(10, 6)),
            "keeper", new Expected(24, 14,
                    new Point(12, 11), new Point(12, 13), new Point(12, 5)));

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
    void everyShopInterior_hasItsOwnLayoutAndFurniture() {
        for (String shopId : SHOPS) {
            Expected expected = EXPECTED.get(shopId);
            InteriorMap interior = loadInterior(shopId);

            assertThat(interior.map().width()).as(shopId).isEqualTo(expected.width());
            assertThat(interior.map().height()).as(shopId).isEqualTo(expected.height());
            assertThat(interior.spawn()).as(shopId).isEqualTo(expected.spawn());
            assertThat(interior.exit()).as(shopId).isEqualTo(expected.exit());
            assertThat(interior.npcCell()).as(shopId).isEqualTo(expected.npc());
            assertThat(interior.npcId()).as(shopId).isEqualTo(shopId);
            assertThat(interior.props()).as(shopId).hasSizeGreaterThan(20);
            assertThat(interior.map().isSolid(interior.exit().x(), interior.exit().y()))
                    .as(shopId + ": дверь должна быть проходимой").isFalse();
            assertThat(InteriorMap.validate(interior.map())).as(shopId).isEmpty();
        }
    }

    @Test
    void shopFurniture_usesKnownSpritesAndChoosesTypicalKinds() {
        assertThat(loadInterior("blacksmith").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("forge", "anvil", "armor", "weapon_rack", "counter");
        assertThat(loadInterior("alchemist").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("cauldron", "potion_shelf", "crystal_ball", "table_cloth", "counter");
        assertThat(loadInterior("keeper").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("bookshelf", "bookshelf2", "bookshelf3", "bookshelf4",
                        "shelf", "counter", "table_cloth");

        for (String shopId : SHOPS) {
            assertThat(loadInterior(shopId).props())
                    .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                    .allMatch(PROP_KINDS::contains);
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
