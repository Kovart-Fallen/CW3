"""Генератор интерьеров лавок: у каждой комнаты своя планировка и размер.

Тайлсет — Kenney Tiny Dungeon (CC0), индексы 0-based; в TMX пишется gid = index + 1.
Стены и пол лежат в ground, декор (окна, факелы, горн, руны) — в decor.
Крупная мебель вынесена в объекты prop и рисуется игрой поверх тайлов с сортировкой по Y.
"""
from dataclasses import dataclass
from pathlib import Path
from xml.sax.saxutils import escape

# --- тайлы Tiny Dungeon (0-based) ---
WALL = 57
FLOOR = 0
SAND = 48
DOOR = 45
WINDOW = 54
WINDOW_ALT = 55
TORCH = 29

BROWN_DIRT = 12
BROWN_DIRT2 = 13
BROWN_DEBRIS = 24
BROWN_BLOCKS = 25
SAND_VAR_A = 49
SAND_VAR_B = 50
SAND_VAR_C = 51


@dataclass
class Room:
    name: str
    npc_id: str
    width: int
    height: int
    spawn: tuple[int, int]
    exit: tuple[int, int]
    npc: tuple[int, int]
    ground: list[list[int]]
    decor: list[list[int]]
    collision: list[list[int]]
    props: list[tuple[str, int, int]]


def new_room(name: str, npc_id: str, width: int, height: int,
             spawn: tuple[int, int], exit_cell: tuple[int, int],
             npc: tuple[int, int], floor: int = FLOOR) -> Room:
    assert exit_cell[1] == height - 1, "exit must be in the bottom wall"
    ground = [[floor + 1] * width for _ in range(height)]
    decor = [[0] * width for _ in range(height)]
    collision = [[0] * width for _ in range(height)]
    for x in range(width):
        ground[0][x] = WALL + 1
        ground[height - 1][x] = WALL + 1
        collision[0][x] = 1
        collision[height - 1][x] = 1
    for y in range(height):
        ground[y][0] = WALL + 1
        ground[y][width - 1] = WALL + 1
        collision[y][0] = 1
        collision[y][width - 1] = 1
    ground[exit_cell[1]][exit_cell[0]] = DOOR + 1
    collision[exit_cell[1]][exit_cell[0]] = 0
    return Room(name, npc_id, width, height, spawn, exit_cell, npc,
                ground, decor, collision, [])


def paint_floor(room: Room, tile: int, x0: int, y0: int, x1: int, y1: int) -> None:
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            assert 0 < x < room.width - 1 and 0 < y < room.height - 1
            room.ground[y][x] = tile + 1


def wall_detail(room: Room, tile: int, x: int, y: int) -> None:
    assert 0 <= x < room.width and 0 <= y < room.height
    room.decor[y][x] = tile + 1
    room.collision[y][x] = 1


def wall_cell(room: Room, x: int, y: int) -> None:
    """Внутренняя перегородка: тот же каменный тайл, что и у внешних стен."""
    assert 0 < x < room.width - 1 and 0 < y < room.height - 1
    room.ground[y][x] = WALL + 1
    room.collision[y][x] = 1


def prop(room: Room, kind: str, x: int, y: int) -> None:
    assert 0 < x < room.width - 1 and 0 < y < room.height - 1
    assert (x, y) not in (room.spawn, room.exit, room.npc), (
        f"{kind} overlaps a marker in {room.name}: {(x, y)}")
    assert room.collision[y][x] == 0, (
        f"{kind} overlaps another object in {room.name}: {(x, y)}")
    room.props.append((kind, x, y))
    room.collision[y][x] = 1


def neighbours(cell: tuple[int, int]) -> list[tuple[int, int]]:
    x, y = cell
    return [(x, y - 1), (x + 1, y), (x, y + 1), (x - 1, y)]


def validate(room: Room) -> None:
    assert not room.collision[room.spawn[1]][room.spawn[0]], "spawn is blocked"
    assert not room.collision[room.exit[1]][room.exit[0]], "exit is blocked"
    blocked = {(x, y) for y in range(room.height) for x in range(room.width)
               if room.collision[y][x]}
    blocked.add(room.npc)
    queue = [room.spawn]
    reachable = {room.spawn}
    while queue:
        current = queue.pop()
        for nxt in neighbours(current):
            x, y = nxt
            if (0 <= x < room.width and 0 <= y < room.height
                    and nxt not in blocked and nxt not in reachable):
                reachable.add(nxt)
                queue.append(nxt)
    assert room.exit in reachable, f"exit is unreachable in {room.name}"
    assert any(n in reachable for n in neighbours(room.npc)), (
        f"npc cannot be approached in {room.name}")


