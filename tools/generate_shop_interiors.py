"""Генератор интерьеров лавок: 20×12, тайлсет Kenney Tiny Dungeon (CC0).

Индексы тайлов — 0-based в tilemap.png, в TMX записывается gid = index + 1.
"""
from pathlib import Path
from xml.sax.saxutils import escape

W, H = 20, 12
# Tiny Dungeon tile indices (0-based)
WALL_TOP = 57
WALL_SIDE = 57
FLOOR_A = 0
FLOOR_B = 0
DOOR = 45
WINDOW = 54
TORCH = 29
FIREPLACE = 41
TABLE = 72
SHELF = 91
CHEST = 66
BARREL = 63
ARMOR = 64
WEAPON_RACK = 76


def base_layers():
    ground = [[0] * W for _ in range(H)]
    decor = [[0] * W for _ in range(H)]
    collision = [[0] * W for _ in range(H)]
    for y in range(H):
        for x in range(W):
            if y == 0:
                ground[y][x] = WALL_TOP + 1
            elif y == H - 1 or x == 0 or x == W - 1:
                ground[y][x] = WALL_SIDE + 1
            else:
                ground[y][x] = (FLOOR_A if (x + y) % 2 == 0 else FLOOR_B) + 1
    # door at bottom center
    ground[H - 1][W // 2] = DOOR + 1
    for x in range(W):
        collision[0][x] = 1
        collision[H - 1][x] = 1
    for y in range(H):
        collision[y][0] = 1
        collision[y][W - 1] = 1
    collision[H - 1][W // 2] = 0
    return ground, decor, collision


def add_decor(decor, collision, tiles, blocked=True):
    for x, y, tile in tiles:
        decor[y][x] = tile + 1
        if blocked:
            collision[y][x] = 1


def build_shop(name, npc_id, decor_tiles, props):
    ground, decor, collision = base_layers()
    add_decor(decor, collision, decor_tiles)
    # props are drawn by the game from hub_props.png; block their cells
    for _, x, y in props:
        collision[y][x] = 1
    return {
        "name": name,
        "npc": npc_id,
        "ground": ground,
        "decor": decor,
        "collision": collision,
        "props": props,
    }


def layer_xml(layer_id, name, data, visible=True):
    rows = "\n".join(",".join(str(v) for v in row) + "," for row in data)
    hidden = "" if visible else ' visible="0"'
    return (f' <layer id="{layer_id}" name="{name}" width="{W}" height="{H}"{hidden}>\n'
            f'  <data encoding="csv">\n{rows}\n  </data>\n </layer>\n')


def object_xml(obj_id, name, kind, cell_x, cell_y, width=0, height=0, props=None):
    x = cell_x * 16
    y = cell_y * 16
    props = props or {}
    prop_xml = ""
    if props:
        inner = "\n".join(
            f'    <property name="{escape(k)}" value="{escape(str(v))}"/>'
            for k, v in props.items())
        prop_xml = f'   <properties>\n{inner}\n   </properties>\n'
    size = f' width="{width}" height="{height}"' if width else ""
    point = "" if width else "<point/>"
    return (f'  <object id="{obj_id}" name="{escape(name)}" type="{kind}" '
            f'x="{x}" y="{y}"{size}>\n{prop_xml}{point}\n  </object>\n')


def map_xml(shop):
    objects = []
    oid = 1
    objects.append(object_xml(oid, "spawn", "spawn", W // 2, H - 3))
    oid += 1
    objects.append(object_xml(oid, "exit", "exit", W // 2, H - 1))
    oid += 1
    objects.append(object_xml(oid, "npc", "npc", W // 2, 3,
                              props={"npcId": shop["npc"]}))
    oid += 1
    for kind, x, y in shop["props"]:
        objects.append(object_xml(oid, kind, "prop", x, y, 16, 16,
                                  props={"kind": kind}))
        oid += 1
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<map version="1.10" tiledversion="1.12.2" orientation="orthogonal" renderorder="right-down" width="{W}" height="{H}" tilewidth="16" tileheight="16" infinite="0" nextlayerid="4" nextobjectid="{oid}">
 <tileset firstgid="1" name="interiors" tilewidth="16" tileheight="16" tilecount="132" columns="12" spacing="1">
  <image source="../../tilesets/interiors.png" width="203" height="186"/>
 </tileset>
{layer_xml(1, "ground", shop["ground"])}{layer_xml(2, "decor", shop["decor"])}{layer_xml(3, "collision", shop["collision"], visible=False)} <objectgroup id="4" name="objects">
{''.join(objects)} </objectgroup>
</map>
'''


SHOPS = {
    "blacksmith": build_shop(
        "Кузница", "blacksmith",
        [(5, 1, WINDOW), (14, 1, WINDOW), (1, 3, TORCH), (18, 3, TORCH),
         (10, 1, FIREPLACE), (17, 2, WEAPON_RACK), (17, 3, WEAPON_RACK),
         (17, 4, WEAPON_RACK), (5, 2, ARMOR), (4, 3, BARREL), (15, 3, BARREL)],
        [("counter", 10, 4), ("anvil", 7, 4)]),
    "alchemist": build_shop(
        "Алхимическая лавка", "alchemist",
        [(4, 1, WINDOW), (15, 1, WINDOW), (2, 3, TORCH), (17, 3, TORCH),
         (6, 2, SHELF), (13, 2, SHELF), (10, 1, TABLE),
         (4, 3, BARREL), (15, 3, BARREL)],
        [("counter", 10, 4), ("cauldron", 8, 4),
         ("potion_shelf", 5, 2), ("potion_shelf", 14, 2)]),
    "keeper": build_shop(
        "Архив наследников", "keeper",
        [(4, 1, WINDOW), (15, 1, WINDOW), (2, 3, TORCH), (17, 3, TORCH),
         (7, 2, SHELF), (12, 2, SHELF), (3, 2, CHEST), (16, 2, TABLE)],
        [("counter", 10, 4), ("bookshelf", 5, 2), ("bookshelf", 6, 2),
         ("bookshelf", 13, 2), ("bookshelf", 14, 2), ("cabinet", 8, 2)]),
}


def main():
    out = Path("assets/maps/shops")
    out.mkdir(parents=True, exist_ok=True)
    for name, shop in SHOPS.items():
        path = out / f"{name}.tmx"
        path.write_text(map_xml(shop), encoding="utf-8")
        print(f"wrote {path}")


if __name__ == "__main__":
    main()
