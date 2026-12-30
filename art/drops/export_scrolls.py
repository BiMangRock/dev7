"""보스 주문서, 재, 특별한 꽃의 도안을 게임 파일로 옮긴다.

python3 art/drops/export_scrolls.py <도안 폴더>
도안 폴더에는 모델/과 가방_그림/이 있다. 남겨진 꽃은 아기 클로리스가 들어올 때 옮긴다.
"""
import json, os, shutil, sys
from PIL import Image

SOURCE = sys.argv[1]
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = f'{ROOT}/1.20.1/src/main/resources/assets/levelzombies'
BOSSES = ('holy', 'fallen', 'stone', 'bloom', 'jest', 'wraith')
TIERS = (100, 60, 10)
SCROLLS = [f'{boss}_{tier}' for boss in BOSSES + ('blood',) for tier in TIERS]


def tidy(value):
    if isinstance(value, float):
        value = round(value, 3)
        return int(value) if value == int(value) else value
    if isinstance(value, list): return [tidy(one) for one in value]
    if isinstance(value, dict): return {key: tidy(one) for key, one in value.items()}
    return value


def model(name, target=None):
    target = target or name
    data = json.load(open(f'{SOURCE}/모델/{name}.json'))
    data = {key: data[key] for key in ('tw', 'th', 'groups', 'cubes', 'anim')}
    json.dump(tidy(data), open(f'{ASSETS}/mob_models/{target}.json', 'w'), separators=(',', ':'))
    for part in ('', '_glow'): Image.open(f'{SOURCE}/모델/{name}{part}.png').save(f'{ASSETS}/textures/entity/{target}{part}.png', optimize=True)


def write(name, data):
    with open(f'{ASSETS}/models/item/{name}.json', 'w') as file: file.write(json.dumps(data, indent=2) + '\n')


def item(name, icon):
    """가방과 바닥에서는 그림, 손에서는 입체 모델"""
    Image.open(f'{SOURCE}/가방_그림/{icon}.png').save(f'{ASSETS}/textures/item/{name}.png', optimize=True)
    write(f'{name}_icon', {'parent': 'item/generated', 'textures': {'layer0': f'levelzombies:item/{name}'}})
    flat = {'parent': f'levelzombies:item/{name}_icon'}
    write(name, {'parent': 'forge:item/default', 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'base': {'parent': 'levelzombies:item/held_model'},
                 'perspectives': {place: flat for place in ('gui', 'ground', 'fixed')}})


for scroll in SCROLLS:
    model(f'scroll_{scroll}')
    item(f'scroll_{scroll}', scroll)
for boss in BOSSES + ('blood',): model(f'sign_{boss}')
for name in ('burst_blood', 'mark_red', 'mark_pink', 'petal_a', 'petal_b', 'petal_c'): model(name)
for name in ('flower_blood', 'flower_mercy'):
    model(name)
    item(name, name)
model('ash', 'scroll_ash')
item('scroll_ash', 'ash')

# ---- 모루의 창: 탭 다섯을 좁혀 여섯을 놓고, 재를 바꾸는 창을 만든다 ----
GUI = f'{ASSETS}/textures/gui/gods_anvil_'
TABS = ('craft', 'star', 'potential', 'repair', 'dawn', 'scroll')


def edges(count): return [round(i * 272 / count) for i in range(count + 1)]


if not os.path.exists(GUI + 'scroll.png'):  # 탭을 나누는 일은 한 번만 한다
    old, new = edges(5), edges(6)
    star = Image.open(GUI + 'star.png').convert('RGBA')
    off, on = star.crop((old[0], 0, old[1], 28)), star.crop((old[1], 0, old[2], 28))
    left, right = star.crop((0, 24, 8, 28)), star.crop((264, 24, 272, 28))
    # 재를 바꾸는 창은 만드는 창에서 재료 칸 하나와 고르는 칸을 지운 것이다.
    trade = Image.open(GUI + 'craft.png').convert('RGBA')
    back = trade.getpixel((100, 60))
    choice = trade.crop((18, 135, 38, 155))
    trade.paste(back, (14, 90, 106, 178))
    for i in range(6): trade.paste(choice, (18 + i % 3 * 22, 116 + i // 3 * 22))
    trade.save(GUI + 'scroll.png')

    def narrow(tab, wide):
        out = Image.new('RGBA', (wide, 28))
        out.paste(tab.crop((0, 0, wide // 2, 28)), (0, 0))
        out.paste(tab.crop((tab.width - (wide - wide // 2), 0, tab.width, 28)), (wide // 2, 0))
        return out

    for k, name in enumerate(TABS):
        image = Image.open(f'{GUI}{name}.png').convert('RGBA')
        for x in range(8, 264): image.paste(star.crop((144 + x % 8, 24, 145 + x % 8, 28)), (x, 24))
        image.paste(left, (0, 24))
        image.paste(right, (264, 24))
        image.paste(Image.new('RGBA', (272, 24)), (0, 0))
        for i in range(6):
            tab = narrow(on if i == k else off, new[i + 1] - new[i])
            image.paste(tab if i == k else tab.crop((0, 0, tab.width, 24)), (new[i], 0))
        image.save(f'{GUI}{name}.png')
