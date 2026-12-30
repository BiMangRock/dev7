"""아기 클로리스 아이템의 그림(32x32)과 아이템 모델 파일을 만든다. 저장소 맨 위에서: python3 art/child/draw_icons.py
게임에 든 모델을 비스듬히 본 모습 그대로 줄여 그리고, 어두운 테두리를 두른다."""
import json
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw

ASSETS = Path('1.20.1/src/main/resources/assets/levelzombies')
SIZE, FINE = 32, 10
FORMS = {'red': 'red', 'yellow': 'gold', 'tree': 'wood', 'wither': 'wither', 'rainbow': 'all', 'rage': 'rage'}


def turn(x, y, z):
    (a, b, c), out = [math.radians(q) for q in (x, y, z)], np.eye(3)
    rx = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
    ry = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
    rz = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
    return rz @ ry @ rx @ out


def at(keys, seconds, rest):
    if not keys: return np.array(rest, float)
    before = [k for k in keys if k[0] <= seconds] or keys[:1]
    after = [k for k in keys if k[0] > seconds] or keys[-1:]
    a, b = before[-1], after[0]
    part = 0 if a[0] == b[0] else (seconds - a[0]) / (b[0] - a[0])
    return np.array([a[i] + (b[i] - a[i]) * part for i in (1, 2, 3)], float)


def draw(name, skin, clip=None, seconds=0, view=(-14, 28, 0), hidden=()):
    """앞은 -Z. 보는 쪽으로 돌린 뒤 깊이를 재며 면마다 그린다."""
    model = json.loads((ASSETS / f'mob_models/{name}.json').read_text())
    image = np.array(Image.open(ASSETS / f'textures/entity/{skin}.png').convert('RGBA'))
    glow = np.array(Image.open(ASSETS / f'textures/entity/{skin}_glow.png').convert('RGBA'))
    scale = image.shape[1] / model['tw']
    tracks = model['anim'][clip]['tracks'] if clip else {}
    look, places = turn(*view), {}
    for group in model['groups']:
        base, move = places[group['parent']] if group.get('parent') else (np.eye(3), np.zeros(3))
        track, pivot = tracks.get(group['name'], {}), np.array(group['pivot'], float)
        spin = turn(*(np.array(group['rot'], float) + at(track.get('rotation'), seconds, (0, 0, 0))))
        size = at(track.get('scale'), seconds, (1, 1, 1))
        if group['name'] in hidden: size = size * 0
        local = spin @ np.diag(size)
        shift = pivot + at(track.get('position'), seconds, (0, 0, 0)) - local @ pivot
        places[group['name']] = base @ local, base @ shift + move
    faces = []
    for box in model['cubes']:
        turned, move = places[box['group']]
        if abs(np.linalg.det(turned)) < 1e-6: continue
        (x, y, z), (w, h, d), (u, v) = box['org'], box['size'], box['uv']
        g = max(box.get('infl', 0), 0)
        x, y, z, W, H, D = x - g, y - g, z - g, w + 2 * g, h + 2 * g, d + 2 * g
        # 자리, 가로로 가는 쪽, 아래로 가는 쪽, 그림에서의 자리와 크기
        sides = [((x + W, y + H, z), (-W, 0, 0), (0, -H, 0), (u + d, v + d, w, h)), ((x, y + H, z + D), (W, 0, 0), (0, -H, 0), (u + 2 * d + w, v + d, w, h)),
                 ((x + W, y + H, z + D), (0, 0, -D), (0, -H, 0), (u, v + d, d, h)), ((x, y + H, z), (0, 0, D), (0, -H, 0), (u + d + w, v + d, d, h)),
                 ((x + W, y + H, z + D), (-W, 0, 0), (0, 0, -D), (u + d, v, w, d))]
        for spot, right, down, uv in sides:
            if uv[2] <= 0 or uv[3] <= 0: continue
            faces.append((look @ (turned @ np.array(spot, float) + move), look @ turned @ np.array(right, float), look @ turned @ np.array(down, float), uv))
    corners = np.array([p + i * r + j * q for p, r, q, _ in faces for i in (0, 1) for j in (0, 1)])
    low, high = corners.min(0), corners.max(0)
    zoom = (SIZE - 2) * FINE / max(high[0] - low[0], high[1] - low[1])
    middle, side = (low + high) / 2, SIZE * FINE
    color, depth = np.zeros((side, side, 4)), np.full((side, side), 1e9)
    for spot, right, down, (u, v, w, h) in faces:
        normal = np.cross(right, down)
        length = np.linalg.norm(normal)
        if length < 1e-6: continue
        lit = 0.72 + 0.28 * abs(normal[1] / length) + 0.1 * (-normal[0] / length)
        n, m = int(np.linalg.norm(right) * zoom * 1.6) + 2, int(np.linalg.norm(down) * zoom * 1.6) + 2
        a, b = np.meshgrid((np.arange(n) + 0.5) / n, (np.arange(m) + 0.5) / m)
        points = spot + a[..., None] * right + b[..., None] * down
        # 화면의 오른쪽은 -X다. 앞(-Z)에 선 사람이 보기 때문이다.
        px = ((middle[0] - points[..., 0]) * zoom + side / 2).astype(int).clip(0, side - 1)
        py = ((middle[1] - points[..., 1]) * zoom + side / 2).astype(int).clip(0, side - 1)
        tx = ((u + a * w) * scale).astype(int).clip(0, image.shape[1] - 1)
        ty = ((v + b * h) * scale).astype(int).clip(0, image.shape[0] - 1)
        texel, shine = image[ty, tx].astype(float), glow[ty, tx].astype(float)
        texel[..., :3] = np.maximum(texel[..., :3] * min(1.12, lit), shine[..., :3] * shine[..., 3:] / 255).clip(0, 255)
        keep = (texel[..., 3] > 25) & (points[..., 2] < depth[py, px])
        order = np.argsort(-points[..., 2][keep])
        px, py, texel, far = px[keep][order], py[keep][order], texel[keep][order], points[..., 2][keep][order]
        color[py, px], depth[py, px] = texel, far
    cells = color.reshape(SIZE, FINE, SIZE, FINE, 4).swapaxes(1, 2).reshape(SIZE, SIZE, -1, 4)
    filled = (cells[..., 3] > 25)
    share = filled.mean(-1)
    mean = (cells[..., :3] * filled[..., None]).sum(2) / np.maximum(1, filled.sum(-1))[..., None]
    grey = mean.mean(-1, keepdims=True)
    mean = ((grey + (mean - grey) * 1.25 - 118) * 1.15 + 124).clip(0, 255)
    out = np.zeros((SIZE, SIZE, 4), np.uint8)
    solid = share > 0.34
    out[solid] = np.concatenate([mean, np.full((SIZE, SIZE, 1), 255)], -1)[solid].astype(np.uint8)
    edge = np.zeros_like(solid)
    edge[1:] |= solid[:-1]
    edge[:-1] |= solid[1:]
    edge[:, 1:] |= solid[:, :-1]
    edge[:, :-1] |= solid[:, 1:]
    out[edge & ~solid] = (36, 20, 36, 255)
    return Image.fromarray(out)


