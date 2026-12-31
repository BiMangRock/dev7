"""능력 아이콘(16x16)과 유령 말 그림을 그린다. 저장소 맨 위에서: python3 art/draw_icons.py
도형마다 왼쪽 위는 밝게, 오른쪽 아래는 어둡게 하고 전체에 어두운 테두리를 두른다."""
import json
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
TEXTURES = ROOT / '1.20.1/src/main/resources/assets/levelzombies/textures'
ICONS = {}

RED, PINK, GOLD, YELLOW = '#e8323f', '#ff6fae', '#f2b32a', '#ffd92e'
GREEN, LIME, TEAL, CYAN = '#4aa848', '#8fdc4e', '#2f9d92', '#7fdcff'
BLUE, PURPLE, BROWN, WOOD = '#3b82e0', '#9a55e0', '#8a5a34', '#a8703e'
STEEL, IRON, STONE, DARK = '#b9c4cf', '#dfe5ea', '#8b8f96', '#3a3d46'
BONE, SKIN, SOUL, ORANGE = '#ece7d2', '#5f9e4c', '#5fe0e6', '#ff8a1f'


def rgb(color):
    return tuple(int(color[i:i + 2], 16) for i in (1, 3, 5))


def mix(color, other, amount):
    return tuple(round(a + (b - a) * amount) for a, b in zip(rgb(color), rgb(other)))


class Icon:
    def __init__(self):
        self.pixels = {}

    def _paint(self, cells, color, flat=False):
        cells = {(x, y) for x, y in cells if 0 <= x < 16 and 0 <= y < 16}
        for x, y in cells:
            lit = (x - 1, y) not in cells or (x, y - 1) not in cells
            dim = (x + 1, y) not in cells or (x, y + 1) not in cells
            shade = rgb(color)
            if not flat and lit and not dim:
                shade = mix(color, '#ffffff', 0.45)
            elif not flat and dim and not lit:
                shade = mix(color, '#000022', 0.32)
            self.pixels[x, y] = shade
        return self

    def _mask(self, color, flat, draw):
        image = Image.new('1', (16, 16))
        draw(ImageDraw.Draw(image))
        return self._paint([(x, y) for x in range(16) for y in range(16) if image.getpixel((x, y))], color, flat)

    def poly(self, color, *points, flat=False):
        return self._mask(color, flat, lambda d: d.polygon(points, fill=1, outline=1))

    def rect(self, color, x0, y0, x1, y1, flat=False):
        return self._mask(color, flat, lambda d: d.rectangle((x0, y0, x1, y1), fill=1))

    def disc(self, color, x0, y0, x1, y1, flat=False):
        return self._mask(color, flat, lambda d: d.ellipse((x0, y0, x1, y1), fill=1))

    def ring(self, color, x0, y0, x1, y1, width=1, flat=True):
        return self._mask(color, flat, lambda d: d.ellipse((x0, y0, x1, y1), outline=1, width=width))

    def line(self, color, *points, width=1, flat=True):
        return self._mask(color, flat, lambda d: d.line(points, fill=1, width=width))

    def dots(self, color, *points):
        return self._paint(points, color, True)

    def grid(self, palette, rows, dx=0, dy=0):
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if key in palette and 0 <= x + dx < 16 and 0 <= y + dy < 16:
                    self.pixels[x + dx, y + dy] = rgb(palette[key])
        return self

    def clear(self, *points):
        for point in points:
            self.pixels.pop(point, None)
        return self

    def image(self, outline):
        image = Image.new('RGBA', (16, 16))
        for x, y in self.pixels:
            for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if (nx, ny) not in self.pixels and 0 <= nx < 16 and 0 <= ny < 16:
                    image.putpixel((nx, ny), (*rgb(outline), 255))
        for point, color in self.pixels.items():
            image.putpixel(point, (*color, 255))
        return image


def icon(name, outline='#1b1c26'):
    made = Icon()
    ICONS[name] = made, outline
    return made


# ---- 여러 그림에서 함께 쓰는 모양 ----

def heart(i, color, x=1, y=2, small=False):
    rows = ['.##.##.', '#######', '#######', '.#####.', '..###..', '...#...'] if small else [
        '..###...###...', '.#####.#####..', '.###########..', '.###########..', '.###########..', '..#########...',
        '...#######....', '....#####.....', '.....###......', '......#.......']
    return i._paint([(x + a, y + b) for b, row in enumerate(rows) for a, key in enumerate(row) if key == '#'], color)


def plus(i, color, x, y, arm=1, half=0):
    """가운데 (x, y), 팔 길이 arm, 굵기는 half * 2 + 1"""
    cells = [(a, b) for a in range(x - arm, x + arm + 1) for b in range(y - arm, y + arm + 1) if abs(a - x) <= half or abs(b - y) <= half]
    return i._paint(cells, color, arm < 2)


