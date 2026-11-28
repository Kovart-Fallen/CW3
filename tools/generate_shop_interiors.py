"""Генератор интерьеров лавок: три разные комнаты из CC0-тайлсетов Kenney.

Тайлсеты: Tiny Dungeon (assets/tilesets/interiors.png, 12×11, 1 px отступ)
и Roguelike Indoors (assets/tilesets/roguelike-indoors.png, 27×18, 1 px отступ).
Комната задаётся ASCII-планом: один символ — одна клетка. Символы описаны в LEGEND.

Служебные символы: '.' пол, 'S' появление героя, 'D' дверь-выход (на стене),
'N' место NPC, 'A' наковальня и 'C' котёл (предметы hub_props.png, с коллизией).
Коллизия: стены, мебель и предметы с флагом True. В TMX gid = firstgid + индекс тайла.
"""
from pathlib import Path
from xml.sax.saxutils import escape

TINY_FIRST_GID = 1
ROGUE_FIRST_GID = 133
TINY_TILES = (12, 11, 132)
ROGUE_TILES = (27, 18, 486)


def T(index):
    return ("T", index)


def R(index):
    return ("R", index)


def gid(ref):
    kind, index = ref
    return index + TINY_FIRST_GID if kind == "T" else index + ROGUE_FIRST_GID


WALL_STONE = T(57)
WALL_GREEN = R(132)
WALL_WOOD = R(105)
DOOR = T(45)

LEGEND = {
    "#": (WALL_STONE, True),
    "+": (WALL_GREEN, True),
    "=": (WALL_WOOD, True),
    "M": (R(18), False),     # карта на стене (overlay поверх стены)
    "F": (R(454), False),    # картина в раме (overlay поверх стены)
    "W": (R(19), False),     # настенный подсвечник (overlay поверх стены)
    "f": (R(419), True),     # печь
    "g": (R(473), True),     # горн
    "x": (R(392), True),     # металлический шкаф
    "X": (R(393), True),
    "Y": (T(76), True),      # стойка с оружием
    "Z": (T(64), True),      # стойка для брони
    "B": (T(63), True),      # бочки
    "H": (T(66), True),      # сундук
    "k": (R(441), True),     # прилавок
    "O": (R(0), True),       # столешница: левый край
    "o": (R(1), True),       # столешница: середина
    "P": (R(2), True),       # столешница: правый край
    "u": (R(54), True),      # стул с подушкой
    "c": (R(55), True),      # стул
    "b": (R(328), True),     # полка с книгами
    "v": (R(355), True),
    "w": (R(331), True),
    "p": (R(329), True),     # полка с зельями
    "q": (R(330), True),
    "e": (R(16), True),      # растение
    "E": (R(17), True),
    "L": (R(47), True),      # подсвечник
    "r": (R(421), False),    # коврик
    "R": (R(448), False),
    "Q": (R(259), False),
}

ROOMS = {
    "blacksmith": {
        "title": "Кузница",
        "floor": (T(48), T(49)),
        "top": WALL_STONE,
        "rows": [
            "####M##W############",
            "#fg...Y.........xX.#",
            "#..A..............B#",
            "#..................#",
            "#..B......N........#",
            "#.....kkkkkkk......#",
            "#B................B#",
            "#.....Z.......Y....#",
            "#e.......OoP......x#",
            "#.......c.R........#",
            "#...x............x.#",
            "#.x.......S........#",
            "##########D#########",
        ],
    },
    "alchemist": {
        "title": "Алхимическая лавка",
        "floor": (T(0), T(0)),
        "top": WALL_GREEN,
        "rows": [
            "+++++M++++++++++++",
            "#pq....e......pq.#",
            "#...L............#",
            "#..OoP.....C.....#",
            "#.......N........#",
            "#.....kkkkkk.....#",
            "#....R.........C.#",
            "#p..............q#",
            "#e..............e#",
            "#........S.......#",
            "#########D########",
        ],
    },
    "keeper": {
        "title": "Архив наследников",
        "floor": (T(0), T(0)),
        "top": WALL_WOOD,
        "rows": [
            "=====F========M=======",
            "#bvwb....bvwb....bvwb#",
            "#....L....N..........#",
            "#.......kkkkkkkk.....#",
            "#.........OoP........#",
            "#.........u.u........#",
            "#.........Q..........#",
            "#e..........bvwb....E#",
            "#H...................#",
            "#.........S..........#",
            "##########D###########",
        ],
    },
}


