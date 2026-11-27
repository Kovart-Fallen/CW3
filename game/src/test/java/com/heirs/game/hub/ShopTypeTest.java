package com.heirs.game.hub;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ShopTypeTest {

    @Test
    void everyShop_hasUniqueIdNameAndMap() {
        Set<String> ids = new HashSet<>();
        Set<String> maps = new HashSet<>();
        for (ShopType shop : ShopType.values()) {
            assertThat(shop.id()).isNotBlank();
            assertThat(shop.displayName()).isNotBlank();
            assertThat(shop.npcName()).isNotBlank();
            assertThat(shop.mapPath()).startsWith("maps/shops/").endsWith(".tmx");
            assertThat(shop.mapWidth()).isPositive();
            assertThat(shop.mapHeight()).isPositive();
            assertThat(shop.worldWidth()).isEqualTo(shop.mapWidth() * 16f);
            assertThat(shop.worldHeight()).isEqualTo(shop.mapHeight() * 16f);
            assertThat(ids.add(shop.id())).as("id %s", shop.id()).isTrue();
            assertThat(maps.add(shop.mapPath())).as("map %s", shop.mapPath()).isTrue();
        }
    }

    @Test
    void fromId_findsKnownShopsAndRejectsUnknown() {
        assertThat(ShopType.fromId("blacksmith")).contains(ShopType.BLACKSMITH);
        assertThat(ShopType.fromId("alchemist")).contains(ShopType.ALCHEMIST);
        assertThat(ShopType.fromId("keeper")).contains(ShopType.KEEPER);
        assertThat(ShopType.fromId("tavern")).isEmpty();
        assertThat(ShopType.fromId(null)).isEmpty();
        assertThat(ShopType.fromId("")).isEmpty();
    }
}
