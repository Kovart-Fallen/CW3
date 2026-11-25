"""Генератор пиксельного UI-атласа assets/ui/ui.png.

Атлас детерминированный: повторный запуск даёт тот же файл. Раскладка регионов
описана в game/src/main/java/com/heirs/game/ui/UiSkin.java.
"""
from PIL import Image, ImageDraw
from pathlib import Path

WIDTH, HEIGHT = 256, 224
GOLD = (201, 162, 39, 255)
GOLD_LIGHT = (240, 208, 96, 255)
DARK = (8, 10, 18, 255)
NAVY = (18, 22, 38, 250)
STEEL = (150, 165, 200, 255)


def cut_corners(draw, x, y, size, color=(0, 0, 0, 0)):
    for cx, cy in ((x, y), (x + size - 1, y), (x, y + size - 1), (x + size - 1, y + size - 1)):
        draw.point((cx, cy), fill=color)


def make_panel(draw):
    x = y = 0
    draw.rectangle([x, y, x + 23, y + 23], fill=DARK)
    draw.rectangle([x + 1, y + 1, x + 22, y + 22], fill=GOLD)
    draw.rectangle([x + 2, y + 2, x + 21, y + 21], fill=NAVY)
    draw.line([x + 3, y + 3, x + 20, y + 3], fill=(52, 64, 102, 255))
    draw.line([x + 3, y + 20, x + 20, y + 20], fill=(8, 10, 18, 255))
    cut_corners(draw, x, y, 24)


def make_button(draw, x, fill, border, highlight):
    draw.rectangle([x, 0, x + 23, 23], fill=DARK)
    draw.rectangle([x + 1, 1, x + 22, 22], fill=border)
    draw.rectangle([x + 2, 2, x + 21, 21], fill=fill)
    draw.line([x + 3, 3, x + 20, 3], fill=highlight)
    draw.line([x + 3, 20, x + 20, 20], fill=(8, 10, 18, 255))
    cut_corners(draw, x, 0, 24)


def make_slot(draw):
    x, y = 128, 0
    draw.rectangle([x, y, x + 19, y + 19], fill=DARK)
    draw.rectangle([x + 1, y + 1, x + 18, y + 18], fill=(74, 84, 120, 255))
    draw.rectangle([x + 2, y + 2, x + 17, y + 17], fill=(10, 13, 24, 255))
    draw.line([x + 3, y + 3, x + 16, y + 3], fill=(4, 5, 10, 255))


def make_bars(draw):
    for x in (152, 164):
        draw.rectangle([x, 0, x + 7, 7], fill=DARK)
    draw.rectangle([153, 1, 158, 6], fill=(0, 0, 0, 255))
    for y in range(1, 7):
        shade = 255 - (y - 1) * 16
        draw.line([165, y, 170, y], fill=(shade, shade, shade, 255))