def blacksmith() -> Room:
    room = new_room("Кузница", "blacksmith", 22, 14,
                    spawn=(10, 11), exit_cell=(10, 13), npc=(7, 4))
    # Горн и рабочая зона на песчаном полу.
    paint_floor(room, SAND, 1, 1, 7, 6)
    for x, y, tile in [(4, 4, SAND_VAR_A), (6, 5, SAND_VAR_B),
                       (2, 6, SAND_VAR_A), (5, 6, SAND_VAR_C)]:
        paint_floor(room, tile, x, y, x, y)
    wall_detail(room, WINDOW, 9, 0)
    wall_detail(room, WINDOW_ALT, 14, 0)
    for x, y in [(0, 3), (21, 3), (0, 10), (21, 10)]:
        wall_detail(room, TORCH, x, y)
    # Перегородка кузни с проходом на уровне y=5.
    for y in range(1, 7):
        if y != 5:
            wall_cell(room, 8, y)
    wall_detail(room, TORCH, 8, 2)
    for kind, x, y in [
        ("forge", 2, 1),
        ("anvil", 5, 3),
        ("armor", 6, 1),
        ("weapon_rack", 1, 3), ("weapon_rack", 1, 4),
        ("table", 3, 5), ("stool", 2, 5), ("stool", 4, 5),
        ("barrel", 7, 1), ("barrel", 9, 1),
        ("chest", 9, 2), ("barrel", 10, 2), ("weapon_rack", 13, 2),
        ("counter", 16, 9), ("counter", 17, 9),
        ("shelf", 20, 2), ("shelf", 20, 3), ("cabinet", 20, 4),
        ("weapon_rack", 19, 6), ("weapon_rack", 19, 7),
        ("armor", 18, 2),
        ("table", 16, 5), ("stool", 15, 5), ("stool", 17, 5),
        ("chest", 18, 11), ("barrel", 19, 11), ("barrel", 20, 10),
        ("table", 11, 6), ("stool", 10, 6), ("stool", 12, 6),
        ("barrel", 6, 6), ("chest", 7, 6),
        ("barrel", 1, 6), ("barrel", 2, 6), ("chest", 5, 6),
        ("barrel", 2, 8), ("barrel", 3, 8), ("barrel", 2, 9),
        ("weapon_rack", 1, 9), ("weapon_rack", 1, 10),
        ("table", 4, 9), ("stool", 5, 9), ("chest", 4, 10),
        ("barrel", 2, 11),
        ("shelf", 14, 2), ("weapon_rack", 13, 8),
        ("barrel", 14, 10), ("chest", 13, 10),
    ]:
        prop(room, kind, x, y)
    for x, y, tile in [(8, 10, BROWN_DIRT), (12, 10, BROWN_DIRT2),
                       (9, 9, BROWN_DEBRIS), (13, 9, BROWN_DIRT),
                       (8, 7, BROWN_DIRT2), (14, 9, BROWN_BLOCKS),
                       (10, 10, BROWN_DIRT), (9, 8, BROWN_DIRT2)]:
        paint_floor(room, tile, x, y, x, y)
    return room


