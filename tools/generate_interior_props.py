"""Дополняет hub_props.png мебелью Tiny Dungeon для интерьеров.

Первые шесть спрайтов (наковальня, котёл, полка зелий, книжная полка, шкаф, стойка)
нарисованы для проекта; остальные вырезаются из interiors.png (Kenney Tiny Dungeon, CC0).
Скрипт можно запускать повторно: первые 96 px всегда сохраняются.
"""
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TILES = ROOT / "assets/tilesets/interiors.png"
PROPS = ROOT / "assets/sprites/hub_props.png"

NEW_TILES = [
    ("table", 72),
    ("stool", 73),
    ("barrel", 68),
    ("chest", 66),
    ("armor", 64),
    ("weapon_rack", 76),
    ("crystal_ball", 56),
    ("shelf", 75),
    ("bookshelf2", 63),
    ("bookshelf3", 91),
    ("bookshelf4", 92),
    ("table_cloth", 90),
]


def forge_sprite() -> Image.Image:
    """Кузнечный горн: каменный кожух с открытым огнём."""
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    draw.rectangle([4, 0, 11, 2], fill=(48, 46, 54, 255))
    draw.rectangle([3, 2, 12, 5], fill=(72, 78, 94, 255))
    draw.rectangle([3, 2, 12, 2], fill=(100, 108, 126, 255))
    draw.rectangle([2, 5, 13, 15], fill=(58, 62, 78, 255))
    draw.rectangle([2, 5, 13, 6], fill=(92, 100, 118, 255))
    draw.rectangle([2, 14, 13, 15], fill=(40, 42, 52, 255))
    draw.rectangle([4, 6, 11, 14], fill=(24, 22, 28, 255))
    draw.polygon([(7, 13), (9, 13), (9, 10), (8, 7), (7, 10)],
                 fill=(232, 112, 36, 255))
    draw.polygon([(7, 12), (8, 12), (8, 9), (7, 10)],
                 fill=(252, 200, 86, 255))
    draw.rectangle([6, 13, 9, 14], fill=(190, 54, 28, 255))
    draw.rectangle([3, 6, 3, 13], fill=(88, 94, 110, 255))
    draw.rectangle([12, 6, 12, 13], fill=(44, 46, 58, 255))
    draw.rectangle([5, 1, 10, 1], fill=(30, 30, 38, 255))
    return image


def tile(sheet: Image.Image, index: int) -> Image.Image:
    column = index % 12
    row = index // 12
    return sheet.crop((column * 17, row * 17, column * 17 + 16, row * 17 + 16))


def main() -> None:
    sheet = Image.open(TILES).convert("RGBA")
    props = Image.open(PROPS).convert("RGBA")
    original = props.crop((0, 0, 96, 16))
    result = Image.new("RGBA", (16 * (7 + len(NEW_TILES)), 16), (0, 0, 0, 0))
    result.paste(original, (0, 0))
    for index, (_, tile_index) in enumerate(NEW_TILES, start=6):
        result.paste(tile(sheet, tile_index), (index * 16, 0))
    result.paste(forge_sprite(), ((6 + len(NEW_TILES)) * 16, 0))
    result.save(PROPS)
    print(f"wrote {PROPS} ({result.width}x{result.height})")


if __name__ == "__main__":
    main()
