"""Генератор листов боссов 64×64 (4 кадра × 3 ряда: idle/walk/attack)."""
from pathlib import Path

from PIL import Image, ImageDraw

SIZE = 64
COLUMNS = 4
OUT = Path("assets/sprites/bosses")


def outline(draw, points, fill, edge=(12, 10, 14, 255)):
    draw.polygon(points, fill=fill, outline=edge)


def bone_warden(draw, frame, row):
    bob = 1 if frame % 2 else 0
    if row == 1:
        bob = 2 if frame % 2 else 0
    top = 8 + bob
    # cape
    outline(draw, [(20, 26 + bob), (44, 26 + bob), (48, 56), (16, 56)],
            (62, 28, 38, 255))
    # legs
    left = 24 if row != 1 or frame % 2 == 0 else 22
    right = 38 if row != 1 or frame % 2 == 1 else 40
    draw.rectangle([left, 46, left + 6, 58], fill=(150, 150, 160, 255),
                   outline=(30, 28, 34, 255))
    draw.rectangle([right, 46, right + 6, 58], fill=(150, 150, 160, 255),
                   outline=(30, 28, 34, 255))
    # armor torso
    draw.rectangle([22, 26 + bob, 42, 48 + bob], fill=(55, 62, 78, 255),
                   outline=(18, 18, 24, 255))
    draw.rectangle([25, 30 + bob, 39, 43 + bob], fill=(34, 38, 48, 255))
    for yy in (32, 36, 40):
        draw.line([26, yy + bob, 38, yy + bob], fill=(168, 160, 138, 255))
    # shoulders
    draw.rectangle([18, 25 + bob, 26, 33 + bob], fill=(74, 82, 100, 255),
                   outline=(18, 18, 24, 255))
    draw.rectangle([38, 25 + bob, 46, 33 + bob], fill=(74, 82, 100, 255),
                   outline=(18, 18, 24, 255))
    # skull
    draw.rectangle([26, 10 + bob, 38, 24 + bob], fill=(222, 218, 198, 255),
                   outline=(40, 36, 32, 255))
    draw.rectangle([28, 14 + bob, 30, 18 + bob], fill=(20, 22, 28, 255))
    draw.rectangle([34, 14 + bob, 36, 18 + bob], fill=(20, 22, 28, 255))
    draw.line([31, 20 + bob, 33, 20 + bob], fill=(20, 22, 28, 255))
    # horns
    outline(draw, [(26, 11 + bob), (20, 4 + bob), (24, 13 + bob)],
            (190, 180, 150, 255))
    outline(draw, [(38, 11 + bob), (44, 4 + bob), (40, 13 + bob)],
            (190, 180, 150, 255))
    # staff
    staff_x = 50
    staff_top = 6 + bob
    if row == 2:
        staff_x += (4, 6, 10, 6)[frame]
        staff_top = (8, 2, 18, 10)[frame]
    draw.line([staff_x, staff_top, staff_x, 56], fill=(98, 70, 38, 255), width=3)
    draw.ellipse([staff_x - 5, staff_top - 5, staff_x + 5, staff_top + 5],
                 fill=(90, 220, 210, 255), outline=(220, 255, 250, 255))
    if row == 2 and frame >= 2:
        draw.ellipse([10, 40, 54, 62], outline=(90, 220, 210, 255), width=2)