def alchemist() -> Room:
    room = new_room("Алхимическая лавка", "alchemist", 20, 13,
                    spawn=(10, 10), exit_cell=(10, 12), npc=(10, 6), floor=SAND)
    # Тёплый песчаный пол и деревянный пятачок у прилавка с тёмной кромкой.
    paint_floor(room, FLOOR, 8, 6, 12, 8)
    for x, y, tile in [(8, 6, BROWN_DIRT), (12, 6, BROWN_DIRT),
                       (8, 8, BROWN_DIRT), (12, 8, BROWN_DIRT),
                       (9, 6, BROWN_DIRT2), (11, 6, BROWN_DIRT2),
                       (9, 8, BROWN_DIRT2), (11, 8, BROWN_DIRT2)]:
        paint_floor(room, tile, x, y, x, y)
    for x, y, tile in [(2, 4, SAND_VAR_A), (6, 2, SAND_VAR_B),
                       (13, 2, SAND_VAR_C), (16, 5, SAND_VAR_A),
                       (3, 8, SAND_VAR_B), (16, 8, SAND_VAR_C),
                       (10, 11, SAND_VAR_A), (9, 10, SAND_VAR_B),
                       (11, 9, SAND_VAR_C)]:
        paint_floor(room, tile, x, y, x, y)
    wall_detail(room, WINDOW, 5, 0)
    wall_detail(room, WINDOW_ALT, 14, 0)
    for x, y in [(0, 4), (19, 4), (0, 9), (19, 9)]:
        wall_detail(room, TORCH, x, y)
    # Лабораторная ниша слева, проход на уровне y=3.
    for y in range(1, 5):
        if y != 3:
            wall_cell(room, 7, y)
    wall_detail(room, TORCH, 7, 1)
    for kind, x, y in [
        ("counter", 8, 7), ("counter", 9, 7),
        ("counter", 11, 7), ("counter", 12, 7),
        ("potion_shelf", 8, 5), ("potion_shelf", 12, 5),
        ("cauldron", 3, 3),
        ("table_cloth", 4, 7), ("stool", 3, 7), ("stool", 5, 7),
        ("potion_shelf", 1, 2), ("potion_shelf", 2, 2),
        ("potion_shelf", 9, 1), ("potion_shelf", 10, 1),
        ("potion_shelf", 11, 1),
        ("table_cloth", 6, 9), ("stool", 5, 9), ("stool", 7, 9),
        ("shelf", 1, 5), ("shelf", 1, 6),
        ("barrel", 1, 9), ("barrel", 2, 9), ("chest", 1, 10),
        ("barrel", 2, 10),
        ("crystal_ball", 16, 3),
        ("potion_shelf", 17, 1), ("potion_shelf", 18, 1),
        ("shelf", 18, 2), ("barrel", 18, 3),
        ("cabinet", 18, 5),
        ("table", 15, 7), ("stool", 14, 7), ("stool", 16, 7),
        ("cauldron", 16, 9),
        ("barrel", 18, 8),
        ("chest", 18, 10), ("barrel", 17, 10),
    ]:
        prop(room, kind, x, y)
    for x, y, tile in [(4, 4, SAND_VAR_A), (5, 4, SAND_VAR_B),
                       (4, 5, SAND_VAR_C), (5, 5, SAND_VAR_A),
                       (15, 4, SAND_VAR_B), (16, 4, SAND_VAR_C)]:
        paint_floor(room, tile, x, y, x, y)
    return room


def keeper() -> Room:
    room = new_room("Архив наследников", "keeper", 24, 14,
                    spawn=(12, 11), exit_cell=(12, 13), npc=(12, 5))
    # Читальный зал на песчаном полу, стеллажи — на деревянном.
    paint_floor(room, SAND, 8, 7, 16, 11)
    for x, y, tile in [(9, 7, SAND_VAR_A), (15, 7, SAND_VAR_B),
                       (8, 10, SAND_VAR_C), (16, 10, SAND_VAR_A)]:
        paint_floor(room, tile, x, y, x, y)
    wall_detail(room, WINDOW, 10, 0)
    wall_detail(room, WINDOW_ALT, 13, 0)
    for x, y in [(0, 3), (23, 3), (0, 9), (23, 9)]:
        wall_detail(room, TORCH, x, y)

    bookshelves = ["bookshelf", "bookshelf2", "bookshelf3", "bookshelf4"]
    prop(room, "cabinet", 2, 1)
    prop(room, "cabinet", 21, 1)
    for i, x in enumerate([7, 8, 9, 14, 15, 16]):
        prop(room, "shelf" if i % 3 == 0 else bookshelves[i % 4], x, 1)
    for row, y in enumerate([2, 4, 6, 8]):
        for x in range(2, 6):
            prop(room, bookshelves[(x + row) % 4], x, y)
    for row, y in enumerate([2, 4, 6, 8]):
        for x in range(18, 22):
            prop(room, bookshelves[(x + row + 2) % 4], x, y)

    # Стол хранителя и полки за спиной.
    for x in [11, 12, 13]:
        prop(room, "counter", x, 6)
        prop(room, "shelf", x, 3)
    # Читальный стол в песчаном зале и отдельный столик в стеллажах.
    prop(room, "table", 11, 9)
    prop(room, "table_cloth", 12, 9)
    prop(room, "table", 13, 9)
    for x, y in [(10, 9), (14, 9), (11, 8), (13, 8)]:
        prop(room, "stool", x, y)
    prop(room, "table_cloth", 7, 5)
    prop(room, "stool", 7, 6)
    prop(room, "table_cloth", 17, 4)
    prop(room, "stool", 17, 5)

    prop(room, "cabinet", 2, 10)
    prop(room, "chest", 3, 11)
    prop(room, "cabinet", 21, 10)
    prop(room, "chest", 20, 11)
    prop(room, "crystal_ball", 16, 3)

    for x, y, tile in [(6, 3, BROWN_DIRT), (7, 5, BROWN_DIRT2),
                       (16, 4, BROWN_DEBRIS), (17, 6, BROWN_DIRT),
                       (6, 10, BROWN_DIRT2), (17, 10, BROWN_BLOCKS),
                       (6, 12, BROWN_DEBRIS), (17, 12, BROWN_DIRT)]:
        paint_floor(room, tile, x, y, x, y)
    return room


