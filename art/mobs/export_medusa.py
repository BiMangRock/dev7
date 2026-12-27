"""새 메두사, 하드 메두사의 세 모습, 돌 병사와 하드 메두사의 기술에 쓰는 모델(art/mobs/medusa)을 게임 리소스로 옮긴다.
쓰는 법: cd art/mobs/medusa; for f in medusa2 stone hard3 giant egg snake_colors; do python3 $f.py /tmp/medusa; done
         python3 art/mobs/export_medusa.py /tmp/medusa"""
import json, math, shutil, sys

from PIL import Image

from export_specials import ASSETS, write

SOURCE = sys.argv[1]
MOBS = {'medusa': 'medusa', 'soldier': 'stone_soldier', 'hard_a': 'medusa_hard_a', 'hard_b': 'medusa_hard_b', 'hard_c': 'medusa_hard_c', 'egg': 'medusa_egg'}
# 그 모습에서 쓰지 않는 동작
UNUSED = {'medusa_hard_a': {'regrow', 'molt'}, 'medusa_hard_b': {'regrow', 'molt', 'split'}, 'medusa_hard_c': {'regrow', 'molt', 'split'}}
# 허물의 금 사이로 비치는 다음 모습의 색
NEXT = {'a': (96, 255, 190), 'b': (255, 206, 80)}


def load(name):
    with open(f'{SOURCE}/new_{name}.json') as file: return json.load(file)


def picture(name):
    return Image.open(f'{SOURCE}/new_{name}.png').convert('RGBA')


def save(image, name):
    image.save(f'{ASSETS}/textures/entity/{name}.png')


def even(keys):
    return len(keys) < 4 or abs(keys[-1][0] - keys[1][0] * (len(keys) - 1)) < 0.04


def fake():
    """그림자 분신의 겉: 흑요석과 같은 그림에서 빛나는 자리만 끈다."""
    skin, glow = picture('hard_a'), picture('hard_a_glow')
    a, b = skin.load(), glow.load()
    for y in range(skin.height):
        for x in range(skin.width):
            r, g, blue, alpha = a[x, y]
            lit = b[x, y][3] and sum(b[x, y][:3]) > 30
            a[x, y] = (26, 26, 26, alpha) if lit else (int(r * .84), int(g * .84), int(blue * .84), alpha)
    save(skin, 'medusa_hard_fake')


def husk(form, level):
    """탁해진 허물: 금 간 그림을 바랜 살색으로 바꾸고, 틈에서 다음 모습의 색이 빛난다."""
    skin, glow, plain = picture(f'hard_{form}_{level}'), picture(f'hard_{form}_{level}_glow'), picture(f'hard_{form}_glow')
    a, g, b = skin.load(), glow.load(), plain.load()
    for y in range(skin.height):
        for x in range(skin.width):
            color = a[x, y]
            light = (color[0] * .3 + color[1] * .55 + color[2] * .15) / 255
            crack = g[x, y][3] and sum(g[x, y][:3]) > 60 and not (b[x, y][3] and sum(b[x, y][:3]) > 30)
            dull = [(low + (high - low) * light) * 255 for low, high in zip((.17, .10, .06), (.84, .64, .38))]
            a[x, y] = (*(NEXT[form] if crack else (int(old + (new - old) * .6) for old, new in zip(color, dull))), color[3])
            g[x, y] = (*(NEXT[form] if crack else (0, 0, 0)), 255)
    save(skin, f'medusa_hard_{form}_husk_{level}')
    save(glow, f'medusa_hard_{form}_husk_{level}_glow')