def build(room):
    rows = room["rows"]
    width = len(rows[0])
    height = len(rows)
    for row in rows:
        if len(row) != width:
            raise ValueError(f"row width {len(row)} != {width}: {row!r}")
    ground = [[0] * width for _ in range(height)]
    decor = [[0] * width for _ in range(height)]
    collision = [[0] * width for _ in range(height)]
    markers = {}
    props = []
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            floor = room["floor"][(x + y) % 2]
            if ch in "#+=":
                ground[y][x] = gid(LEGEND[ch][0])
                collision[y][x] = 1
            elif ch in "MFW":
                left = row[x - 1] if x > 0 else ""
                wall = LEGEND[left][0] if left in "#+=" else room["top"]
                ground[y][x] = gid(wall)
                decor[y][x] = gid(LEGEND[ch][0])
                collision[y][x] = 1
            elif ch == "D":
                ground[y][x] = gid(DOOR)
                markers["exit"] = (x, y)
            elif ch in "SN":
                ground[y][x] = gid(floor)
                markers["spawn" if ch == "S" else "npc"] = (x, y)
            elif ch in "AC":
                ground[y][x] = gid(floor)
                collision[y][x] = 1
                props.append(("anvil" if ch == "A" else "cauldron", x, y))
            elif ch == "." :
                ground[y][x] = gid(floor)
            elif ch in LEGEND:
                ground[y][x] = gid(floor)
                decor[y][x] = gid(LEGEND[ch][0])
                collision[y][x] = 1 if LEGEND[ch][1] else 0
            else:
                raise ValueError(f"unknown symbol {ch!r} at {(x, y)}")
    for key in ("spawn", "exit", "npc"):
        if key not in markers:
            raise ValueError(f"room has no {key} marker")
    return width, height, ground, decor, collision, markers, props


def layer_xml(layer_id, name, width, height, data, visible=True):
    # Tiled считает слой повреждённым, если CSV заканчивается запятой после последней клетки.
    rows = ",\n".join(",".join(str(v) for v in row) for row in data)
    hidden = "" if visible else ' visible="0"'
    return (f' <layer id="{layer_id}" name="{name}" width="{width}" height="{height}"{hidden}>\n'
            f'  <data encoding="csv">\n{rows}\n  </data>\n </layer>\n')


def object_xml(obj_id, name, kind, cell_x, cell_y, props=None, sized=False):
    x = cell_x * 16
    y = cell_y * 16
    prop_xml = ""
    if props:
        inner = "\n".join(
            f'    <property name="{escape(k)}" value="{escape(str(v))}"/>'
            for k, v in props.items())
        prop_xml = f"   <properties>\n{inner}\n   </properties>\n"
    size = ' width="16" height="16"' if sized else ""
    point = "" if sized else "<point/>"
    return (f'  <object id="{obj_id}" name="{escape(name)}" type="{kind}" '
            f'x="{x}" y="{y}"{size}>\n{prop_xml}{point}\n  </object>\n')


def map_xml(room):
    width, height, ground, decor, collision, markers, props = build(room)
    objects = []
    oid = 1
    sx, sy = markers["spawn"]
    objects.append(object_xml(oid, "spawn", "spawn", sx, sy)); oid += 1
    ex, ey = markers["exit"]
    objects.append(object_xml(oid, "exit", "exit", ex, ey)); oid += 1
    nx, ny = markers["npc"]
    objects.append(object_xml(oid, "npc", "npc", nx, ny,
                              props={"npcId": room["npc"]})); oid += 1
    for kind, x, y in props:
        objects.append(object_xml(oid, kind, "prop", x, y,
                                  props={"kind": kind}, sized=True)); oid += 1
    tilesets = (
        f' <tileset firstgid="{TINY_FIRST_GID}" name="interiors" tilewidth="16" tileheight="16" '
        f'spacing="1" tilecount="{TINY_TILES[2]}" columns="{TINY_TILES[0]}">\n'
        '  <image source="../../tilesets/interiors.png" width="203" height="186"/>\n'
        ' </tileset>\n'
        f' <tileset firstgid="{ROGUE_FIRST_GID}" name="roguelike" tilewidth="16" tileheight="16" '
        f'spacing="1" tilecount="{ROGUE_TILES[2]}" columns="{ROGUE_TILES[0]}">\n'
        '  <image source="../../tilesets/roguelike-indoors.png" width="458" height="305"/>\n'
        ' </tileset>\n')
    return (
        '<?xml version="1.0" encoding="UTF-8"?>\n'
        f'<map version="1.10" tiledversion="1.12.2" orientation="orthogonal" renderorder="right-down" '
        f'width="{width}" height="{height}" tilewidth="16" tileheight="16" infinite="0" '
        f'nextlayerid="5" nextobjectid="{oid}">\n'
        f'{tilesets}'
        f'{layer_xml(1, "ground", width, height, ground)}'
        f'{layer_xml(2, "decor", width, height, decor)}'
        f'{layer_xml(3, "collision", width, height, collision, visible=False)}'
        ' <objectgroup id="4" name="objects">\n'
        f'{"".join(objects)} </objectgroup>\n'
        '</map>\n')


def main():
    out = Path("assets/maps/shops")
    out.mkdir(parents=True, exist_ok=True)
    for name, room in ROOMS.items():
        path = out / f"{name}.tmx"
        path.write_text(map_xml({**room, "npc": name}), encoding="utf-8")
        print(f"wrote {path}")


if __name__ == "__main__":
    main()