def flower(petal, heart, extra=None):
    """입체 모델이 없는 기술의 그림. 꽃잎 여덟 장에 무늬를 얹는다."""
    big = Image.new('RGBA', (SIZE * 8, SIZE * 8))
    pen, c = ImageDraw.Draw(big), SIZE * 4
    for ring, (far, wide, shade) in enumerate(((74, 34, 0.72), (52, 30, 1), (30, 22, 1.18))):
        for i in range(8 - ring):
            q = math.tau * (i + ring / 2) / (8 - ring)
            x, y = c + math.sin(q) * far, c - math.cos(q) * far
            pen.ellipse((x - wide, y - wide, x + wide, y + wide), fill=tuple(min(255, int(v * shade)) for v in petal) + (255,))
    pen.ellipse((c - 20, c - 20, c + 20, c + 20), fill=heart + (255,))
    if extra: extra(pen, c)
    return outlined(big)


def outlined(big):
    small = np.array(big.resize((SIZE, SIZE), Image.BOX))
    solid = small[..., 3] > 110
    out = np.zeros((SIZE, SIZE, 4), np.uint8)
    out[solid] = small[solid]
    out[..., 3] = solid * 255
    edge = np.zeros_like(solid)
    edge[1:] |= solid[:-1]
    edge[:-1] |= solid[1:]
    edge[:, 1:] |= solid[:, :-1]
    edge[:, :-1] |= solid[:, 1:]
    out[edge & ~solid] = (36, 20, 36, 255)
    return Image.fromarray(out)


def clock(pen, c):
    pen.ellipse((c - 44, c - 44, c + 44, c + 44), fill=(255, 250, 226, 255), outline=(150, 104, 30, 255), width=9)
    pen.line((c, c, c, c - 32), fill=(48, 36, 60, 255), width=9)
    pen.line((c, c, c + 24, c + 10), fill=(48, 36, 60, 255), width=9)


def moon():
    big = Image.new('RGBA', (SIZE * 8, SIZE * 8))
    pen = ImageDraw.Draw(big)
    pen.ellipse((22, 16, 214, 208), fill=(255, 240, 170, 255))
    pen.ellipse((80, 0, 250, 170), fill=(0, 0, 0, 0))
    for x, y, color in ((168, 176, (184, 140, 244)), (206, 208, (250, 180, 220)), (128, 214, (140, 190, 252))):
        for i in range(5):
            q = math.tau * i / 5
            pen.ellipse((x + 17 * math.sin(q) - 13, y - 17 * math.cos(q) - 13, x + 17 * math.sin(q) + 13, y - 17 * math.cos(q) + 13), fill=color + (255,))
        pen.ellipse((x - 9, y - 9, x + 9, y + 9), fill=(255, 220, 90, 255))
    return outlined(big)