def plague_brute(draw, frame, row):
    bob = 1 if frame % 2 else 0
    if row == 1:
        bob = 2 if frame % 2 else 0
    # legs
    left = 20 if row != 1 or frame % 2 == 0 else 18
    right = 42 if row != 1 or frame % 2 == 1 else 44
    draw.rectangle([left, 46, left + 8, 59], fill=(78, 104, 54, 255),
                   outline=(24, 30, 18, 255))
    draw.rectangle([right, 46, right + 8, 59], fill=(78, 104, 54, 255),
                   outline=(24, 30, 18, 255))
    # body
    draw.ellipse([14, 20 + bob, 50, 52 + bob], fill=(96, 130, 62, 255),
                 outline=(26, 34, 20, 255))
    draw.ellipse([22, 32 + bob, 42, 50 + bob], fill=(120, 150, 78, 255))
    # head
    draw.ellipse([24, 8 + bob, 42, 26 + bob], fill=(112, 146, 70, 255),
                 outline=(26, 34, 20, 255))
    draw.rectangle([28, 14 + bob, 31, 18 + bob], fill=(240, 220, 90, 255))
    draw.rectangle([36, 14 + bob, 39, 18 + bob], fill=(240, 220, 90, 255))
    draw.line([30, 21 + bob, 37, 21 + bob], fill=(30, 26, 22, 255))
    # tusks
    outline(draw, [(28, 22 + bob), (26, 27 + bob), (31, 23 + bob)],
            (226, 218, 190, 255))
    outline(draw, [(37, 22 + bob), (40, 27 + bob), (35, 23 + bob)],
            (226, 218, 190, 255))
    # shoulder spikes
    outline(draw, [(14, 24 + bob), (8, 16 + bob), (18, 21 + bob)],
            (198, 182, 150, 255))
    outline(draw, [(48, 24 + bob), (56, 16 + bob), (46, 21 + bob)],
            (198, 182, 150, 255))
    # club
    club_x = 52
    club_top = 18 + bob
    if row == 2:
        club_x = (52, 48, 42, 48)[frame]
        club_top = (18, 6, 34, 22)[frame]
    draw.line([club_x, club_top, 52, 50], fill=(98, 66, 38, 255), width=4)
    draw.ellipse([club_x - 8, club_top - 8, club_x + 8, club_top + 8],
                 fill=(120, 84, 48, 255), outline=(50, 34, 22, 255))
    if row == 2 and frame == 2:
        draw.ellipse([16, 38, 56, 60], outline=(150, 220, 90, 255), width=2)


def abyss_sorcerer(draw, frame, row):
    bob = 2 if frame % 2 else 0
    if row == 1:
        bob = 3 if frame % 2 else 0
    # robe
    outline(draw, [(32, 18 + bob), (48, 58), (16, 58)], (54, 34, 92, 255))
    outline(draw, [(32, 22 + bob), (44, 58), (20, 58)], (76, 48, 120, 255))
    # runes
    for yy in (38, 44, 50):
        draw.line([25, yy, 39, yy], fill=(90, 190, 210, 255))
    # hood
    draw.ellipse([23, 8 + bob, 41, 26 + bob], fill=(40, 26, 70, 255),
                 outline=(12, 10, 20, 255))
    draw.ellipse([27, 13 + bob, 37, 22 + bob], fill=(8, 8, 14, 255))
    draw.rectangle([30, 16 + bob, 32, 18 + bob], fill=(120, 240, 255, 255))
    draw.rectangle([34, 16 + bob, 36, 18 + bob], fill=(120, 240, 255, 255))
    # arms
    draw.line([24, 28 + bob, 14, 38 + bob], fill=(54, 34, 92, 255), width=4)
    draw.line([40, 28 + bob, 50, 38 + bob], fill=(54, 34, 92, 255), width=4)
    # orb
    orb_x = 52
    orb_y = 38 + bob
    if row == 2:
        orb_x = (52, 54, 56, 52)[frame]
        orb_y = (38, 30, 34, 42)[frame]
    radius = 7 if row != 2 else (7, 10, 12, 8)[frame]
    draw.ellipse([orb_x - radius, orb_y - radius, orb_x + radius, orb_y + radius],
                 fill=(80, 210, 235, 255), outline=(220, 250, 255, 255))
    draw.ellipse([orb_x - radius // 2, orb_y - radius // 2,
                  orb_x + radius // 2, orb_y + radius // 2],
                 fill=(220, 250, 255, 255))
    if row == 2 and frame == 2:
        draw.ellipse([8, 26, 58, 62], outline=(90, 220, 245, 255), width=2)


BOSSES = [
    ("bone_warden", bone_warden),
    ("plague_brute", plague_brute),
    ("abyss_sorcerer", abyss_sorcerer),
]


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for name, painter in BOSSES:
        sheet = Image.new("RGBA", (SIZE * COLUMNS, SIZE * 3), (0, 0, 0, 0))
        for row in range(3):
            for frame in range(COLUMNS):
                cell = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
                painter(ImageDraw.Draw(cell), frame, row)
                sheet.paste(cell, (frame * SIZE, row * SIZE))
        path = OUT / f"{name}.png"
        sheet.save(path)
        print(f"wrote {path} {sheet.width}x{sheet.height}")


if __name__ == "__main__":
    main()
