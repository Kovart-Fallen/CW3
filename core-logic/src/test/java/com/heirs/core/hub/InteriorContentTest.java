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
    void everyShopInterior_hasSpawnExitNpcAndFurniture() {
        for (String shopId : SHOPS) {
            InteriorMap interior = loadInterior(shopId);

            assertThat(interior.map().width()).as(shopId).isEqualTo(20);
            assertThat(interior.map().height()).as(shopId).isEqualTo(12);
            assertThat(interior.spawn()).as(shopId).isEqualTo(new Point(10, 9));
            assertThat(interior.exit()).as(shopId).isEqualTo(new Point(10, 11));
            assertThat(interior.npcCell()).as(shopId).isEqualTo(new Point(10, 3));
            assertThat(interior.npcId()).as(shopId).isEqualTo(shopId);
            assertThat(interior.props()).as(shopId).isNotEmpty();
            assertThat(interior.map().isSolid(10, 11))
                    .as(shopId + ": дверь должна быть проходимой").isFalse();
            assertThat(InteriorMap.validate(interior.map())).as(shopId).isEmpty();
        }
    }

    @Test
    void shopFurniture_usesKnownSpritesAndChoosesTypicalKinds() {
        assertThat(loadInterior("blacksmith").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("anvil", "counter");
        assertThat(loadInterior("alchemist").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("cauldron", "potion_shelf", "counter");
        assertThat(loadInterior("keeper").props())
                .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                .contains("bookshelf", "cabinet", "counter");

        for (String shopId : SHOPS) {
            assertThat(loadInterior(shopId).props())
                    .extracting(prop -> prop.property(InteriorMap.PROP_KIND))
                    .allMatch(kind -> List.of("anvil", "counter", "cauldron", "potion_shelf",
                            "bookshelf", "cabinet").contains(kind));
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
