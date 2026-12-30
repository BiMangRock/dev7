"""고퀄 바닥 도안 페이지의 모델과 그림을 게임 리소스로 옮긴다.
쓰는 법: python3 -I art/floors/import_designs.py <도안_페이지 폴더>
모델 하나가 sculptures/<이름>.json과 textures/sculpture/<이름>.png, <이름>_glow.png가 된다. 그리는 쪽은 client/fx/Sculpture.java"""
import base64, colorsys, io, json, os, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, '1.20.1/src/main/resources/assets/levelzombies')
MODELS = ('gfeather eagle storm0 storm1 storm2 volt '  # 제우스
          'curl0 curl1 drop0 drop1 soul boat '  # 하데스
          'dial_out dial_mid dial_in hand_hour hand_min gear_l gear_m gear_s gear_i ame_a ame_b glass '  # 크로노스
          'tongue_a tongue_b fang chalice bat '  # 피의 축제
          'shell foam0 foam1 foam2 pearl heart '  # 아프로디테
          'star_big star_s wing crown '  # 승급
          'fern_a fern_b fern_c ice_a ice_b ice_c flake '
          'rflame0 rflame1 rflame2 rflame3 gflame0 gflame1 gflame2 gflame3 pflame0 pflame1 pflame2 pflame3 '  # 불꽃
          'dtree ifence tomb_a tomb_b grave_hand gskull skull_pillar coffin spawner '  # 네크로맨서와 소환
          'potion cork hp lotus_gold lotus_pod lily_pad '  # 힐러
          'cleaver cresc grass_t altar_sq ritual '  # 살인자
          'ban_red kshield brazier lance_red lance_ghost arrow_red arrow_ghost corner_r arrow_big '  # 지휘관과 기마병
          'trident void_orb void_ring bomb fuse_bit crust0 crust1 crust2 rock_a rock_b '
          'tot_jag tot_man tot_bird tot_wings tot_crown tot_step0 tot_step1 tot_step2 tot_brazier '  # 토템
          'scale judge_sword hell_gate gsnake_head gsnake_seg fern_g crustg0 crustg1 crustg2 tooth_s vblob shroom_a shroom_b '
          'noteblk noteblk_on pipes note0 note1 note2 btree blos_a blos_b '  # 생활 도구
          'farm wheat scare gscythe haybale crow pergola gbunch cask caskin crate goblet hammer '
          'fhorse chariot scorch sunbit mcsun pane_b pane_o pane_r '  # 해
          'toll_a toll_b').split() + ['num%d' % i for i in range(1, 13)]
# 진화는 승급과 같은 별을 보랏빛으로 쓴다
RECOLORED = {'star_big_purple': 'star_big', 'star_s_purple': 'star_s'}
SPRITES = {'w_slash': 'sculpt_slash', 'w_drip': 'sculpt_drip'}


def picture(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(',', 1)[1]))).convert('RGBA')


def purple(image):
    out = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            _, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
            out.putpixel((x, y), tuple(round(255 * c) for c in colorsys.hsv_to_rgb(0.755, s * 0.72, v)) + (a,))
    return out


def bone(image):
    """이빨을 뼈 색으로. 붉은 잇몸과 피는 그대로 둔다"""
    steps = [(122, 88, 78), (170, 136, 116), (200, 168, 144), (232, 216, 192), (255, 248, 234)]
    out = image.copy()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = image.getpixel((x, y))
            if not a or r - g >= 70: continue
            v = min(3.999, max(0, (0.3 * r + 0.55 * g + 0.15 * b - 30) / 130 * 4))
            i = int(v)
            out.putpixel((x, y), tuple(round(steps[i][k] + (steps[i + 1][k] - steps[i][k]) * (v - i)) for k in range(3)) + (a,))
    return out


def deep(image):
    """핏줄기를 웅덩이처럼 검붉게"""
    r, g, b, a = image.split()
    return Image.merge('RGBA', (r.point(lambda v: round(v * 0.64)), g.point(lambda v: round(v * 0.51)), b.point(lambda v: round(v * 0.61)), a))


# 살인자의 피의 축제는 특수 좀비 도안의 색에 맞춘다
TINTED = {'fang': (bone, None), 'tongue_a': (deep, deep), 'tongue_b': (deep, deep)}


def save(name, image):
    path = os.path.join(ASSETS, 'textures', name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path, optimize=True)


def main(page):
    folder = os.path.join(ASSETS, 'sculptures')
    os.makedirs(folder, exist_ok=True)
    for name in list(MODELS) + list(RECOLORED):
        with open(os.path.join(page, 'm', RECOLORED.get(name, name) + '.json')) as file: model = json.load(file)
        (tex, glow), = model.pop('skins').values()
        skin, light = (purple, purple) if name in RECOLORED else TINTED.get(name, (None, None))
        save('sculpture/' + name, skin(picture(tex)) if skin else picture(tex))
        save('sculpture/' + name + '_glow', light(picture(glow)) if light else picture(glow))
        with open(os.path.join(folder, name + '.json'), 'w') as file: json.dump(model, file, separators=(',', ':'))
    listed = os.path.join(ASSETS, 'fx/sprites.json')
    with open(listed) as file: text = file.read()
    with open(os.path.join(page, 'fx.json')) as file: places = json.load(file)
    sheet = Image.open(os.path.join(page, 'fx.png')).convert('RGBA')
    for source, name in SPRITES.items():
        x, y, w, h, frames = places[source]
        save('fx/' + name, sheet.crop((x, y, x + w * frames, y + h)))
        if f'"{name}"' not in text: text = text.replace('{\n', f'{{\n  "{name}": [{w}, {h}, {frames}],\n', 1)
    with open(listed, 'w') as file: file.write(text)


if __name__ == '__main__':
    main(sys.argv[1])
