package com.heirs.game.hub;

import java.util.Optional;

/** Лавки хаба: отображаемое имя, NPC, карта интерьера и её размер в клетках. */
public enum ShopType {

    BLACKSMITH("blacksmith", "Кузница", "Кузнец",
            "maps/shops/blacksmith.tmx", 22, 14),
    ALCHEMIST("alchemist", "Алхимическая лавка", "Алхимик",
            "maps/shops/alchemist.tmx", 20, 13),
    KEEPER("keeper", "Архив наследников", "Хранитель рода",
            "maps/shops/keeper.tmx", 24, 14);

    private static final int TILE = 16;

    private final String id;
    private final String displayName;
    private final String npcName;
    private final String mapPath;
    private final int mapWidth;
    private final int mapHeight;

    ShopType(String id, String displayName, String npcName,
             String mapPath, int mapWidth, int mapHeight) {
        this.id = id;
        this.displayName = displayName;
        this.npcName = npcName;
        this.mapPath = mapPath;
        this.mapWidth = mapWidth;
        this.mapHeight = mapHeight;
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public String npcName() {
        return npcName;
    }

    public String mapPath() {
        return mapPath;
    }

    public int mapWidth() {
        return mapWidth;
    }

    public int mapHeight() {
        return mapHeight;
    }

    public float worldWidth() {
        return mapWidth * TILE;
    }

    public float worldHeight() {
        return mapHeight * TILE;
    }

    /** Поиск лавки по идентификатору из объекта {@code shop} карты хаба. */
    public static Optional<ShopType> fromId(String id) {
        for (ShopType shop : values()) {
            if (shop.id.equals(id)) {
                return Optional.of(shop);
            }
        }
        return Optional.empty();
    }
}