def petal():
    big = Image.new('RGBA', (SIZE * 8, SIZE * 8))
    pen = ImageDraw.Draw(big)
    for x, y, z, color in ((96, 150, 58, (248, 104, 124)), (170, 84, 44, (255, 164, 172)), (190, 190, 30, (224, 56, 84))):
        pen.polygon([(x, y - z * 1.5), (x + z, y - z * 0.1), (x + z * 0.55, y + z), (x, y + z * 0.8), (x - z * 0.55, y + z), (x - z, y - z * 0.1)], fill=color + (255,))
        pen.line((x, y - z, x, y + z * 0.7), fill=tuple(int(v * 0.8) for v in color) + (255,), width=10)
    return outlined(big)


def pair():
    sword = draw('child_rosesword', 'child_rosesword', None, 0, (0, 0, 45))
    out = sword.transpose(Image.FLIP_LEFT_RIGHT)
    out.alpha_composite(sword)
    return out


def write(name, data): (ASSETS / f'models/item/{name}.json').write_text(json.dumps(data, indent=2) + '\n')


def item(name, image, overrides=None):
    """가방과 바닥에서는 그림, 손에서는 입체 모델"""
    image.save(ASSETS / f'textures/item/{name}.png')
    write(f'{name}_icon', {'parent': 'item/generated', 'textures': {'layer0': f'levelzombies:item/{name}'}})
    flat = {'parent': f'levelzombies:item/{name}_icon'}
    data = {'parent': 'forge:item/default', 'loader': 'forge:separate_transforms', 'gui_light': 'front', 'base': {'parent': 'levelzombies:item/held_model'},
            'perspectives': {place: flat for place in ('gui', 'ground', 'fixed')}}
    write(name, data | ({'overrides': overrides} if overrides else {}))


if __name__ == '__main__':
    item('sprout_flower', draw('child_tot', 'child_tot', 'idle', 0.1, (-18, 10, 0)))
    item('sprout_fire', draw('child_totfire', 'child_totfire', 'idle', 0.1, (-18, 10, 0)))
    item('scroll_memory', draw('child_scroll_memory', 'child_scroll_memory', 'open', 1, (-6, 14, -8)))
    for form, skin in FORMS.items(): item(f'flower_left_{form}', draw('child_flower_left', f'child_flower_left_{skin}', 'open', 1, (0, 84, 0)))
    item('flower_left', draw('child_flower_left', 'child_flower_left_all', 'open', 1, (0, 84, 0)),
         [{'predicate': {'levelzombies:form': i / 10}, 'model': f'levelzombies:item/flower_left_{form}'} for i, form in enumerate(FORMS)])

    # 기술 수첩에 놓는 그림
    icons = {
        'hop': Image.open(ASSETS / 'textures/item/sprout_flower.png'), 'throw': petal(), 'trick': flower((255, 178, 112), (255, 240, 170)),
        'red': draw('child_rosesword', 'child_rosesword', None, 0, (0, 0, 45)), 'yellow': draw('child_sunbloom', 'child_sunbloom', 'grow', 1, (-10, 15, 0)),
        'tree': flower((124, 190, 84), (164, 130, 92)), 'wither': flower((92, 72, 112), (216, 56, 156)), 'rainbow': flower((184, 140, 244), (255, 216, 72)), 'rage': flower((214, 34, 48), (255, 176, 72)),
        'arrow': draw('child_vinebow', 'child_vinebow', None, 0, (0, 90, 40)), 'guard': draw('child_leafguard', 'child_leafguard', 'open', 1, (-10, -30, 0)), 'ember': Image.open(ASSETS / 'textures/item/sprout_fire.png'),
        'ghost': draw('child_flower_left', 'child_flower_left_wither', 'open', 1, (0, 84, 0)), 'goddess': flower((252, 176, 204), (255, 236, 150)), 'time': flower((116, 184, 252), (255, 250, 226), clock),
        'petal': draw('child_petalshell', 'child_petalshell', 'open', 0.6, (-15, 20, 0)), 'moon': moon(), 'together': pair()}
    for scroll in ('bloom', 'stone', 'jest', 'wraith', 'holy'): icons[scroll] = Image.open(ASSETS / f'textures/item/scroll_{scroll}_100.png')
    folder = ASSETS / 'textures/gui/child'
    folder.mkdir(exist_ok=True)
    for name, image in icons.items(): image.convert('RGBA').save(folder / f'{name}.png')