def pillar():
    """대리석 기둥. 도안 페이지에서 그림 없이 짜던 것이라 여기서 상자와 무늬를 만든다."""
    lines = [[(2, 0), (2, 1), (3, 2), (4, 3), (4, 4), (5, 5), (5, 6), (6, 7)],
             [(6, 7), (7, 8), (7, 9), (8, 10), (8, 11), (5, 6), (6, 5), (7, 4), (8, 4), (9, 3), (10, 2), (11, 2), (3, 7), (2, 8), (1, 9), (0, 9), (4, 7)]]

    def dice(a, b):
        value = math.sin(a * 127.1 + b * 311.7) * 43758.5453
        return value - math.floor(value)

    def stone(x, y, flute, tall):
        base = (178, 214, 238, 224)[x % 4] if flute else 232
        value = base - (14 if dice(x, y) < .25 else 0) - (20 if (x * 1.7 + y + 3 * dice(x // 3, 4)) % 11 < 1 else 0) - (26 if y == 0 else 40 if y == tall - 1 else 0)
        value = int(value // 6 * 6)
        return value, value - 2, value - 8, 255

    # 이름, 가로, 높이, 바닥에서의 높이, 옆으로 어긋난 거리, 부풀림
    boxes = [('foot', 17, 3, 0, 0, 0), ('foot', 14, 3, 3, 0, .25), ('d0', 12, 12, 6, .3, -.2), ('d1', 12, 12, 18, -.3, -.32), ('d2', 12, 12, 30, .2, -.45), ('d3', 12, 12, 42, 0, -.57),
             ('head', 14, 3, 54, 0, 0), ('head', 17, 4, 57, 0, .25)]
    groups = [{'name': 'root', 'parent': None, 'pivot': [0, 0, 0], 'rot': [0, 0, 0]}]
    cubes, place = [], 0
    for i, (name, wide, high, y, dx, grow) in enumerate(boxes):
        if all(group['name'] != name for group in groups): groups.append({'name': name, 'parent': 'root', 'pivot': [0, y, 0], 'rot': [0, 90 * (i - 2) if name[0] == 'd' else 0, 0]})
        cubes.append({'name': f'{name}_{i}', 'group': name, 'org': [dx - wide / 2, y, -wide / 2], 'size': [wide, high, wide], 'infl': grow, 'uv': [0, place]})
        place += wide + high
    model = {'tw': 128, 'th': 256, 'groups': groups, 'cubes': cubes, 'anim': {}}
    for harm in range(3):
        skin, glow = Image.new('RGBA', (128, 256)), Image.new('RGBA', (128, 256), (0, 0, 0, 255))
        for (name, wide, high, *_), cube in zip(boxes, cubes):
            top, flute = cube['uv'][1], name[0] == 'd'
            cracks = max(0, harm - (name in ('d0', 'd3'))) if flute else 0
            marks = {point for line in lines[:cracks] for point in line}
            for face in range(4):
                for x in range(wide):
                    for y in range(high):
                        at = (face * wide + x, top + wide + y)
                        if (x, y) in marks:
                            skin.putpixel(at, (240, 176, 48, 255) if (x + y) % 3 else (255, 240, 160, 255))
                            glow.putpixel(at, (192, 124, 24, 255))
                        else: skin.putpixel(at, stone(x, y, flute, high))
            for face in 1, 2:
                for x in range(wide):
                    for y in range(wide): skin.putpixel((face * wide + x, top + y), stone(x, y + 1, False, 99))
        end = f'_{harm}' if harm else ''
        save(skin, f'stone_pillar{end}')
        if harm: save(glow, f'stone_pillar{end}_glow')
    with open(f'{ASSETS}/mob_models/stone_pillar.json', 'w') as out: json.dump(model, out, separators=(',', ':'))


def sculpture(name, model):
    """이펙트가 읽는 모양으로 옮긴다."""
    index = {group['name']: i for i, group in enumerate(model['groups'])}
    data = {'tw': model['tw'], 'th': model['th'], 'groups': [[group['name'], index.get(group['parent'], -1), group['pivot'], group['rot']] for group in model['groups']],
            'cubes': [[index[cube['group']], [round(v, 3) for v in cube['org']], cube['size'], round(cube['infl'], 3), cube['uv']] for cube in model['cubes']],
            'anim': {clip: {'length': value['length'], 'tracks': {bone: {channel: [[round(k[0], 3), *(round(v, 2) for v in k[1:])] for k in keys] for channel, keys in track.items()}
                                                                  for bone, track in value['tracks'].items()}} for clip, value in model['anim'].items()}}
    with open(f'{ASSETS}/sculptures/{name}.json', 'w') as out: json.dump(data, out, separators=(',', ':'))


if __name__ == '__main__':
    for source, name in MOBS.items():
        model = load(source)
        for clip in UNUSED.get(name, ()): model['anim'].pop(clip, None)
        for clip_name, clip in model['anim'].items():
            clip['linear'] = True
            for bone, track in clip['tracks'].items():
                for channel, keys in track.items():
                    if not even(keys): print('고르지 않은 키', name, clip_name, bone, channel, len(keys))
        write(name, model)
    # 거대 뱀은 마디를 하나씩 놓아야 해서 이펙트 도구로 그린다.
    sculpture('medusa_giant', load('giant'))
    for end in '', '_glow': shutil.copy(f'{SOURCE}/new_giant{end}.png', f'{ASSETS}/textures/sculpture/medusa_giant{end}.png')
    # 날아가는 창은 돌 병사의 창만 떼어 손잡이를 가운데로 옮긴 것이다.
    soldier, grip = load('soldier'), (10.2, 30, -.8)
    soldier['groups'] = [{'name': 'spear', 'parent': None, 'pivot': [0, 0, 0], 'rot': [0, 0, 0]}]
    soldier['cubes'] = [{**cube, 'group': 'spear', 'org': [round(a - b, 3) for a, b in zip(cube['org'], grip)]} for cube in soldier['cubes'] if cube['group'] == 'sph']
    soldier['anim'] = {}
    write('stone_spear', soldier)
    pillar()
    fake()
    for form in NEXT:
        for level in 1, 2: husk(form, level)
    for form in 'abc':
        save(picture(f'hard_{form}_stone'), f'medusa_hard_{form}_stone')
        for end in '', '_glow': shutil.copy(f'{SOURCE}/head_snake_{form}{end}.png', f'{ASSETS}/textures/entity/head_snake_{form}{end}.png')