def head(i, x, y, skin=SKIN, eye='#14181c', size=8):
    i.rect(skin, x, y, x + size - 1, y + size - 1)
    row = y + size // 2
    i.dots(eye, (x + 1, row), (x + 2, row), (x + size - 3, row), (x + size - 2, row))
    return i.dots('#2f5a2a', *[(a, y + size - 2) for a in range(x + size // 2 - 1, x + size // 2 + 1)])


def skull(i, x, y, color=BONE, eye='#1d1430'):
    i._paint([(x + a, y + b) for b, row in enumerate(['.######.', '########', '########', '########', '########', '.######.', '.######.', '.#.##.#.'])
              for a, key in enumerate(row) if key == '#'], color)
    return i.dots(eye, (x + 1, y + 3), (x + 2, y + 3), (x + 1, y + 4), (x + 2, y + 4), (x + 5, y + 3), (x + 6, y + 3), (x + 5, y + 4),
                  (x + 6, y + 4), (x + 3, y + 5), (x + 4, y + 5))


def trident(i, color, x=2, top=1, bottom=15):
    """똑바로 선 삼지창. 폭 11"""
    i.rect(BROWN if color != RED else '#6e1a22', x + 5, top + 7, x + 6, bottom)
    cells = [(x + a, top + b) for b, row in enumerate(['#....##....#', '##...##...##', '##...##...##', '##...##...##', '##...##...##', '############', '.##########.'])
             for a, key in enumerate(row) if key == '#']
    return i._paint(cells, color)


def small_trident(i, color, x, y):
    i.rect(BROWN, x + 2, y + 4, x + 2, y + 9)
    return i._paint([(x + a, y + b) for b, row in enumerate(['#.#.#', '#.#.#', '#####', '..#..']) for a, key in enumerate(row) if key == '#'], color)


def side_arrow(i, x, y, length=11):
    """오른쪽을 보는 화살"""
    i.line(WOOD, (x, y), (x + length - 3, y)).dots('#ffffff', (x, y - 1), (x, y + 1), (x + 1, y - 1), (x + 1, y + 1))
    return i.dots(STEEL, (x + length - 2, y - 1), (x + length - 2, y), (x + length - 2, y + 1), (x + length - 1, y))


def sword(i, blade=STEEL, hilt=GOLD, flip=False):
    m = (lambda x: 15 - x) if flip else (lambda x: x)
    i._paint([(m(x), 15 - x - k) for x in range(6, 14) for k in (0, 1)], blade)
    i._paint([(m(a), b) for a, b in ((3, 8), (4, 9), (5, 10), (6, 11), (7, 12), (4, 8), (5, 9), (6, 10), (7, 11))], hilt)
    return i._paint([(m(a), b) for a, b in ((4, 11), (3, 12), (2, 13), (3, 11), (2, 12), (4, 12), (3, 13))], BROWN)


def shield(i, color, x=2, y=2, w=12, h=12):
    return i.poly(color, (x, y + 1), (x + w // 2, y), (x + w - 1, y + 1), (x + w - 1, y + h // 2), (x + w // 2, y + h - 1), (x + w // 2 - 1, y + h - 1),
                  (x, y + h // 2))


def chevrons(i, color, x=10, y=11):
    return i.dots(color, *[(x + k + d, y + r) for k in (0, 3) for r, d in ((0, 0), (1, 1), (2, 2), (3, 1), (4, 0))])


def up(i, color, x, y):
    return i._paint([(x + 2, y), (x + 1, y + 1), (x + 2, y + 1), (x + 3, y + 1)] + [(x + a, y + 2) for a in range(5)]
                    + [(x + a, y + b) for a in (1, 2, 3) for b in (3, 4, 5)], color)


def cloud(i, color, y=3):
    return i._mask(color, False, lambda d: (d.ellipse((1, y + 2, 7, y + 7), fill=1), d.ellipse((4, y - 1, 11, y + 6), fill=1),
                                            d.ellipse((8, y + 1, 14, y + 7), fill=1), d.rectangle((4, y + 4, 11, y + 7), fill=1)))


def bolt(i, x, y):
    return i._paint([(x + a, y + b) for b, row in enumerate(['..##', '.##.', '####', '..##', '.##.', '.#..']) for a, key in enumerate(row) if key == '#'], YELLOW)


def flag(i, color):
    i.rect(WOOD, 3, 1, 4, 14)
    return i.poly(color, (5, 2), (13, 2), (11, 5), (13, 9), (5, 9))


HORSE = ['......#.#.......', '.....####.......', '....#######.....', '...##########...', '..############..', '..#############.', '.######..######.',
         '.#####....####..', '.######.........', '.#######........', '..#######.......', '..########......', '.#########......', '.##########.....']


def horse(i, coat, mane, eye):
    cells = [(a, b + 1) for b, row in enumerate(HORSE) for a, key in enumerate(row) if key == '#']
    i._paint(cells, coat)
    i._paint([(4, 3), (3, 4), (2, 5), (2, 6), (1, 7), (1, 8), (1, 9), (1, 10), (3, 5), (3, 6), (2, 7), (2, 8), (2, 9), (2, 10), (2, 11)], mane, True)
    return i.dots(eye, (8, 5), (9, 5))


def potion(i, liquid):
    i.rect(IRON, 6, 3, 9, 6).rect(WOOD, 6, 1, 9, 2)
    i.disc('#cfe0ea', 2, 5, 13, 14)
    return i.disc(liquid, 3, 7, 12, 13)


def grave(i):
    i.poly(STONE, (3, 5), (5, 2), (9, 2), (11, 5), (11, 13), (3, 13))
    return i.dots('#4d5058', (7, 5), (7, 6), (7, 7), (7, 8), (7, 9), (6, 6), (8, 6), (5, 6), (9, 6)).rect('#6b4a2b', 1, 13, 13, 14)


# ---- 기본 ----
heart(icon('max_health', '#4a0a14'), RED).dots('#ffd0d4', (4, 4), (5, 4), (4, 5))
sword(icon('attack'))
i = icon('hunter', '#33200f')
i.disc(BROWN, 4, 7, 11, 13).disc(BROWN, 1, 5, 3, 8).disc(BROWN, 4, 2, 6, 5).disc(BROWN, 9, 2, 11, 5).disc(BROWN, 12, 5, 14, 8)

# ---- 하급 ----
i = icon('swift', '#0f3440')
i.poly('#38b6d8', (6, 2), (10, 2), (10, 8), (14, 10), (14, 12), (6, 12)).rect('#e8f6fb', 6, 12, 14, 13).rect('#ffffff', 6, 2, 10, 3)
i.line('#bdefff', (1, 5), (4, 5)).line('#bdefff', (2, 8), (4, 8)).line('#bdefff', (0, 11), (4, 11))
i = icon('tough')
i.poly(STEEL, (1, 3), (5, 2), (6, 4), (9, 4), (10, 2), (14, 3), (14, 7), (12, 7), (12, 13), (3, 13), (3, 7), (1, 7))
i.line('#7b8794', (7, 6), (7, 12)).line('#7b8794', (5, 9), (10, 9))
i = icon('heavy')
i.rect('#6d7480', 2, 3, 13, 6).poly('#6d7480', (0, 4), (3, 4), (3, 6)).rect('#5a606b', 6, 7, 10, 10).rect('#6d7480', 3, 11, 12, 13)
i = heart(icon('persistent', '#16301a'), GREEN)
i.line('#e9e4c9', (5, 5), (10, 10), width=2).dots('#7a5a3a', (6, 6), (8, 8), (10, 10)).dots('#1d3a20', (10, 4), (9, 5), (11, 5), (4, 8), (5, 9))
i = icon('light', '#2c3a4c')
i.poly('#eef4fa', (13, 1), (14, 5), (10, 10), (5, 12), (4, 10), (6, 5)).line('#9db4c8', (13, 2), (2, 13)).clear((9, 11), (12, 8))
i = icon('venom', '#1b2a14')
i.rect('#a33a4c', 1, 1, 14, 4).poly('#fbfbf0', (3, 4), (6, 4), (5, 10), (4, 10)).poly('#fbfbf0', (9, 4), (12, 4), (11, 10), (10, 10))
i.disc(LIME, 3, 11, 5, 14).disc(LIME, 10, 11, 12, 14)

# ---- 중급 ----
i = icon('slam')
i.line(WOOD, (3, 14), (10, 7), width=2).poly(STONE, (6, 2), (9, 0), (15, 6), (13, 9)).dots(YELLOW, (1, 3), (3, 5), (2, 8), (4, 1), (11, 12), (13, 11), (14, 13))
i = icon('infectious', '#12301a')
i.line(LIME, (7, 1), (7, 14)).line(LIME, (1, 7), (14, 7)).line(LIME, (3, 3), (12, 12)).line(LIME, (12, 3), (3, 12)).disc('#5cbf46', 3, 3, 12, 12)
i.dots('#1f5a2a', (6, 6), (9, 5), (7, 9), (10, 9), (5, 8), (8, 7)).dots(LIME, (7, 0), (7, 15), (0, 7), (15, 7), (2, 2), (13, 13), (13, 2), (2, 13))
i = icon('giant')
i.rect('#2f8fa8', 3, 7, 12, 11).rect('#4a45a0', 4, 12, 6, 15).rect('#4a45a0', 9, 12, 11, 15).rect(SKIN, 1, 7, 2, 12).rect(SKIN, 13, 7, 14, 12)
head(i, 4, 0, size=8)
i = icon('berserk', '#3a0808')
head(i, 2, 3, '#d23636', '#ffe14a', 12).line('#5a0d0d', (3, 6), (6, 8)).line('#5a0d0d', (12, 6), (9, 8))
i.rect('#3a0808', 5, 11, 10, 13, flat=True).dots('#ffffff', (5, 11), (7, 11), (9, 11), (6, 13), (8, 13), (10, 13)).dots('#ff9a4a', (3, 1), (7, 1), (11, 1), (5, 0), (9, 0))
i = potion(icon('cursed', '#1e0f33'), '#7b35c9')
i.dots('#1e0f33', (6, 9), (9, 9), (6, 11), (7, 12), (8, 12), (9, 11)).dots('#d9a8ff', (4, 9))
i = icon('wrecker')
i.rect('#b0523c', 1, 4, 14, 14, flat=True)
for y in (4, 8, 12):
    i.line('#d9c4b0', (1, y), (14, y))
i.line('#d9c4b0', (5, 5), (5, 7)).line('#d9c4b0', (11, 5), (11, 7)).line('#d9c4b0', (8, 9), (8, 11)).line('#d9c4b0', (4, 13), (4, 14)).line('#d9c4b0', (12, 13), (12, 14))
i.line('#1b1c26', (8, 1), (7, 5), (9, 7), (6, 10), (8, 12), (7, 15), width=2).clear((7, 4), (8, 4), (9, 4), (6, 4), (7, 5), (8, 5))
i = icon('thorns', '#12301a')
i.rect('#3f9a48', 5, 1, 10, 14).rect('#3f9a48', 1, 5, 3, 9).rect('#3f9a48', 3, 8, 5, 9).rect('#3f9a48', 12, 3, 14, 7).rect('#3f9a48', 10, 6, 12, 7)
i.dots('#f4f7d0', (6, 3), (9, 5), (7, 7), (6, 11), (9, 10), (8, 13), (2, 6), (13, 4))
i = icon('explosive')
i.disc('#3c404c', 1, 4, 11, 14).rect(STONE, 8, 3, 11, 6).line(WOOD, (10, 3), (12, 1)).dots('#8f97a8', (4, 7), (5, 6), (4, 8))
i.dots(YELLOW, (13, 1), (13, 0), (14, 1)).dots(ORANGE, (13, 2), (14, 3), (15, 0), (12, 0))
i = heart(icon('last_stand', '#4a0a14'), '#c22a38')
i.line('#1b0a10', (7, 3), (6, 5), (9, 7), (6, 9), (8, 11), width=1).dots(YELLOW, (1, 1), (14, 1), (13, 12), (2, 12))
i = icon('leaper')
i.rect(STONE, 3, 13, 12, 14).line(STEEL, (4, 12), (11, 10), (4, 8), (11, 6), (4, 4), width=2).rect(GREEN, 2, 1, 13, 3)
shield(icon('guardian', '#4d3205'), GOLD).rect('#fff2b8', 7, 4, 8, 11, flat=True).rect('#fff2b8', 4, 6, 11, 7, flat=True)
i = icon('mending_aura', '#123a22')
i.ring('#7ff0a0', 0, 0, 15, 15).ring('#3fae62', 2, 2, 13, 13)
plus(i, '#5fe07e', 7, 7, 3, 1)
i = icon('terror', '#20233a')
i._mask('#e6e9f7', False, lambda d: (d.ellipse((2, 1, 13, 12), fill=1), d.rectangle((2, 7, 13, 13), fill=1)))
i.clear((4, 13), (5, 13), (9, 13), (10, 13)).rect('#20233a', 4, 5, 5, 7, True).rect('#20233a', 10, 5, 11, 7, True).rect('#20233a', 7, 8, 8, 11, True)
trident(icon('trident_revenge', '#2b0a10'), RED).dots(YELLOW, (0, 9), (2, 11), (0, 13), (15, 9), (13, 11), (15, 13))
i = icon('gluttony', '#3a1a0c')
i.line(BONE, (9, 9), (13, 13), width=2, flat=False).dots(BONE, (14, 12), (12, 14), (14, 14)).disc('#c4622e', 1, 1, 10, 10).dots('#f2b07a', (3, 4), (4, 3), (3, 5))
i = icon('soul_siphon', '#0c3440')
i.poly(SOUL, (7, 1), (10, 5), (13, 6), (13, 11), (10, 14), (5, 14), (2, 11), (2, 7), (5, 7)).dots('#0c3440', (5, 9), (6, 9), (9, 9), (10, 9), (7, 11), (8, 11), (7, 12), (8, 12))
i = icon('fellowship', '#22303c')
i.rect('#5a9a4a', 2, 1, 6, 6).rect('#5a9a4a', 1, 8, 6, 13).rect('#7ab8f0', 9, 1, 13, 6).rect('#7ab8f0', 9, 8, 14, 13)
i.dots('#ff3a24', (3, 3), (5, 3)).dots('#ffffff', (10, 3), (12, 3)).dots('#22303c', (3, 5), (4, 5), (5, 5), (10, 5), (11, 5), (12, 5))
i.poly('#e8323f', (5, 8), (6, 7), (7, 8), (8, 8), (9, 7), (10, 8), (10, 10), (8, 12), (7, 12), (5, 10)).dots('#ffb0b8', (6, 8))
i = icon('splitting', '#173a14')
i.rect('#78cc55', 0, 5, 6, 11).rect('#78cc55', 9, 5, 15, 11)
i.dots('#173a14', (1, 7), (2, 7), (4, 7), (5, 7), (3, 9), (10, 7), (11, 7), (13, 7), (14, 7), (12, 9)).line('#ffffff', (7, 2), (7, 4)).line('#ffffff', (8, 6), (8, 8)).line('#ffffff', (7, 10), (7, 13))

# ---- 상급 ----
i = icon('twin')
head(head(i, 6, 1, '#7a8f6a'), 1, 6)
i = icon('summoner', '#0f2a2e')
i._mask('#37a58f', False, lambda d: (d.ellipse((3, 1, 12, 12), fill=1), d.ellipse((2, 5, 13, 14), fill=1)))
i.dots('#9ff0c0', (5, 5), (6, 5), (5, 6), (9, 4), (10, 8), (11, 8), (10, 9), (6, 10), (7, 10), (6, 11), (4, 9), (9, 12))
i = icon('commander', '#4d3205')
i.poly(GOLD, (1, 4), (4, 7), (7, 2), (8, 2), (11, 7), (14, 4), (13, 12), (2, 12)).rect('#d9891a', 2, 11, 13, 13).dots(RED, (7, 9), (8, 9), (7, 8), (8, 8)).dots(CYAN, (4, 9), (11, 9))
i = icon('invisible')
i.poly('#f4f7fa', (1, 7), (5, 4), (10, 4), (14, 7), (10, 11), (5, 11)).disc(BLUE, 5, 5, 9, 9).dots('#10141c', (7, 7)).line(RED, (2, 13), (13, 2), width=2)
i = icon('stealth', '#0c0e16')
i.poly('#454b60', (7, 1), (12, 4), (13, 10), (14, 14), (1, 14), (2, 10), (3, 4)).disc('#12141d', 4, 5, 11, 11, flat=True).dots('#ff5a5a', (5, 8), (6, 8), (9, 8), (10, 8))
i = icon('blink', '#08302e')
i.disc('#1f8f86', 1, 1, 13, 13).disc('#0c4f4c', 4, 4, 10, 10).rect('#0a2024', 6, 4, 8, 10, flat=True).dots('#c9fff2', (3, 4), (4, 3)).dots('#d07bff', (14, 1), (15, 4), (1, 14), (13, 14))
i = icon('flying', '#2c3a4c')
i.poly('#e9f1fa', (14, 2), (14, 9), (10, 13), (9, 11), (6, 12), (6, 9), (3, 9), (4, 6), (1, 5), (7, 3)).line('#9db4c8', (12, 5), (6, 6)).line('#9db4c8', (12, 8), (8, 9))
i = icon('digger')
i.line(WOOD, (2, 13), (8, 7), width=2).poly(STEEL, (7, 5), (10, 2), (14, 1), (13, 5), (10, 8)).dots(BROWN, (1, 14), (2, 14), (1, 13))
i = shield(icon('arrow_proof'), '#5a7fa8', 6, 1, 10, 14)
side_arrow(i, 0, 7, 8).dots(YELLOW, (9, 5), (10, 7), (9, 9))
i = potion(icon('magic_proof', '#33104a'), '#d154d8')
i.line('#ffffff', (3, 13), (13, 3), width=2).line('#ffffff', (3, 3), (13, 13), width=2)
i = icon('magnet_pull', '#33060c')
i._mask(RED, False, lambda d: (d.ellipse((2, 4, 13, 14), fill=1), d.rectangle((2, 2, 13, 9), fill=1)))
i.clear(*[(x, y) for x in range(6, 10) for y in range(0, 10)]).rect(IRON, 2, 1, 5, 4).rect(IRON, 10, 1, 13, 4)
# 이빨 난 입이 금빛 구슬과 아이템을 삼킨다
i = icon('absorption', '#1a0a26')
i.disc(PURPLE, 0, 1, 15, 15).disc('#2a0b3a', 3, 4, 12, 13, flat=True)
i.dots('#ffffff', (4, 5), (4, 6), (7, 4), (7, 5), (11, 5), (11, 6), (5, 11), (5, 10), (8, 13), (8, 12), (11, 11), (11, 10))
i.rect(GOLD, 7, 7, 9, 9).dots('#fff6b0', (7, 7)).dots(LIME, (6, 9), (10, 7), (9, 10))
i = icon('stacking', '#21104a')
for y, color in ((9, BLUE), (6, PURPLE), (3, GOLD)):
    i.poly(color, (7, y - 2), (8, y - 2), (14, y + 1), (8, y + 4), (7, y + 4), (1, y + 1))

# 적응: 금테 두른 하얀 판에 검이 튕긴다
i = icon('adapt', '#3a2a10')
i.poly('#e0b040', (8, 0), (14, 4), (14, 11), (8, 15), (7, 15), (1, 11), (1, 4), (7, 0)).poly('#e4e8ea', (7, 2), (8, 2), (12, 5), (12, 10), (8, 13), (7, 13), (3, 10), (3, 5))
i.rect('#8a94a4', 7, 3, 8, 12, True).rect('#8a94a4', 4, 7, 11, 8, True).disc('#ffdc78', 5, 5, 10, 10)
# 영역 전개: 검은 해와 분홍 불꽃
i = icon('domain', '#1a0614')
i.disc('#ff3d9a', 0, 0, 15, 15).disc('#ffd8ec', 2, 2, 13, 13).disc('#0a0814', 3, 3, 12, 12, True).dots('#ffffff', (6, 6), (10, 9)).dots('#9ab8ff', (9, 5), (6, 10)).dots('#ff9ad0', (8, 8))
# 복사: 겹친 두 거울
i = icon('copy', '#1a2040')
i.rect('#8c9cc8', 1, 1, 9, 10).rect('#28e0f0', 2, 2, 8, 3, True).rect('#dce8fa', 6, 5, 14, 14).line('#ffffff', (8, 12), (12, 8)).line('#ff4ab0', (7, 13), (13, 13)).line('#ffe040', (13, 7), (13, 12))
# 사망 선고: 해골 뒤의 시계
i = icon('doom', '#1a0608')
i.disc('#c89038', 0, 0, 15, 15).disc('#2a1418', 2, 2, 13, 13, True).rect('#ff9030', 7, 1, 8, 2, True).rect('#ff9030', 13, 7, 14, 8, True)
i.disc('#ece7d2', 3, 3, 12, 10).rect('#ece7d2', 5, 9, 10, 13).rect('#1a0608', 4, 6, 6, 8, True).rect('#1a0608', 9, 6, 11, 8, True).dots('#ff3a30', (5, 7), (10, 7)).dots('#1a0608', (6, 12), (8, 12), (10, 12), (6, 13), (8, 13), (10, 13))
# 봉인: 부적과 자물쇠
i = icon('seal', '#2a1408')
i.rect('#f4cc50', 1, 0, 8, 14).line('#c81c1c', (3, 2), (6, 2)).line('#c81c1c', (4, 1), (4, 7)).line('#c81c1c', (2, 5), (6, 5)).line('#c81c1c', (3, 8), (5, 10))
i.ring('#b4bece', 7, 4, 13, 11, 2).rect('#d8a83c', 6, 8, 14, 14).rect('#2a1408', 10, 10, 10, 12, True)

# ---- 신화 ----
i = trident(icon('poseidon', '#0a2c55'), '#4fe0d8', 2, 0)
i.poly('#2f78e0', (0, 12), (3, 10), (6, 12), (9, 10), (12, 12), (15, 10), (15, 15), (0, 15)).dots('#d8f4ff', (3, 10), (2, 11), (9, 10), (8, 11), (15, 10), (14, 11))
i = icon('midas', '#5a3a05')
i.rect(GOLD, 4, 7, 12, 14).rect(GOLD, 4, 2, 5, 8).rect(GOLD, 7, 1, 8, 8).rect(GOLD, 10, 2, 11, 8).poly(GOLD, (1, 7), (2, 7), (4, 10), (4, 12))
i.dots('#fff8c8', (13, 1), (13, 3), (12, 2), (14, 2), (13, 2), (1, 3))
i = icon('chronos', '#3a2208')
i.poly('#cfeaf5', (4, 3), (11, 3), (8, 7), (11, 12), (4, 12), (7, 7)).rect(GOLD, 2, 1, 13, 2).rect(GOLD, 2, 13, 13, 14)
i.poly('#f0b64a', (5, 5), (10, 5), (8, 7), (7, 7)).poly('#f0b64a', (7, 10), (8, 10), (10, 12), (5, 12)).dots('#f0b64a', (7, 8), (7, 9))
i = icon('nyx', '#150f33')
i.disc('#b9a6ff', 1, 1, 13, 14).clear(*[(x, y) for x in range(16) for y in range(16) if (x - 10.5) ** 2 + (y - 5.5) ** 2 < 30])
i.dots('#fff6c0', (10, 3), (9, 4), (10, 4), (11, 4), (10, 5), (13, 8), (8, 8))
i = icon('apollo', '#6a3205')
for a, b in (((7, 0), (7, 15)), ((0, 7), (15, 7)), ((2, 2), (13, 13)), ((13, 2), (2, 13))):
    i.line(ORANGE, a, b, width=2)
i.disc(YELLOW, 3, 3, 12, 12).dots('#fffbd6', (5, 5), (6, 5), (5, 6), (6, 6))
i = icon('titan', '#26221c')
i.rect('#9c8f7a', 2, 3, 13, 9).rect('#9c8f7a', 4, 9, 12, 14).line('#5d5344', (5, 3), (5, 8)).line('#5d5344', (8, 3), (8, 8)).line('#5d5344', (11, 3), (11, 8))
i.rect('#9c8f7a', 1, 7, 7, 9).rect(GOLD, 4, 12, 12, 14)
i = icon('aion', '#4d3205')
i.disc(GOLD, 1, 1, 14, 14).disc('#fff9e2', 3, 3, 12, 12, flat=True).line('#3a2a50', (7, 4), (7, 8)).line('#3a2a50', (7, 8), (10, 8))
i.dots('#b07a1a', (7, 3), (12, 7), (7, 12), (3, 7))
up(i, '#53d86a', 10, 9)

# ---- 삼지창과 기마병 ----
i = icon('trident_volley', '#0f3038')
for x, y in ((0, 5), (11, 5), (5, 1)):
    small_trident(i, '#49c5bd', x, y)
i = trident(icon('throw_damage', '#0f3038'), '#49c5bd', 0)
up(i, RED, 10, 9)
i = icon('range')
i.ring(IRON, 2, 2, 13, 13, 2).line(RED, (7, 0), (7, 4), width=2).line(RED, (7, 11), (7, 15), width=2).line(RED, (0, 7), (4, 7), width=2).line(RED, (11, 7), (15, 7), width=2)
i.dots(RED, (7, 7), (8, 7), (7, 8), (8, 8))
i = icon('quick_aim')
i.rect(STEEL, 6, 0, 9, 2).disc(STEEL, 1, 2, 14, 15).disc('#ffffff', 3, 4, 12, 13, flat=True).poly(RED, (7, 8), (7, 4), (11, 7), flat=True).dots('#23252e', (7, 8), (8, 8), (7, 9))
bolt(cloud(icon('lightning', '#20283c'), '#93a4c4', 2), 6, 9)
i = icon('pierce')
i.rect('#7d8794', 6, 2, 9, 13).line(WOOD, (0, 7), (11, 7), width=2).poly(STEEL, (11, 4), (15, 7), (15, 8), (11, 11)).dots(YELLOW, (4, 4), (4, 11), (3, 3), (3, 12))
i = icon('precise_shot', '#3a0c10')
i.disc(RED, 0, 3, 12, 15).disc('#ffffff', 2, 5, 10, 13, flat=True).disc(RED, 4, 7, 8, 11, flat=True)
i.line(WOOD, (6, 9), (13, 2)).dots('#ffffff', (13, 1), (14, 2), (12, 1), (14, 3), (14, 1))
i = icon('rapid_volley')
for x, y in ((3, 3), (1, 8), (4, 13)):
    side_arrow(i, x, y)
i = horse(icon('war_horse', '#2a180c'), '#9b6236', '#3b2413', '#14100c')
i.poly(STEEL, (7, 3), (10, 3), (13, 6), (10, 6)).line(GOLD, (3, 11), (9, 11)).line(GOLD, (3, 13), (9, 13))

# ---- 살인자 ----
i = icon('cruelty')
i.line(WOOD, (3, 14), (11, 3), width=2).poly(STEEL, (7, 1), (13, 1), (14, 8), (10, 7), (8, 5)).dots(RED, (13, 5), (14, 6), (13, 6), (14, 7), (13, 7), (12, 7), (14, 8), (14, 10), (13, 11), (14, 11))
i = icon('offering', '#2f1c10')
i.rect('#c99072', 3, 1, 12, 13).line('#4a2f1e', (4, 5), (11, 5)).dots('#ffffff', (4, 7), (11, 7)).dots('#2f8a4a', (5, 7), (10, 7)).rect('#b0745a', 6, 7, 9, 12).rect('#6b4a35', 2, 13, 13, 15)
i = icon('killing_instinct', '#2b050a')
i.poly('#ffb9b0', (0, 7), (4, 3), (11, 3), (15, 7), (11, 12), (4, 12)).disc(RED, 4, 3, 11, 12).rect('#1a0206', 7, 4, 8, 11, flat=True).dots('#ffffff', (6, 5))
i = icon('blood_scent', '#3a050c')
for x, y in ((1, 7), (9, 8), (5, 0)):
    i.poly(RED, (x + 2, y), (x + 4, y + 4), (x + 3, y + 6), (x + 1, y + 6), (x, y + 4)).dots('#ffc4c4', (x + 1, y + 4))

# ---- 네크로맨서 ----
i = icon('raise_dead', '#1e2a16')
i.rect(SKIN, 5, 6, 10, 12).rect(SKIN, 4, 2, 5, 7).rect(SKIN, 7, 1, 8, 7).rect(SKIN, 10, 2, 11, 7).rect(SKIN, 2, 7, 4, 8)
i.poly('#7a5230', (0, 15), (2, 12), (13, 12), (15, 15)).line('#6fbf45', (2, 11), (4, 11)).line('#6fbf45', (11, 11), (13, 11))
i = icon('sacrifice')
i.line(BONE, (2, 2), (13, 13), width=2, flat=False).line(BONE, (13, 2), (2, 13), width=2, flat=False)
i.dots(BONE, (1, 3), (3, 1), (12, 1), (14, 3), (1, 12), (3, 14), (14, 12), (12, 14))
heart(i, RED, 4, 5, small=True)
i = icon('soul_harvest', '#14202c')
i.line(WOOD, (5, 14), (10, 2), width=2).poly(STEEL, (11, 1), (6, 1), (2, 4), (0, 8), (4, 6), (10, 5)).dots(SOUL, (12, 9), (13, 10), (12, 10), (13, 11), (12, 11), (11, 10), (12, 8))
chevrons(grave(icon('fast_raise')), LIME, 9, 9)
i = icon('hard_bone', '#33302a')
i.line(BONE, (4, 11), (11, 4), width=3, flat=False).disc(BONE, 1, 9, 4, 12).disc(BONE, 3, 11, 6, 14).disc(BONE, 9, 1, 12, 4).disc(BONE, 11, 3, 14, 6)
i = icon('sharp_claw', '#3a050c')
for x in (1, 5, 9):
    i.poly('#ff5a5a', (x + 4, 1), (x + 5, 2), (x + 3, 9), (x, 14), (x + 1, 8))

# ---- 힐러 ----
plus(icon('heal', '#0d3a1c'), '#4fd36b', 7, 7, 6, 2)
heart(icon('overheal', '#5a3a05'), YELLOW).dots('#fffbd6', (4, 4), (5, 4), (4, 5))
i = icon('sharing', '#4a0a14')
heart(heart(i, RED, 0, 1, small=True), '#5fe07e', 8, 9, small=True).line('#ffffff', (9, 3), (11, 3), (11, 6)).dots('#ffffff', (10, 6), (12, 6)).line('#ffffff', (6, 12), (4, 12), (4, 9)).dots('#ffffff', (3, 9), (5, 9))
i = icon('last_prayer', '#3a2a14')
i.rect('#f3ead0', 5, 7, 10, 13).rect(GOLD, 3, 13, 12, 14).poly(ORANGE, (7, 0), (9, 3), (8, 6), (7, 6), (5, 3)).dots('#fff6b0', (7, 3), (7, 4), (7, 5))
i = plus(icon('heal_range', '#0d3a1c'), '#4fd36b', 7, 7, 3, 1)
for sx, sy, dx, dy in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
    i.dots('#ffffff', (sx, sy), (sx + dx, sy), (sx + 2 * dx, sy), (sx, sy + dy), (sx, sy + 2 * dy), (sx + dx, sy + dy))
chevrons(plus(icon('fast_heal', '#0d3a1c'), '#4fd36b', 5, 5, 4, 1), YELLOW, 8, 10)
i = icon('mass_heal', '#0d3a1c')
for x, y in ((7, 3), (3, 10), (11, 10)):
    plus(i, '#4fd36b', x, y, 3, 1)
i = icon('purify')
i.poly(STEEL, (2, 5), (13, 5), (11, 14), (4, 14)).disc('#ffffff', 2, 3, 13, 7, flat=True).line('#8d98a4', (2, 4), (4, 1), (11, 1), (13, 4)).dots(CYAN, (0, 1), (15, 9), (0, 10))

# ---- 지휘관 ----
heart(flag(icon('banner', '#123a22'), '#3fae5c'), '#ffffff', 5, 3, small=True)
shield(shield(icon('escort'), '#5a7fa8', 6, 1, 9, 10), GOLD, 1, 4, 9, 11)
sword(sword(icon('avenge_order', '#3a050c'), '#ff6a5a', '#5a1a1a', flip=True), '#ff6a5a', '#5a1a1a')
i = icon('command_range')
i.ring(GOLD, 0, 0, 15, 15).ring('#c98f22', 3, 3, 12, 12).rect(WOOD, 6, 4, 6, 11).poly(RED, (7, 4), (11, 5), (7, 8))
i = icon('battle_cry', '#33200f')
i.poly('#d9b47a', (1, 9), (3, 12), (9, 11), (13, 6), (13, 1), (9, 5), (4, 8)).poly('#6e4a26', (12, 1), (14, 1), (14, 7), (12, 7)).line(GOLD, (6, 8), (7, 11)).dots(YELLOW, (1, 3), (3, 5), (4, 2))
i = icon('iron_formation')
i._mask('#cfd6dd', False, lambda d: (d.ellipse((2, 1, 13, 12), fill=1), d.rectangle((2, 6, 13, 14), fill=1)))
i.rect('#23252e', 4, 7, 11, 8, flat=True).rect('#23252e', 7, 8, 8, 14, flat=True).rect('#8b96a3', 7, 1, 8, 6, flat=True)

# ---- 상위 스킬 ----
i = skull(icon('dead_lord', '#1b1030'), 4, 7, BONE, '#4be3d6')
i.poly(GOLD, (3, 1), (5, 3), (7, 0), (8, 0), (10, 3), (12, 1), (12, 6), (3, 6)).dots(RED, (7, 4), (8, 4))
i = icon('blood_feast', '#33060c')
i.poly(GOLD, (2, 2), (13, 2), (11, 8), (8, 9), (7, 9), (4, 8)).rect(RED, 3, 2, 12, 3, flat=True).rect(GOLD, 7, 9, 8, 12).rect(GOLD, 4, 13, 11, 14).dots(RED, (12, 4), (12, 5), (12, 6), (12, 7), (4, 4), (4, 5))
i = icon('revival_light', '#5a4205')
i.poly('#fff6c0', (3, 0), (12, 0), (14, 15), (1, 15), flat=True).ring('#d9891a', 5, 1, 10, 7, 2).line('#d9891a', (7, 7), (7, 14), width=2).line('#d9891a', (4, 9), (11, 9), width=2)
i = icon('all_out_attack', '#3a050c')
i.disc('#ffffff', 5, 5, 10, 10, flat=True).disc(RED, 6, 6, 9, 9)
i.poly('#ff6a5a', (0, 4), (0, 11), (4, 8), (4, 7)).poly('#ff6a5a', (15, 4), (15, 11), (11, 8), (11, 7)).poly('#ff6a5a', (4, 0), (11, 0), (8, 4), (7, 4)).poly('#ff6a5a', (4, 15), (11, 15), (8, 11), (7, 11))
i = horse(icon('ghost_cavalry', '#0c3a48'), '#8fe6ee', '#d8fbff', '#0b2630')
i.dots('#d8fbff', (13, 11), (12, 13), (14, 14), (13, 2))
i = icon('storm_eye', '#131a33')
i.disc('#5a6a9c', 0, 2, 15, 13).ring('#a9b8e4', 2, 3, 13, 12).disc('#25305c', 4, 5, 11, 10, flat=True)
bolt(i, 6, 5)
# 줄에 매달린 바늘과 물보라
i = icon('fishing', '#082c38')
i.line(WOOD, (1, 13), (9, 1), width=2).line('#eafcff', (10, 1), (10, 6)).line(IRON, (10, 6), (10, 11), width=2).line(IRON, (10, 12), (13, 12), width=2).line(IRON, (14, 9), (14, 11)).dots('#ffffff', (13, 9), (10, 6))
i.dots('#58e8d8', (4, 14), (6, 13), (8, 14), (12, 15), (15, 14), (2, 15))
# 금화가 넘치는 상자
i = icon('treasure', '#3a1c04')
i.rect('#a8703e', 1, 8, 14, 14).rect(GOLD, 1, 10, 14, 11).rect('#e8323f', 7, 9, 8, 12, flat=True).disc(YELLOW, 1, 4, 5, 8).disc(GOLD, 5, 2, 10, 7).disc(YELLOW, 9, 4, 14, 8)
i.dots('#ffffff', (7, 3), (3, 5), (13, 1), (12, 5)).dots('#b070ff', (6, 7), (7, 7), (6, 6), (7, 6)).dots('#e8c8ff', (2, 1))
i = icon('mass_charm', '#4a0c2c')
i.ring('#ffb3d4', 0, 0, 15, 15)
heart(i, PINK, 4, 5, small=True).dots(PINK, (7, 1), (1, 8), (14, 8), (3, 3), (12, 3), (7, 14))

i = icon('dice_roll', '#0a2a1c')
i.poly('#f4ecd4', (7, 1), (13, 4), (13, 11), (7, 14), (1, 11), (1, 4)).poly('#fffaea', (7, 1), (13, 4), (7, 7), (1, 4)).poly('#cfc19c', (8, 8), (13, 5), (13, 11), (8, 14))
i.dots('#c02020', (7, 4), (6, 4)).dots('#15121a', (3, 7), (5, 11), (4, 9), (10, 8), (12, 7), (10, 12), (12, 10))

# ---- 처음 고른 예시 그림 ----
for name, (palette, outline, rows) in json.loads((Path(__file__).parent / 'sample_icons.json').read_text('utf-8')).items():
    icon(name, outline).grid(palette, rows)


# ---- 소환 알과 상태 효과 ----
EGGS = {}


def egg(name, color, spots):
    made = Icon()
    EGGS[name] = made
    made._mask(color, False, lambda d: (d.ellipse((3, 1, 12, 12), fill=1), d.ellipse((2, 5, 13, 14), fill=1)))
    return made.dots(spots, (5, 3), (4, 5), (10, 3), (11, 4), (3, 8), (12, 9), (4, 12), (11, 12), (8, 2))


for grade, color in enumerate(('#6f8f62', '#8fae6a', '#5f9fb8', '#5a78d8', '#9a55e0', '#e0a02a')):
    i = egg(f'zombie_grade_{grade}_spawn_egg', color, '#2f4a2a')
    # 등급만큼 별점을 찍는다
    for x, y in ((), ((7, 8),), ((5, 8), (9, 8)), ((7, 6), (5, 9), (9, 9)), ((5, 6), (9, 6), (5, 10), (9, 10)),
                 ((5, 5), (9, 5), (7, 8), (5, 11), (9, 11)))[grade]:
        i.dots('#ffe45c', (x, y), (x + 1, y), (x, y + 1), (x + 1, y + 1))
SHAPES = {
    'trident': ('#2f9d92', '#d8fff6', ['#..#..#', '#..#..#', '#######', '...#...', '...#...', '...#...']),
    'storm_trident': ('#3b52a8', '#ffe45c', ['...##', '..##.', '.####', '...#.', '..#..', '.#...']),
    'horseman': ('#8a5a34', '#f0e2c8', ['...##..', '..####.', '.######', '.##..##', '.###...', '.####..']),
    'healer': ('#e8efe4', '#3fbf5c', ['..##..', '..##..', '######', '######', '..##..', '..##..']),
    'killer': ('#6e1620', '#ff5a5a', ['.....#', '....##', '#..##.', '.###..', '.##...', '#..#..']),
    'necromancer': ('#3a2458', '#ece7d2', ['.#####.', '#######', '#..#..#', '#######', '.#####.', '.#.#.#.']),
    'commander': ('#a83232', '#ffd866', ['#..#..#', '##.#.##', '#######', '#######', '.#####.']),
    'gambler': ('#124836', '#f8d878', ['#######', '#.....#', '#.#.#.#', '#..#..#', '#.#.#.#', '#.....#', '#######']),
    'fisher': ('#1f7c90', '#eafcff', ['..#....', '..#....', '..#...#', '..#..##', '..#...#', '..#####']),
    'treasure': ('#d8961c', '#fff0a0', ['..###..', '.#...#.', '#..#..#', '#.###.#', '#..#..#', '.#...#.', '..###..']),
    'medusa': ('#2f7a45', '#fff27a', ['.#...#.', '..###..', '.#####.', '##.#.##', '.#####.', '..###..']),
    'chloris': ('#f28bb3', '#fff4c8', ['..#.#..', '.##.##.', '#..#..#', '.#####.', '#..#..#', '.##.##.', '..#.#..']),
    'chloris_hard': ('#3a2147', '#ff5a9c', ['..#.#..', '.##.##.', '#..#..#', '.#####.', '#..#..#', '.##.##.', '..#.#..']),
    'three_headed_zombie': ('#4a6e3e', '#7df0ff', ['...#...', '..###..', '...#...', '.#...#.', '###.###', '.#...#.']),
    'corpse_spider': ('#742a3c', '#8fc27a', ['#.....#', '.#.#.#.', '..###..', '#######', '..###..', '.#.#.#.', '#.....#']),
    'bone_giant': ('#34337a', '#f4f1e4', ['.##.##.', '...#...', '#######', '...#...', '#######', '...#...', '.#####.']),
    'king_of_dead': ('#4b2a7e', '#ffe07a', ['#..#..#', '##.#.##', '#######', '#.###.#', '#######']),
    'lord_mutant': ('#6540a3', '#e4bcff', ['.####..', '#....#.', '....##.', '...#...', '.......', '...#...']),
    'medusa_hard': ('#5c1a34', '#b8ff5a', ['#.#.#.#', '.#####.', '##.#.##', '##.#.##', '.#####.', '.##.##.', '..###..']),
    'head_snake': ('#1f6e52', '#ffd25a', ['.#...#.', '.#####.', '#.###.#', '#######', '.#####.', '..#.#..', '..#.#..']),
    'stone_soldier': ('#7d8580', '#e2ffb0', ['#..###.', '#.#####', '#.#.#.#', '#.#####', '#..###.', '#.#####', '#.#####']),
    'jack': ('#c01f2c', '#ffe880', ['#..#..#', '##.#.##', '.#####.', '.#.#.#.', '.#####.', '.#####.', '..###..']),
    'jack_hard': ('#1a1020', '#ff8420', ['#..#..#', '##.#.##', '.#####.', '.#.#.#.', '.#####.', '.#.#.#.', '#######']),
    'dawn_priest': ('#f6f1e2', '#e0a02a', ['...#...', '#..#..#', '.#...#.', '..###..', '#######', '..###..', '.#...#.', '...#...']),
    'small_snake': ('#4a9c3c', '#ece0a4', ['.####..', '#....#.', '#..###.', '#......', '.#####.', '......#']),
}
for name, (color, ink, rows) in SHAPES.items():
    egg(f'{name}_spawn_egg', color, '#14301c' if name in ('medusa', 'small_snake') else '#1d2430').dots(
        ink, *[(x + (16 - len(rows[0])) // 2, y + 5) for y, row in enumerate(rows) for x, key in enumerate(row) if key == '#'])

ITEMS = {
    # 귀퉁이가 찢겨 나간 금색 테두리 초대장
    'torn_invitation': Icon().poly('#f2e8cc', (2, 4), (13, 4), (13, 7), (11, 8), (13, 10), (13, 12), (2, 12)).line('#d8961c', (2, 4), (13, 4))
    .line('#d8961c', (2, 12), (13, 12)).line('#d8961c', (2, 4), (2, 12)).dots('#c01f2c', (6, 6), (9, 6), (5, 7), (6, 7), (7, 7), (8, 7), (9, 7), (10, 7), (6, 8), (7, 8), (8, 8), (9, 8), (7, 9), (8, 9)),
    # 크랭크가 달린 선물 상자
    'trick_box': Icon().rect('#c01f2c', 2, 6, 11, 14).rect('#e8443c', 1, 4, 12, 6).rect('#f8c838', 6, 4, 7, 14).line('#d8961c', (12, 11), (14, 11)).line('#d8961c', (14, 11), (14, 8))
    .dots('#ffe880', (14, 7)).dots('#f8c838', (5, 3), (8, 3), (4, 2), (9, 2), (6, 3), (7, 3)),
    # 해 문양이 새겨진 하얀 손종
    'dawn_handbell': Icon().rect('#d8961c', 7, 1, 8, 4).poly('#f6f1e2', (6, 4), (9, 4), (11, 7), (12, 12), (3, 12), (4, 7)).line('#f8c838', (2, 12), (13, 12)).line('#d8961c', (5, 6), (10, 6))
    .dots('#e0a02a', (7, 8), (8, 8), (6, 9), (9, 9), (7, 10), (8, 10)).rect('#f8c838', 7, 13, 8, 14),
    # 해 모양 밀랍으로 봉한 하얀 편지
    'dawn_invitation': Icon().rect('#f6f1e2', 1, 4, 14, 13).line('#c8b890', (2, 5), (7, 9)).line('#c8b890', (13, 5), (8, 9)).line('#e0a02a', (2, 13), (13, 13))
    .rect('#f8b838', 6, 7, 9, 10).dots('#fff0a8', (7, 8), (8, 8), (7, 9)).dots('#e0a02a', (5, 8), (10, 8), (7, 6), (7, 11)),
    # 금테가 남은 백자 파편
    'innocence_shard': Icon().poly('#fffdf4', (9, 1), (12, 6), (9, 14), (6, 12), (4, 7)).line('#d8e6f4', (9, 2), (8, 13)).line('#f0c040', (4, 7), (9, 1)).dots('#f8c838', (6, 8), (7, 9), (7, 10), (10, 5), (10, 6)),
}

# 숙적에게 이기고 얻는 것. 칸마다 색을 하나씩 정했다.
PALETTE = {'r': '#c62c26', 'R': '#7c1418', 'g': '#e0ac3c', 'G': '#a87820', 'd': '#3a2028', 'x': '#ff6a48', 'w': '#ffd8a0', 'b': '#94785e', 'B': '#d8bc94', 'i': '#54505a'}
SPOILS = {
    # 흉터가 새겨진 훈장
    'nemesis_token': [
        '...rr......RR...',
        '...rrr....RRR...',
        '....rrr..RRR....',
        '.....rrrRRR.....',
        '......gggg......',
        '....gggggggg....',
        '...ggddddddgg...',
        '..ggdxddddxdgG..',
        '..ggddxddxddgG..',
        '..ggdddwwdddgG..',
        '..ggdddwwdddgG..',
        '..ggddxddxddgG..',
        '...gdxddddxdG...',
        '....ggddddGG....',
        '.....gGGGGG.....',
        '................',
    ],
    # 뿔 왕관
    'nemesis_crown': [
        '................',
        '.B............B.',
        '.B............B.',
        '.bb..........bb.',
        '.bbb...gg...bbb.',
        '..bb.g.gg.g.bb..',
        '..bbbg.gg.gbbb..',
        '...biggggggib...',
        '...iiggxxggii...',
        '...iiiixxiiii...',
        '...ii......ii...',
        '...ii......ii...',
        '...ii......ii...',
        '................',
        '................',
        '................',
    ],
}

VENOM = Icon().poly('#7bd63a', (8, 1), (12, 8), (11, 13), (5, 13), (4, 8))
VENOM.dots('#14301c', (6, 8), (10, 8), (6, 9), (10, 9)).dots('#f4ffd0', (7, 11), (9, 11), (7, 12), (9, 12)).dots('#d8ff9a', (7, 4), (6, 6))


def main():
    for old in (TEXTURES / 'ability').glob('*.png'):
        old.unlink()
    for name, (made, outline) in ICONS.items():
        made.image(outline).save(TEXTURES / 'ability' / f'{name}.png')
    for name, made in EGGS.items():
        made.image('#14181c').save(TEXTURES / 'item' / f'{name}.png')
    for name, made in ITEMS.items():
        made.image('#2a1420').save(TEXTURES / 'item' / f'{name}.png')
    for name, rows in SPOILS.items():
        image = Image.new('RGBA', (16, 16))
        for y, row in enumerate(rows):
            for x, key in enumerate(row):
                if key in PALETTE:
                    image.putpixel((x, y), (*rgb(PALETTE[key]), 255))
        image.save(TEXTURES / 'item' / f'{name}.png')
    VENOM.image('#14301c').save(TEXTURES / 'mob_effect/snake_venom.png')
    if len(sys.argv) > 1:
        sheet = Image.new('RGB', (12 * 76, 10 * 76), '#34373d')
        for n, (made, outline) in enumerate([*ICONS.values(), *((egg, '#14181c') for egg in EGGS.values()), (VENOM, '#14301c')]):
            big = made.image(outline).resize((64, 64), Image.NEAREST)
            sheet.paste(big, (n % 12 * 76 + 6, n // 12 * 76 + 6), big)
        sheet.save(sys.argv[1])


main()