def make_background(draw):
    ox, oy = 0, 112
    draw.rectangle([ox, oy, ox + 95, oy + 95], fill=(12, 14, 24, 255))
    for row in range(0, 96, 12):
        offset = 0 if (row // 12) % 2 == 0 else 12
        for bx in range(-24, 96, 24):
            left = ox + bx + offset
            top = oy + row
            draw.rectangle([left, top, left + 23, top + 11], fill=(16, 19, 30, 255))
            draw.line([left, top, left + 23, top], fill=(24, 28, 42, 255))
            draw.line([left, top + 11, left + 23, top + 11], fill=(8, 10, 18, 255))
    specks = [(9, 7), (41, 31), (70, 18), (22, 64), (58, 77), (84, 52), (31, 90), (77, 5)]
    for sx, sy in specks:
        draw.point((ox + sx, oy + sy), fill=(30, 35, 52, 255))


def icon_heart(d, x, y):
    d.rectangle([x + 3, y + 3, x + 6, y + 5], fill=(214, 55, 70, 255))
    d.rectangle([x + 9, y + 3, x + 12, y + 5], fill=(214, 55, 70, 255))
    d.rectangle([x + 2, y + 5, x + 13, y + 9], fill=(214, 55, 70, 255))
    d.rectangle([x + 3, y + 9, x + 12, y + 11], fill=(214, 55, 70, 255))
    d.rectangle([x + 5, y + 11, x + 10, y + 13], fill=(214, 55, 70, 255))
    d.rectangle([x + 7, y + 13, x + 8, y + 14], fill=(214, 55, 70, 255))
    d.point((x + 4, y + 4), fill=(255, 150, 150, 255))


def icon_star(d, x, y):
    points = [(x + 8, y + 1), (x + 10, y + 6), (x + 15, y + 6), (x + 11, y + 9),
              (x + 13, y + 14), (x + 8, y + 11), (x + 3, y + 14), (x + 5, y + 9),
              (x + 1, y + 6), (x + 6, y + 6)]
    d.polygon(points, fill=GOLD_LIGHT, outline=GOLD)


def icon_coin(d, x, y):
    d.ellipse([x + 2, y + 2, x + 13, y + 13], fill=GOLD, outline=(122, 92, 18, 255))
    d.ellipse([x + 4, y + 4, x + 11, y + 11], fill=GOLD_LIGHT)
    d.rectangle([x + 7, y + 5, x + 8, y + 10], fill=(160, 120, 24, 255))
    d.rectangle([x + 5, y + 7, x + 10, y + 8], fill=(160, 120, 24, 255))


def icon_skull(d, x, y):
    white = (226, 230, 238, 255)
    d.rectangle([x + 3, y + 2, x + 12, y + 9], fill=white)
    d.rectangle([x + 4, y + 9, x + 11, y + 12], fill=white)
    d.rectangle([x + 5, y + 12, x + 10, y + 14], fill=white)
    d.rectangle([x + 5, y + 5, x + 6, y + 8], fill=(20, 22, 30, 255))
    d.rectangle([x + 9, y + 5, x + 10, y + 8], fill=(20, 22, 30, 255))
    d.point((x + 8, y + 9), fill=(20, 22, 30, 255))
    d.line([x + 6, y + 12, x + 6, y + 14], fill=(120, 126, 140, 255))
    d.line([x + 9, y + 12, x + 9, y + 14], fill=(120, 126, 140, 255))


def icon_stairs(d, x, y):
    for i in range(4):
        d.rectangle([x + 2 + i * 3, y + 11 - i * 3, x + 13, y + 13 - i * 3],
                    fill=(178, 188, 210, 255))
        d.line([x + 2 + i * 3, y + 11 - i * 3, x + 13, y + 11 - i * 3],
               fill=(222, 230, 245, 255))


def icon_potion(d, x, y):
    d.rectangle([x + 6, y + 1, x + 9, y + 3], fill=(180, 140, 90, 255))
    d.rectangle([x + 6, y + 4, x + 9, y + 6], fill=(178, 188, 210, 255))
    d.rectangle([x + 4, y + 6, x + 11, y + 8], fill=(178, 188, 210, 255))
    d.rectangle([x + 3, y + 8, x + 12, y + 14], fill=(178, 188, 210, 255))
    d.rectangle([x + 4, y + 10, x + 11, y + 13], fill=(200, 55, 80, 255))
    d.point((x + 5, y + 9), fill=(255, 150, 170, 255))


def icon_sword(d, x, y):
    for i in range(8):
        d.point((x + 11 - i, y + 2 + i), fill=(206, 214, 232, 255))
        d.point((x + 12 - i, y + 2 + i), fill=(240, 246, 255, 255))
    d.line([x + 4, y + 8, x + 10, y + 14], fill=GOLD)
    d.line([x + 8, y + 3, x + 9, y + 4], fill=(120, 130, 150, 255))
    d.rectangle([x + 2, y + 12, x + 5, y + 14], fill=(120, 80, 40, 255))


def icon_bow(d, x, y):
    for i in range(11):
        d.point((x + 3 + i // 2, y + 2 + i), fill=(150, 100, 50, 255))
    d.line([x + 2, y + 2, x + 11, y + 13], fill=(222, 230, 245, 255))
    d.line([x + 5, y + 7, x + 14, y + 7], fill=(170, 120, 60, 255))
    d.point((x + 14, y + 7), fill=STEEL)


def icon_staff(d, x, y):
    d.line([x + 4, y + 14, x + 10, y + 5], fill=(130, 85, 45, 255))
    d.line([x + 5, y + 14, x + 11, y + 5], fill=(170, 120, 60, 255))
    d.ellipse([x + 8, y + 1, x + 14, y + 7], fill=(80, 150, 255, 255), outline=(200, 230, 255, 255))
    d.point((x + 10, y + 3), fill=(230, 245, 255, 255))


def icon_boots(d, x, y):
    d.rectangle([x + 5, y + 3, x + 8, y + 10], fill=(120, 75, 40, 255))
    d.rectangle([x + 5, y + 10, x + 12, y + 13], fill=(150, 95, 50, 255))
    d.rectangle([x + 3, y + 11, x + 5, y + 13], fill=(120, 75, 40, 255))
    d.line([x + 5, y + 3, x + 8, y + 3], fill=(180, 130, 80, 255))


def icon_shield(d, x, y):
    points = [(x + 3, y + 2), (x + 12, y + 2), (x + 12, y + 8), (x + 8, y + 14),
              (x + 3, y + 8)]
    d.polygon(points, fill=(70, 105, 165, 255), outline=STEEL)
    d.line([x + 8, y + 4, x + 8, y + 11], fill=GOLD)
    d.line([x + 5, y + 7, x + 11, y + 7], fill=GOLD)


def icon_flame(d, x, y):
    points = [(x + 4, y + 14), (x + 4, y + 10), (x + 7, y + 7), (x + 8, y + 3),
              (x + 10, y + 7), (x + 12, y + 10), (x + 12, y + 14)]
    d.polygon(points, fill=(225, 85, 35, 255), outline=(255, 180, 60, 255))
    d.polygon([(x + 6, y + 14), (x + 6, y + 11), (x + 8, y + 8), (x + 10, y + 11),
               (x + 10, y + 14)], fill=(255, 200, 80, 255))


def icon_gear(d, x, y):
    d.ellipse([x + 4, y + 4, x + 11, y + 11], fill=(170, 180, 200, 255),
              outline=(90, 100, 125, 255))
    for dx, dy in ((7, 0), (7, 13), (0, 7), (13, 7), (2, 2), (12, 2), (2, 12), (12, 12)):
        d.rectangle([x + dx, y + dy, x + dx + 2, y + dy + 2], fill=(170, 180, 200, 255))
    d.ellipse([x + 6, y + 6, x + 9, y + 9], fill=(50, 58, 80, 255))


def icon_door(d, x, y):
    d.rectangle([x + 3, y + 2, x + 12, y + 14], fill=(110, 70, 40, 255),
                outline=(70, 42, 24, 255))
    d.rectangle([x + 5, y + 4, x + 10, y + 7], fill=(140, 92, 52, 255))
    d.rectangle([x + 5, y + 9, x + 10, y + 12], fill=(140, 92, 52, 255))
    d.point((x + 10, y + 9), fill=GOLD_LIGHT)


def icon_clock(d, x, y):
    d.ellipse([x + 2, y + 2, x + 13, y + 13], fill=(235, 240, 250, 255), outline=GOLD)
    d.line([x + 7, y + 4, x + 7, y + 8], fill=(40, 45, 60, 255))
    d.line([x + 7, y + 8, x + 10, y + 10], fill=(40, 45, 60, 255))
    d.point((x + 7, y + 1), fill=GOLD)


def icon_scroll(d, x, y):
    d.rectangle([x + 4, y + 2, x + 11, y + 13], fill=(226, 210, 170, 255),
                outline=(150, 130, 95, 255))
    d.rectangle([x + 2, y + 1, x + 4, y + 14], fill=(190, 170, 130, 255))
    d.rectangle([x + 11, y + 1, x + 13, y + 14], fill=(190, 170, 130, 255))
    for yy in (5, 7, 9, 11):
        d.line([x + 5, y + yy, x + 10, y + yy], fill=(120, 100, 70, 255))


def icon_book(d, x, y):
    d.rectangle([x + 3, y + 2, x + 12, y + 14], fill=(55, 85, 155, 255),
                outline=(30, 45, 85, 255))
    d.rectangle([x + 4, y + 3, x + 11, y + 13], fill=(220, 225, 235, 255))
    d.line([x + 7, y + 3, x + 7, y + 13], fill=(160, 170, 190, 255))
    d.rectangle([x + 8, y + 2, x + 12, y + 5], fill=(70, 110, 190, 255))


def icon_chest(d, x, y):
    d.rectangle([x + 2, y + 5, x + 13, y + 13], fill=(125, 80, 42, 255),
                outline=(70, 42, 24, 255))
    d.rectangle([x + 2, y + 2, x + 13, y + 5], fill=(150, 98, 52, 255),
                outline=(70, 42, 24, 255))
    d.rectangle([x + 7, y + 5, x + 8, y + 9], fill=GOLD)
    d.rectangle([x + 6, y + 8, x + 9, y + 10], fill=GOLD_LIGHT)


def icon_key(d, x, y):
    d.ellipse([x + 2, y + 3, x + 7, y + 8], fill=GOLD, outline=(120, 90, 18, 255))
    d.line([x + 7, y + 7, x + 13, y + 13], fill=GOLD)
    d.line([x + 11, y + 11, x + 13, y + 9], fill=GOLD)
    d.line([x + 12, y + 12, x + 13, y + 11], fill=GOLD)


def icon_talk(d, x, y):
    d.rectangle([x + 2, y + 3, x + 13, y + 10], fill=(235, 240, 250, 255),
                outline=(120, 130, 150, 255))
    d.polygon([(x + 5, y + 10), (x + 5, y + 14), (x + 9, y + 10)], fill=(235, 240, 250, 255))
    for xx in (5, 8, 11):
        d.point((x + xx, y + 6), fill=(60, 70, 95, 255))


def icon_map(d, x, y):
    d.rectangle([x + 2, y + 3, x + 13, y + 12], fill=(228, 214, 178, 255),
                outline=(150, 130, 95, 255))
    d.line([x + 5, y + 3, x + 5, y + 12], fill=(180, 160, 120, 255))
    d.line([x + 10, y + 3, x + 10, y + 12], fill=(180, 160, 120, 255))
    d.line([x + 9, y + 6, x + 12, y + 9], fill=(190, 55, 55, 255))
    d.line([x + 12, y + 6, x + 9, y + 9], fill=(190, 55, 55, 255))


def icon_pause(d, x, y):
    d.rectangle([x + 4, y + 3, x + 6, y + 13], fill=(230, 236, 248, 255))
    d.rectangle([x + 9, y + 3, x + 11, y + 13], fill=(230, 236, 248, 255))


def icon_play(d, x, y):
    d.polygon([(x + 4, y + 2), (x + 13, y + 8), (x + 4, y + 14)], fill=(110, 220, 130, 255))


def icon_check(d, x, y):
    d.line([x + 2, y + 8, x + 6, y + 12], fill=(110, 220, 130, 255), width=2)
    d.line([x + 6, y + 12, x + 14, y + 3], fill=(110, 220, 130, 255), width=2)


def icon_cross(d, x, y):
    d.line([x + 3, y + 3, x + 12, y + 12], fill=(220, 70, 80, 255), width=2)
    d.line([x + 12, y + 3, x + 3, y + 12], fill=(220, 70, 80, 255), width=2)


def icon_hourglass(d, x, y):
    d.rectangle([x + 3, y + 1, x + 12, y + 2], fill=GOLD)
    d.rectangle([x + 3, y + 13, x + 12, y + 14], fill=GOLD)
    d.polygon([(x + 4, y + 3), (x + 11, y + 3), (x + 8, y + 7)], fill=(220, 225, 235, 255))
    d.polygon([(x + 4, y + 12), (x + 11, y + 12), (x + 8, y + 8)], fill=(220, 225, 235, 255))
    d.polygon([(x + 6, y + 11), (x + 9, y + 11), (x + 8, y + 9)], fill=GOLD_LIGHT)


def icon_crown(d, x, y):
    points = [(x + 2, y + 11), (x + 2, y + 5), (x + 5, y + 8), (x + 8, y + 3),
              (x + 11, y + 8), (x + 14, y + 5), (x + 14, y + 11)]
    d.polygon(points, fill=GOLD_LIGHT, outline=(120, 90, 18, 255))
    d.rectangle([x + 2, y + 11, x + 14, y + 13], fill=GOLD)
    d.point((x + 8, y + 10), fill=(200, 50, 60, 255))


def icon_gem(d, x, y):
    d.polygon([(x + 8, y + 2), (x + 13, y + 6), (x + 8, y + 14), (x + 3, y + 6)],
              fill=(80, 200, 235, 255), outline=(210, 250, 255, 255))
    d.line([x + 3, y + 6, x + 13, y + 6], fill=(210, 250, 255, 255))
    d.line([x + 8, y + 2, x + 8, y + 14], fill=(180, 240, 255, 255))


ICONS = [
    ("heart", icon_heart), ("star", icon_star), ("coin", icon_coin), ("skull", icon_skull),
    ("stairs", icon_stairs), ("potion", icon_potion), ("sword", icon_sword), ("bow", icon_bow),
    ("staff", icon_staff), ("boots", icon_boots), ("shield", icon_shield), ("flame", icon_flame),
    ("gear", icon_gear), ("door", icon_door), ("clock", icon_clock), ("scroll", icon_scroll),
    ("book", icon_book), ("chest", icon_chest), ("key", icon_key), ("talk", icon_talk),
    ("map", icon_map), ("pause", icon_pause), ("play", icon_play), ("check", icon_check),
    ("cross", icon_cross), ("hourglass", icon_hourglass), ("crown", icon_crown), ("gem", icon_gem),
]


def main():
    image = Image.new("RGBA", (WIDTH, HEIGHT), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    make_panel(draw)
    make_button(draw, 32, (30, 38, 64, 255), (95, 108, 153, 255), (60, 76, 116, 255))
    make_button(draw, 64, (44, 55, 92, 255), (232, 196, 74, 255), (255, 224, 120, 255))
    make_button(draw, 96, (18, 20, 28, 255), (52, 56, 70, 255), (30, 33, 44, 255))
    make_slot(draw)
    make_bars(draw)
    for index, (_, painter) in enumerate(ICONS):
        column = index % 8
        row = index // 8
        painter(draw, column * 16, 32 + row * 16)
    make_background(draw)
    output = Path("assets/ui/ui.png")
    output.parent.mkdir(parents=True, exist_ok=True)
    image.save(output)
    print(f"wrote {output} {WIDTH}x{HEIGHT}, {len(ICONS)} icons")


if __name__ == "__main__":
    main()
