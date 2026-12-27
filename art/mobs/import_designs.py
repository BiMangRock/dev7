"""도안 페이지의 모델과 그림을 게임 리소스로 옮긴다. 도안 페이지는 모델마다 json 하나에 모양, 동작, 그림을 함께 담고 있다.
쓰는 법: python3 -I art/mobs/import_designs.py <도안이 모인 폴더>
옮긴 것은 mob_models/bloom, textures/entity/bloom, textures/fx에 놓인다."""
import base64, io, json, os, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/levelzombies')

SKILLS, GOWNS = '클로리스_스킬_도안', '클로리스_드레스_나비_도안'
# 폴더 -> {도안의 이름: 게임에서의 이름}
MODELS = {
    SKILLS: ['arrow_thorn', 'ember_wheel', 'rose_stem', 'spikes', 'bramble', 'gloom_flower', 'heart_bloom', 'pod_ember', 'pod_mirage', 'pod_tickle',
             'rose_cage', 'thorn_lance', 'wither_bud', 'black_rose', 'ember_lit', 'ember_ash', 'lily_blue', 'vine_dark', 'vine_hot',
             'sp_dark', 'sp_hot', 'sp_venom', 'sp_ember', 'sp_gold', 'sp_teal', 'sp_green', 'st_hot', 'st_dark'],
    GOWNS: ['arrow_petal', 'peony', 'rose_dark', 'lily_pink', 'lily_mint', 'daisy_white', 'daisy_gold', 'daisy_iris', 'daisy_snow', 'cup_violet', 'cup_rosy',
            'cocoon_dark', 'cocoon_hot', 'gown_peony', 'gown_thorn', 'moth_flower', 'petal', 'wilt_moth'],
}
SPRITES = {SKILLS: ['w_burst', 'w_drip', 'w_icon', 'w_moth', 'w_petal', 'w_slash', 'w_star', 'w_vine'],
           GOWNS: ['w_rose', 'w_shard', 'w_wilt', 'w_gift']}


def picture(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(',', 1)[1]))).convert('RGBA')


def save(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def convert(name, model):
    """줄여 쓴 도안 파일을 BoneModel이 읽는 모양으로 편다."""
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
    path = os.path.join(ASSETS, 'mob_models/bloom', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as file: json.dump(out, file, separators=(',', ':'))
    skins = model['skins']
    for skin, (tex, glow) in skins.items():
        shown = name if len(skins) == 1 else skin if '_' in skin or skin == name else name + '_' + skin
        save(os.path.join(ASSETS, 'textures/entity/bloom', shown + '.png'), picture(tex))
        save(os.path.join(ASSETS, 'textures/entity/bloom', shown + '_glow.png'), picture(glow))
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
