package com.heirs.game.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Нарезка листа hub_props.png: шесть авторских спрайтов и мебель Tiny Dungeon. */
public final class PropSprites {

    public static final List<String> KINDS = List.of(
            "anvil", "cauldron", "potion_shelf", "bookshelf", "cabinet", "counter",
            "table", "stool", "barrel", "chest", "armor", "weapon_rack",
            "crystal_ball", "shelf", "bookshelf2", "bookshelf3", "bookshelf4",
            "table_cloth", "forge");

    private PropSprites() {
    }

    public static Map<String, TextureRegion> regions(Texture sheet) {
        Map<String, TextureRegion> regions = new LinkedHashMap<>();
        for (int i = 0; i < KINDS.size(); i++) {
            regions.put(KINDS.get(i), new TextureRegion(sheet, i * 16, 0, 16, 16));
        }
        return Map.copyOf(regions);
    }
}
