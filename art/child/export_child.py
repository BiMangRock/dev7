"""아기 클로리스의 모델을 줄여서 모드에 넣는다. 실행: python3 export_child.py <모델 폴더>
모델은 make 폴더의 bash all.sh가 만든다. 열쇠는 뼈마다 고른 간격으로만 솎는다. 게임의 BoneModel이 고른 간격을 전제로 읽기 때문이다."""
import base64, io, json, os, sys
import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, 'make'))
import ember

SOURCE = sys.argv[1]
ASSETS = os.path.join(HERE, '../../1.20.1/src/main/resources/assets/levelzombies')
KINDS = ['red', 'yellow', 'tree', 'wither', 'rainbow', 'rage']
PROPS = ['sunbloom', 'suncore', 'blossom', 'rosesword', 'vinebow', 'seedarrow', 'leafguard', 'petalshell', 'flowercart', 'scroll_memory', 'sign_memory', 'soulhand', 'flower_left']
# 벗어나도 눈에 띄지 않는 만큼: 도, 1/16블록, 배
LOOSE = {'rotation': 0.9, 'position': 0.05, 'scale': 0.012}


# 빛나는 자리의 세기, 그 자리의 몸을 어둡게 하는 정도, 몸 전체에 더하는 옅은 빛
LIT, DIMMED, LIFT = 0.62, 0.55, 0.2


def picture(uri):
    return Image.open(io.BytesIO(base64.b64decode(uri.split(',')[1]))).convert('RGBA')


def thin(keys, loose):
    last = len(keys) - 1
    for step in (24, 16, 12, 8, 6, 4, 3, 2):
        if step >= last:
            continue
        kept = list(range(0, last, step)) + [last]
        if last - kept[-2] > step or len(kept) < 3:
            continue
        good = True
        for a, b in zip(kept, kept[1:]):
            for i in range(a + 1, b):
                k = (keys[i][0] - keys[a][0]) / (keys[b][0] - keys[a][0])
                if any(abs(keys[a][n] + (keys[b][n] - keys[a][n]) * k - keys[i][n]) > loose for n in (1, 2, 3)):
                    good = False
                    break
            if not good:
                break
        if good:
            return [keys[i] for i in kept]
    return keys


def neat(value, digits):
    value = round(value, digits)
    return int(value) if value == int(value) else value


def slim(model):
    clips = {}
    for name, clip in model['anim'].items():
        tracks = {}
        for bone, track in clip['tracks'].items():
            kept = {}
            for part, keys in track.items():
                if not keys:
                    continue
                rest = 1 if part == 'scale' else 0
                if all(abs(v - rest) < 0.004 for key in keys for v in key[1:]):
                    continue
                if all(abs(v - w) < 0.004 for key in keys for v, w in zip(key[1:], keys[0][1:])):
                    keys = keys[:1]
                elif clip.get('linear'):
                    keys = thin(keys, LOOSE[part])
                kept[part] = [[neat(key[0], 3)] + [neat(v, 1 if part == 'rotation' else 3 if part == 'scale' else 2) for v in key[1:]] for key in keys]
            if kept:
                tracks[bone] = kept
        clips[name] = {'length': clip['length'], 'linear': bool(clip.get('linear')), 'tracks': tracks}
    slim = {key: model[key] for key in ('tw', 'th', 'groups', 'cubes')}
    if model.get('smooth'):
        slim['smooth'] = True
    slim['anim'] = clips
    return slim


def save(name, model):
    path = os.path.join(ASSETS, 'mob_models', name + '.json')
    with open(path, 'w') as file:
        json.dump(slim(model), file, separators=(',', ':'), ensure_ascii=False)
    print(name, len(model['cubes']), os.path.getsize(path) // 1024, 'KB')


def balance(skin, glow):
    """게임은 빛나는 그림을 몸 위에 더해서 그린다. 하얗게 날아가지 않게 빛나는 자리의 몸을 어둡게 하고, 얼굴이 그늘지지 않게 몸 전체에 옅은 빛을 더한다."""
    body, shine = np.array(skin.convert('RGBA')).astype(float), np.array(glow.convert('RGBA')).astype(float)
    color, light = body[..., :3], shine[..., :3] * shine[..., 3:] / 255
    share = np.minimum(1, light.max(-1, keepdims=True) / np.maximum(1, color.max(-1, keepdims=True)))
    seen = body[..., 3:] > 0
    shine[..., :3] = np.maximum(light * LIT, color * LIFT) * seen
    shine[..., 3:] = 255 * seen
    body[..., :3] = color * (1 - DIMMED * share)
    return Image.fromarray(body.round().astype(np.uint8)), Image.fromarray(shine.round().astype(np.uint8))


def paint(name, skin, glow):
    folder = os.path.join(ASSETS, 'textures/entity')
    skin, glow = balance(skin if isinstance(skin, Image.Image) else picture(skin), glow if isinstance(glow, Image.Image) else picture(glow))
    skin.save(os.path.join(folder, name + '.png'))
    glow.save(os.path.join(folder, name + '_glow.png'))


def ghost(skin):
    """떠난 친구의 하늘빛 모습"""
    plain, shine = picture(skin), picture(skin)
    a, b = plain.load(), shine.load()
    for y in range(plain.height):
        for x in range(plain.width):
            red, green, blue, alpha = a[x, y]
            if not alpha:
                continue
            v = ((0.3 * red + 0.59 * green + 0.11 * blue) / 255) ** 0.6
            a[x, y] = (int(70 + 180 * v), int(120 + 132 * v), int(200 + 55 * v), alpha)
            b[x, y] = (int(74 * v), int(104 * v), int(140 * v), alpha)
    return plain, shine


def load(name):
    with open(os.path.join(SOURCE, name + '.json')) as file:
        return json.load(file)


def main():
    only = sys.argv[2:]
    for name in ['tot', 'totfire', 'baby', 'babyfire'] + [age + '_' + kind for age in ('teen', 'adult', 'grown') for kind in KINDS] + PROPS:
        if only and name not in only:
            continue
        model = load(name)
        skin, glow, skins = model.pop('tex', None), model.pop('glow', None), model.pop('skins', None)
        to = 'child_' + name
        save(to, model)
        if name.startswith('baby'):
            for look, pair in skins.items():
                paint(to + '_' + look, *pair)
            continue
        if name == 'flower_left':
            for look, pair in skins.items():
                paint(to + '_' + look, *pair)
        if skin is None:
            skin, glow = next(iter(skins.values()))
        paint(to, skin, glow)
        if name.startswith(('teen_', 'adult_', 'grown_')):
            paint(to + '_fire', *ember.burn(skin, glow, model['cubes']))
        if name.startswith('grown_'):
            paint(to + '_ghost', *ghost(skin))


main()
