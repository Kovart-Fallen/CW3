package com.heirs.game.hub;

import java.util.Optional;

/** Лавки хаба: отображаемое имя, NPC и карта интерьера. */
public enum ShopType {

    BLACKSMITH("blacksmith", "Кузница", "Кузнец", "maps/shops/blacksmith.tmx"),
    ALCHEMIST("alchemist", "Алхимическая лавка", "Алхимик", "maps/shops/alchemist.tmx"),
    KEEPER("keeper", "Архив наследников", "Хранитель рода", "maps/shops/keeper.tmx");

    private final String id;
    private final String displayName;
    private final String npcName;
    private final String mapPath;

    ShopType(String id, String displayName, String npcName, String mapPath) {
        this.id = id;
        this.displayName = displayName;
        this.npcName = npcName;
        this.mapPath = mapPath;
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
