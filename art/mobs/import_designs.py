"""도안 페이지의 모델과 그림을 게임 리소스로 옮긴다. 도안 페이지는 모델마다 json 하나에 모양, 동작, 그림을 함께 담고 있다.
쓰는 법: python3 -I art/mobs/import_designs.py <도안이 모인 폴더>
옮긴 것은 mob_models/bloom, textures/entity/bloom, textures/fx에 놓인다. 걷는 식물은 지금 있던 walker_* 모델을 갈아 끼운다. 독버섯만 예전 모델 그대로다."""
import base64, io, json, os, random, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, '1.20.1/src/main/resources/assets/levelzombies')

SKILLS, GOWNS, ROOTED, WALKERS = '클로리스_스킬_도안', '클로리스_드레스_나비_도안', '이지_클로리스_식물_도안', '걷는_식물_도안'
ULTIMATES = '클로리스_궁극기_도안'
RAGES = '클로리스_광폭화_도안'
PLANTS = ['vine', 'poison', 'charm', 'melon', 'tree', 'sun', 'trap']
# 폴더 -> {도안의 이름: 게임에서의 이름}
MODELS = {
    SKILLS: ['arrow_thorn', 'ember_wheel', 'rose_stem', 'spikes', 'bramble', 'gloom_flower', 'heart_bloom', 'pod_ember', 'pod_mirage', 'pod_tickle',
             'rose_cage', 'thorn_lance', 'wither_bud', 'black_rose', 'ember_lit', 'ember_ash', 'lily_blue', 'vine_dark', 'vine_hot',
             'sp_dark', 'sp_hot', 'sp_venom', 'sp_ember', 'sp_gold', 'sp_teal', 'sp_green', 'st_hot', 'st_dark'],
    GOWNS: ['arrow_petal', 'peony', 'rose_dark', 'lily_pink', 'lily_mint', 'daisy_white', 'daisy_gold', 'daisy_iris', 'daisy_snow', 'cup_violet', 'cup_rosy',
            'cocoon_dark', 'cocoon_hot', 'gown_peony', 'gown_thorn', 'moth_flower', 'petal', 'wilt_moth'],
    ULTIMATES: ['ash_root', 'bud_guard', 'sky_bloom', 'white_flower', 'wilt_petal_a', 'wilt_petal_b', 'wilt_petal_c', 'wilt_rose', 'wrap_leaf', 'zone_petal'],
    RAGES: ['angry_easy', 'angry_goddess', 'angry_withered', 'angry_ashen', 'rage_easy', 'rage_goddess', 'rage_withered', 'rage_ashen', 'blade', 'calm'],
}
SPRITES = {SKILLS: ['w_burst', 'w_drip', 'w_icon', 'w_moth', 'w_petal', 'w_slash', 'w_star', 'w_vine'],
           GOWNS: ['w_rose', 'w_shard', 'w_wilt', 'w_gift']}


def picture(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(',', 1)[1]))).convert('RGBA')