SHOPS = {
    "blacksmith": blacksmith(),
    "alchemist": alchemist(),
    "keeper": keeper(),
}


def layer_xml(layer_id: int, name: str, room: Room, data: list[list[int]],
              visible: bool = True) -> str:
    rows = "\n".join(",".join(str(v) for v in row) + "," for row in data)
    hidden = "" if visible else ' visible="0"'
    return (f' <layer id="{layer_id}" name="{name}" width="{room.width}" '
            f'height="{room.height}"{hidden}>\n'
            f'  <data encoding="csv">\n{rows}\n  </data>\n </layer>\n')


def object_xml(object_id: int, name: str, kind: str, cell_x: int, cell_y: int,
               width: int = 0, height: int = 0, props: dict[str, str] | None = None) -> str:
    x = cell_x * 16
    y = cell_y * 16
    props = props or {}
    prop_xml = ""
    if props:
        inner = "\n".join(
            f'    <property name="{escape(k)}" value="{escape(v)}"/>'
            for k, v in props.items())
        prop_xml = f'   <properties>\n{inner}\n   </properties>\n'
    size = f' width="{width}" height="{height}"' if width else ""
    point = "" if width else "<point/>"
    return (f'  <object id="{object_id}" name="{escape(name)}" type="{kind}" '
            f'x="{x}" y="{y}"{size}>\n{prop_xml}{point}\n  </object>\n')


def map_xml(room: Room) -> str:
    objects = [
        object_xml(1, "spawn", "spawn", *room.spawn),
        object_xml(2, "exit", "exit", *room.exit),
        object_xml(3, "npc", "npc", *room.npc, props={"npcId": room.npc_id}),
    ]
    object_id = 4
    for kind, x, y in room.props:
        objects.append(object_xml(object_id, kind, "prop", x, y, 16, 16,
                                  props={"kind": kind}))
        object_id += 1
    return f'''<?xml version="1.0" encoding="UTF-8"?>
<map version="1.10" tiledversion="1.12.2" orientation="orthogonal" renderorder="right-down" width="{room.width}" height="{room.height}" tilewidth="16" tileheight="16" infinite="0" nextlayerid="5" nextobjectid="{object_id}">
 <tileset firstgid="1" name="interiors" tilewidth="16" tileheight="16" tilecount="132" columns="12" spacing="1">
  <image source="../../tilesets/interiors.png" width="203" height="186"/>
 </tileset>
{layer_xml(1, "ground", room, room.ground)}{layer_xml(2, "decor", room, room.decor)}{layer_xml(3, "collision", room, room.collision, visible=False)} <objectgroup id="4" name="objects">
{''.join(objects)} </objectgroup>
</map>
'''


def main() -> None:
    out = Path(__file__).resolve().parent.parent / "assets/maps/shops"
    out.mkdir(parents=True, exist_ok=True)
    for name, room in SHOPS.items():
        validate(room)
        path = out / f"{name}.tmx"
        path.write_text(map_xml(room), encoding="utf-8")
        print(f"wrote {path} ({room.width}x{room.height}, {len(room.props)} props)")


if __name__ == "__main__":
    main()
