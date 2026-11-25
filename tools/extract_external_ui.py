"""Извлекает иконки Raven и перекрашивает полосу BDragon в стиль Runewood.

Исходники скачиваются отдельно (free-версии):
- Clockwork Raven — 8000+ Raven Fantasy Icons (Full Spritesheet/32x32.png)
- BDragon1727 — Basic Pixel Health bar and Scroll bar (00.png)

Запуск:
  python tools/extract_external_ui.py --raven path/to/32x32.png --bar path/to/00.png
"""
import argparse
from pathlib import Path

from PIL import Image

ICONS = [
    ("star", 0, 11),
    ("coin", 9, 15),
    ("skull", 0, 4),
    ("potion", 17, 13),
    ("sword", 0, 3),
    ("bow", 21, 0),
    ("shield", 3, 2),
    ("flame", 21, 11),
    ("gear", 0, 1),
    ("scroll", 18, 8),
    ("book", 18, 3),
    ("chest", 0, 5),
    ("key", 0, 6),
    ("gem", 10, 4),
    ("orb", 22, 7),
]

BRASS_DARK = (92, 66, 28)
BRASS = (186, 145, 64)
BRASS_LIGHT = (236, 198, 105)
WOOD_DARK = (24, 15, 10)
WOOD = (52, 33, 20)
WOOD_LIGHT = (86, 55, 32)


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def ramp(shades, t):
    t = max(0.0, min(1.0, t))
    if t < 0.5:
        return lerp(shades[0], shades[1], t * 2)
    return lerp(shades[1], shades[2], (t - 0.5) * 2)


def extract_icons(source: Path, target: Path):
    sheet = Image.open(source).convert("RGBA")
    strip = Image.new("RGBA", (len(ICONS) * 32, 32), (0, 0, 0, 0))
    for index, (_, row, column) in enumerate(ICONS):
        icon = sheet.crop((column * 32, row * 32, (column + 1) * 32, (row + 1) * 32))
        strip.paste(icon, (index * 32, 0))
    target.parent.mkdir(parents=True, exist_ok=True)
    strip.save(target)
    print(f"wrote {target} ({len(ICONS)} icons)")


def recolor_bar(source: Path, target: Path):
    image = Image.open(source).convert("RGBA").crop((0, 85, 48, 107))
    pixels = image.load()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            brightness = (r + g + b) / (3 * 255)
            if b > r + 12 and b > g + 8:
                color = ramp((BRASS_DARK, BRASS, BRASS_LIGHT), brightness * 1.1)
            else:
                color = ramp((WOOD_DARK, WOOD, WOOD_LIGHT), brightness * 1.2)
            pixels[x, y] = (*color, a)
    target.parent.mkdir(parents=True, exist_ok=True)
    image.save(target)
    print(f"wrote {target} ({image.width}x{image.height})")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--raven", required=True)
    parser.add_argument("--bar", required=True)
    args = parser.parse_args()
    extract_icons(Path(args.raven), Path("assets/ui/raven_icons.png"))
    recolor_bar(Path(args.bar), Path("assets/ui/runewood_bar.png"))


if __name__ == "__main__":
    main()