def save(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def withered(image):
    """바싹 말라 갈색이 된 그림"""
    out = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            lum = (0.3 * r + 0.55 * g + 0.15 * b) / 255
            out.putpixel((x, y), tuple(round(255 * (dark + (pale - dark) * lum)) for dark, pale in ((0.17, 0.84), (0.10, 0.64), (0.06, 0.38))) + (a,))
    return out


# 화난 시든 클로리스의 붉은 눈빛과, 가짜의 청록 눈빛
FAKE_EYES = {(255, 68, 104): (76, 232, 224), (255, 72, 104): (76, 232, 224), (255, 74, 98): (76, 232, 224), (255, 44, 72): (48, 200, 208), (200, 24, 72): (20, 136, 160)}


def fakes():
    """환각이 만든 가짜도 함께 화나지만 눈빛으로 가려낼 수 있다."""
    for mood in ('angry', 'rage'):
        for tail in ('', '_glow'):
            image = Image.open(os.path.join(ASSETS, f'textures/entity/bloom/{mood}_withered{tail}.png')).convert('RGBA')
            for y in range(image.height):
                for x in range(image.width):
                    r, g, b, a = image.getpixel((x, y))
                    if (r, g, b) in FAKE_EYES: image.putpixel((x, y), FAKE_EYES[r, g, b] + (a,))
            save(os.path.join(ASSETS, f'textures/entity/bloom/{mood}_withered_fake{tail}.png'), image)


# 이어진 관의 무늬: 어두운 쪽부터 밝은 쪽까지의 색, 어두운 줄, 밝은 줄
STRANDS = {
    'sun': (['#f0a01c', '#ffb828', '#ffcc3c', '#ffe060', '#fff098'], '#e08a14', '#fff8c8'),
    'leaf': (['#2c7a3a', '#44a044', '#62ba4c', '#8cd45c', '#b8ea80'], '#246a34', '#d4f49c'),
    'vine': (['#124a30', '#1f7440', '#349044', '#56b848', '#84d458'], '#0c3626', '#c8f088'),
}


def strands():
    """덩굴 관의 겉과, 안개 덩어리의 결을 그린다."""
    dice = random.Random(7)
    rgb = lambda code: tuple(int(code[i:i + 2], 16) for i in (1, 3, 5)) + (255,)
    for name, (colors, dark, lit) in STRANDS.items():
        image = Image.new('RGBA', (8, 32))
        for y in range(32):
            for x in range(8):
                d, edge = (x + y) % 16, min(x, 7 - x)
                shade = edge + (1 if d < 2 else -1 if d > 12 else 0) + (1 if dice.random() < 0.16 else 0)
                image.putpixel((x, y), rgb(dark if d == 3 else lit if d == 1 and edge else colors[max(0, min(4, shade))]))
        save(os.path.join(ASSETS, 'textures/entity/bloom/tube_' + name + '.png'), image)
    puff = Image.new('RGBA', (8, 8))
    for y in range(8):
        for x in range(8):
            v = 212 + dice.randrange(4) * 14 - (22 if x == 0 or y == 7 else 0)
            puff.putpixel((x, y), (v, v, v, 255))
    save(os.path.join(ASSETS, 'textures/entity/bloom/puff.png'), puff)


def shaft():
    """새어 드는 빛줄기의 가로 단면. 가운데가 밝고 가장자리로 갈수록 흐리다."""
    image = Image.new('RGBA', (4, 24))
    for y in range(24):
        edge = 1 - abs(y - 11.5) / 12
        for x in range(4): image.putpixel((x, y), (255, 255, 255, round(255 * edge ** 1.4)))
    save(os.path.join(ASSETS, 'textures/fx/w_shaft.png'), image)
    return [4, 24, 1]


def convert(name, model, folder='bloom/', dries=False):
    """줄여 쓴 도안 파일을 BoneModel이 읽는 모양으로 편다. dries면 마른 그림도 만든다."""
    names = [group[0] for group in model['groups']]
    out = dict(tw=model['tw'], th=model['th'], groups=[], cubes=[], anim={})
    for own, parent, pivot, rot in model['groups']:
        out['groups'].append(dict(name=own, parent=names[parent] if parent >= 0 else None, pivot=pivot, rot=rot))
    for i, (group, org, size, infl, uv) in enumerate(model['cubes']):
        out['cubes'].append(dict(name=str(i), group=names[group], org=org, size=size, infl=infl, uv=uv))
    for clip, data in model['anim'].items():
        keys = max((len(k) for t in data['tracks'].values() for k in t.values()), default=0)
        out['anim'][clip] = dict(length=data['length'], tracks={b: t for b, t in data['tracks'].items() if b in names})
        if keys > 24: out['anim'][clip]['linear'] = True
    path = os.path.join(ASSETS, 'mob_models', folder + name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as file: json.dump(out, file, separators=(',', ':'))
    skins = model['skins']
    for skin, (tex, glow) in skins.items():
        shown = name if len(skins) == 1 else skin if '_' in skin or skin == name else name + '_' + skin
        save(os.path.join(ASSETS, 'textures/entity', folder + shown + '.png'), picture(tex))
        save(os.path.join(ASSETS, 'textures/entity', folder + shown + '_glow.png'), picture(glow))
        if dries: save(os.path.join(ASSETS, 'textures/entity', folder + shown + '_dry.png'), withered(picture(tex)))
    print(name, len(out['cubes']), '상자', ', '.join(skins))


def load(folder):
    """폴더의 모델을 모두 읽는다. 꽃들은 flora.json 하나에 모여 있다."""
    found = {}
    for file in sorted(os.listdir(folder)):
        with open(os.path.join(folder, file)) as data: model = json.load(data)
        if 'cubes' in model: found[file[:-5]] = model
        else: found.update(model)
    return found


def main(designs):
    listed = os.path.join(ASSETS, 'fx/sprites.json')
    with open(listed) as file: sprites = json.load(file)
    for folder, wanted in MODELS.items():
        found = load(os.path.join(designs, folder, '도안_페이지/m'))
        for name in wanted:
            convert(name, found[name])
    fakes()
    found = load(os.path.join(designs, ROOTED, '도안_페이지/m'))
    for plant in PLANTS: convert('live_' + plant, found['live_' + plant], dries=True)
    convert('live_link', found['live_link'])
    found = load(os.path.join(designs, WALKERS, '도안_페이지/m'))
    # 걷는 독버섯은 예전 모델을 그대로 쓴다.
    for plant in PLANTS:
        if plant != 'poison': convert('walker_' + plant, found['new_' + plant], folder='')
    strands()
    sprites['w_shaft'] = shaft()
    for folder, wanted in SPRITES.items():
        page = os.path.join(designs, folder, '도안_페이지')
        with open(os.path.join(page, 'fx.json')) as file: places = json.load(file)
        sheet = Image.open(os.path.join(page, 'fx.png')).convert('RGBA')
        for name in wanted:
            x, y, w, h, frames = places[name]
            save(os.path.join(ASSETS, 'textures/fx', name + '.png'), sheet.crop((x, y, x + w * frames, y + h)))
            sprites[name] = [w, h, frames]
    with open(listed, 'w') as file: file.write('{\n' + ',\n'.join(f'  "{name}": {json.dumps(size)}' for name, size in sprites.items()) + '\n}\n')


if __name__ == '__main__':
    main(sys.argv[1])
