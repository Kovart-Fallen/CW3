# Источники и лицензии ассетов

Все ассеты проекта распространяются по свободным лицензиям; сторонние изображения используются из CC0-наборов 0x72 DungeonTileset II и Kenney Tiny Dungeon и перечислены ниже.

| Файл | Источник | Лицензия |
|------|----------|----------|
| `assets/tilesets/tiles.png` | Оригинальный пиксель-арт, созданный для проекта (стены, пол, лестница, акцент) | CC0 1.0 Universal |
| `assets/tilesets/hub.png` | Оригинальный ночной тайлсет 16×16: брусчатка, фасады, окна, навесы, фонари, лавки, арка портала | CC0 1.0 Universal |
| `assets/sprites/actors.png` | Оригинальный пиксель-арт: золото, портал, зелья | CC0 1.0 Universal |
| `assets/sprites/glow_warm.png`, `assets/sprites/glow_cool.png` | Оригинальные радиальные текстуры свечения | CC0 1.0 Universal |
| `assets/sprites/hub_npcs.png`, `assets/sprites/hub_props.png` | Kenney Tiny Dungeon (CC0): NPC-кузнец, алхимик, хранитель и расширенный набор мебели (19 спрайтов: наковальня, котёл, полки, шкаф, стойка, столы, табурет, бочка, сундук, броня, стойка оружия, кристалл, варианты книжных полок; горн дорисован для проекта) | CC0 1.0 Universal, см. `assets/sprites/LICENSE-kenney-tiny-dungeon.txt` |
| `assets/tilesets/interiors.png` | Kenney Tiny Dungeon (CC0): тайлсет интерьеров 16×16 (пол, каменные стены, двери, окна, факелы, мебель) | CC0 1.0 Universal, см. `assets/tilesets/LICENSE-kenney-tiny-dungeon.txt` |
| `assets/sprites/characters/*.png`, `assets/sprites/projectiles.png`, `assets/tilesets/dungeon.png` | 0x72 DungeonTileset II v1.7 (CC0); attack-ряды и tile-atlas собраны для проекта | CC0 1.0 Universal, см. `assets/sprites/LICENSE-0x72.txt` |
| `assets/fonts/DejaVuSans.ttf` | DejaVu Fonts | см. `assets/fonts/LICENSE-DejaVu.txt` (свободная лицензия DejaVu) |
| `assets/maps/hub.tmx` | Создана для проекта | CC0 1.0 Universal |
| `assets/maps/shops/*.tmx` | Сгенерированы `tools/generate_shop_interiors.py` для проекта | CC0 1.0 Universal |
| `tools/generate_interior_props.py` | Собирает `hub_props.png` из авторских спрайтов и тайлов Kenney Tiny Dungeon | CC0 1.0 Universal |
| `assets/dialogues/*.json` | Текст проекта | CC0 1.0 Universal |

CC0 1.0: https://creativecommons.org/publicdomain/zero/1.0/

Спрайты `actors.png`, `hub.png` и glow-текстуры нарисованы процедурно. Персонажи и монстры
взяты из 0x72 DungeonTileset II (CC0 1.0); attack-анимации являются производными кадрами
из CC0-исходников. NPC хаба, предметы лавок и тайлсет интерьеров — Kenney Tiny Dungeon
(CC0 1.0), см. `assets/sprites/LICENSE-kenney-tiny-dungeon.txt` и
`assets/tilesets/LICENSE-kenney-tiny-dungeon.txt`. В игре `chort` используется как RAT
(мелкий монстр), `skelet` — скелет, `goblin` — гоблин. `tilesets/tiles.png` остаётся для
Tiled-шаблонов комнат. При замене ассетов необходимо обновить эту таблицу и проверить,
что лицензия допускает коммерческое использование и изменение.
