"""모루의 창에 [각인] 탭과 부적 칸을 더한다. 두 버전에 같은 그림을 쓴다. 한 번만 돌린다.

python3 art/drops/anvil_runes.py
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
FROM = f'{ROOT}/1.20.1/src/main/resources/assets/levelzombies/textures/gui/gods_anvil_'
TABS = ('craft', 'star', 'potential', 'repair', 'dawn', 'scroll', 'rune')
WIDTH = 272


def edges(count): return [round(i * WIDTH / count) for i in range(count + 1)]


def frame(image, x, y, wide, high, edge, inside):
    """금빛 테두리 칸. 바깥에 어두운 줄을 하나 둔다."""
    image.paste((18, 14, 24, 255), (x - 1, y - 1, x + wide + 1, y + high + 1))
    image.paste(edge, (x, y, x + wide, y + high))
    image.paste(inside, (x + 1, y + 1, x + wide - 1, y + high - 1))


def tinted(image, scale):
    out = image.copy()
    for x in range(out.width):
        for y in range(out.height):
            r, g, b, a = out.getpixel((x, y))
            light = max(r, g, b)
            out.putpixel((x, y), tuple(min(255, round(light * k)) for k in scale) + (a,))
    return out


if not os.path.exists(FROM + 'rune.png'):
    images = {name: Image.open(f'{FROM}{name}.png').convert('RGBA') for name in TABS[:-1]}
    star = images['star'].copy()
    old, new = edges(6), edges(7)
    off, on = star.crop((old[0], 0, old[1], 28)), star.crop((old[1], 0, old[2], 28))
    left, right = images['scroll'].crop((0, 24, 8, 28)), star.crop((264, 24, 272, 28))
    line = star.crop((160, 24, 168, 28))
    gold, inside = (0xDC, 0x9C, 0x2A, 255), star.getpixel((30, 80))

    rune = images['potential'].copy()
    back, button = rune.getpixel((94, 100)), rune.crop((140, 150, 230, 172))
    rune.paste(back, (96, 34, 262, 124))
    rune.paste(back, (44, 118, 262, 173))
    rune.paste(back, (12, 118, 44, 146))
    for x, scale in ((98, (1, 0.3, 0.32)), (182, None)):
        one = Image.new('RGBA', (78, 22))
        one.paste(button.crop((0, 0, 39, 22)), (0, 0))
        one.paste(button.crop((51, 0, 90, 22)), (39, 0))
        rune.paste(tinted(one, scale) if scale else one, (x, 150))
    images['rune'] = rune
    frame(images['star'], 240, 146, 22, 22, gold, inside)

    def narrow(tab, wide):
        out = Image.new('RGBA', (wide, 28))
        out.paste(tab.crop((0, 0, wide // 2, 28)), (0, 0))
        out.paste(tab.crop((tab.width - (wide - wide // 2), 0, tab.width, 28)), (wide // 2, 0))
        return out

    for k, name in enumerate(TABS):
        image = images[name]
        for x in range(8, 264, 8): image.paste(line, (x, 24))
        image.paste(left, (0, 24))
        image.paste(right, (264, 24))
        image.paste(Image.new('RGBA', (WIDTH, 24)), (0, 0))
        for i in range(len(TABS)):
            tab = narrow(on if i == k else off, new[i + 1] - new[i])
            image.paste(tab if i == k else tab.crop((0, 0, tab.width, 24)), (new[i], 0))
        for version in ('1.18.2', '1.20.1'): image.save(f'{ROOT}/{version}/src/main/resources/assets/levelzombies/textures/gui/gods_anvil_{name}.png', optimize=True)
