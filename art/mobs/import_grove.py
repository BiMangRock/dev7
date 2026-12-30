"""숲의 신수와 클로리스 무기 도안을 게임 리소스로 옮긴다.
쓰는 법: python3 -I art/mobs/import_grove.py <도안_페이지 폴더>
모델은 mob_models/grove, 그림은 textures/entity/grove와 textures/fx(g_로 시작), 가방 그림은 textures/item에 놓인다."""
import base64, io, json, math, os, re, sys
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, '1.20.1/src/main/resources/assets/levelzombies')
BEASTS = ['deer', 'butterfly', 'rabbit', 'koi', 'turtle', 'fox', 'owl', 'peacock']
GEAR = ['staff_spring', 'staff_wilt', 'pouch_sleep', 'pouch_sneeze', 'pouch_spark', 'hammer', 'myroot']
# 도안의 글자 그림 가운데 게임에서 쓰는 것
ICONS = ['heart', 'life', 'bell', 'bang', 'zz', 'moon', 'gust', 'note', 'star', 'petal', 'wisp', 'seed', 'shield', 'eye', 'dizzy', 'crack']
# 가방 그림: 모델을 비스듬히 본 모습 [모델, 옆으로 돈 각도, 기운 각도]
BAG = {'spring_staff': ('staff_spring', 80, 38), 'wilt_staff': ('staff_wilt', 10, 38), 'pollen_bag': ('pouch_sleep', 12, 0),
       'pollen_bag_sneeze': ('pouch_sneeze', 12, 0), 'pollen_bag_spark': ('pouch_spark', 12, 0), 'root_hammer': ('hammer', 62, 40)}


def picture(url):
    return Image.open(io.BytesIO(base64.b64decode(url.split(',', 1)[1]))).convert('RGBA')


def save(path, image):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    image.save(path)


def tidy(value):
    return int(value) if value == int(value) else value


def model(name, data):
    """동작이 없고 이름도 쓰지 않는 뼈가 많지만, 게임이 읽을 때 한 덩어리로 합치므로 그대로 옮긴다."""
    out = dict(tw=data['tw'], th=data['th'], smooth=True, groups=[], cubes=[], anim={})
    for g in data['groups']: out['groups'].append(dict(name=g['name'], parent=g['parent'], pivot=[tidy(v) for v in g['pivot']], rot=[tidy(v) for v in g['rot']]))
    for i, c in enumerate(data['cubes']): out['cubes'].append(dict(name=str(i), group=c['group'], org=[tidy(v) for v in c['org']], size=c['size'], infl=c['infl'], uv=c['uv']))
    known = {g['name'] for g in data['groups']}
    for clip, a in data['anim'].items():
        out['anim'][clip] = dict(length=a['length'], tracks={b: {part: [[tidy(v) for v in key] for key in keys] for part, keys in t.items()} for b, t in a['tracks'].items() if b in known})
    path = os.path.join(ASSETS, 'mob_models/grove', name + '.json')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as file: json.dump(out, file, separators=(',', ':'))
    save(os.path.join(ASSETS, 'textures/entity/grove', name + '.png'), picture(data['tex']))
    save(os.path.join(ASSETS, 'textures/entity/grove', name + '_glow.png'), picture(data['glow']))
    print(name, len(out['cubes']), '상자', ', '.join(out['anim']))


def icons(page):
    """fx.js의 글자 그림을 그림 파일로 바꾼다."""
    with open(os.path.join(page, 'fx.js'), encoding='utf-8') as file: text = file.read()
    listed = os.path.join(ASSETS, 'fx/sprites.json')
    with open(listed) as file: sprites = json.load(file)
    for name in ICONS:
        line = re.search(r'^\s*' + name + r": \[\{(.*?)\}, (.*?)\],?$", text, re.M)
        colors = dict(re.findall(r"(\w): '(#\w{6})'", line[1]))
        rows = re.findall(r"'([^']*)'", line[2])
        image = Image.new('RGBA', (len(rows[0]), len(rows)))
        for y, row in enumerate(rows):
            for x, mark in enumerate(row):
                if mark in colors: image.putpixel((x, y), tuple(int(colors[mark][i:i + 2], 16) for i in (1, 3, 5)) + (255,))
        save(os.path.join(ASSETS, 'textures/fx', 'g_' + name + '.png'), image)
        sprites['g_' + name] = [image.width, image.height, 1]
    with open(listed, 'w') as file: file.write('{\n' + ',\n'.join(f'  "{name}": {json.dumps(size)}' for name, size in sprites.items()) + '\n}\n')


# ---- 가방 그림 ----

def turn(rot, v):
    """뼈의 기울기(도). X, Y, Z 차례로 돈다."""
    x, y, z = v
    a, b, c = (math.radians(r) for r in rot)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    return x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c), z


def bag(data, yaw, lean, size=32, hidden=()):
    """모델을 size칸짜리 그림으로 찍는다. 네 배로 크게 찍은 다음 칸마다 가장 많은 색을 고른다."""
    bones, tex = {g['name']: g for g in data['groups']}, picture(data['tex']).load()
    gone = set(hidden)
    for g in data['groups']:
        if g['parent'] in gone: gone.add(g['name'])

    def world(bone, p):
        while bone:
            g = bones[bone]
            pv = g['pivot']
            r = turn(g['rot'], [p[i] - pv[i] for i in range(3)])
            p = [r[i] + pv[i] for i in range(3)]
            bone = g['parent']
        return turn((0, 0, -lean), turn((12, 0, 0), turn((0, yaw + 180, 0), p)))
    quads = []
    for c in data['cubes']:
        if c['group'] in gone: continue
        (x, y, z), (w, h, d), (u, v), f = c['org'], c['size'], c['uv'], c['infl']
        x0, y0, z0, x1, y1, z1 = x - f, y - f, z - f, x + w + f, y + h + f, z + d + f
        # [왼쪽 위, 오른쪽 위, 왼쪽 아래]와 그림의 자리, 바깥에서 본 밝기
        for corners, (s, t, sw, sh) in ((((x0, y1, z0), (x1, y1, z0), (x0, y0, z0)), (u + d + w, v + d, -w, h)), (((x1, y1, z1), (x0, y1, z1), (x1, y0, z1)), (u + 2 * d + 2 * w, v + d, -w, h)),
                                        (((x1, y1, z0), (x1, y1, z1), (x1, y0, z0)), (u + d, v + d, -d, h)), (((x0, y1, z1), (x0, y1, z0), (x0, y0, z1)), (u + 2 * d + w, v + d, -d, h)),
                                        (((x0, y1, z1), (x1, y1, z1), (x0, y1, z0)), (u + d + w, v, -w, d)), (((x0, y0, z0), (x1, y0, z0), (x0, y0, z1)), (u + d + 2 * w, v, -w, d))):
            if sw and sh: quads.append(([world(c['group'], p) for p in corners], (s, t, sw, sh)))
    xs, ys = [p[0] for q, _ in quads for p in q], [p[1] for q, _ in quads for p in q]
    many, wide = size * 6, max(max(xs) - min(xs), max(ys) - min(ys)) * 1.03
    k, cx, cy = many / wide, (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    shot, deep = {}, {}
    for (a, b, c), (s, t, sw, sh) in quads:
        e, g = [b[i] - a[i] for i in range(3)], [c[i] - a[i] for i in range(3)]
        n = [e[1] * g[2] - e[2] * g[1], e[2] * g[0] - e[0] * g[2], e[0] * g[1] - e[1] * g[0]]
        long = math.sqrt(sum(q * q for q in n)) or 1
        light = 0.72 + 0.28 * abs(n[1] / long) + 0.1 * (n[0] / long)
        su, sv = max(1, int(math.dist(a, b) * k * 1.5)), max(1, int(math.dist(a, c) * k * 1.5))
        for i in range(su):
            for j in range(sv):
                p, q = (i + 0.5) / su, (j + 0.5) / sv
                r, gr, bl, al = tex[min(data['tw'] - 1, max(0, math.floor(s + sw * p))), min(data['th'] - 1, max(0, math.floor(t + sh * q)))]
                if al < 128: continue
                x, y, z = (a[o] + e[o] * p + g[o] * q for o in range(3))
                at = (int((x - cx) * k + many / 2), int(many / 2 - (y - cy) * k))
                if z > deep.get(at, -1e9):
                    deep[at], shot[at] = z, tuple(min(255, int(o * light)) for o in (r, gr, bl))
    out = Image.new('RGBA', (size, size))
    for y in range(size):
        for x in range(size):
            found = [shot[p] for p in ((x * 6 + i, y * 6 + j) for i in range(6) for j in range(6)) if p in shot]
            if len(found) < 13: continue
            found.sort(key=sum)
            out.putpixel((x, y), found[len(found) // 2] + (255,))
    # 어두운 테두리
    edge = out.copy()
    for y in range(size):
        for x in range(size):
            if out.getpixel((x, y))[3]: continue
            if any(0 <= x + i < size and 0 <= y + j < size and out.getpixel((x + i, y + j))[3] for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))): edge.putpixel((x, y), (12, 64, 72, 255))
    return edge


def main(page):
    found = {}
    for name in BEASTS + GEAR:
        with open(os.path.join(page, 'm', name + '.json')) as file: found[name] = json.load(file)
        model(name, found[name])
    icons(page)
    for name, (which, yaw, lean) in BAG.items():
        save(os.path.join(ASSETS, 'textures/item', name + '.png'), bag(found[which], yaw, lean, hidden=('lv3', 'lv4', 'lv5') if which == 'hammer' else ()))


if __name__ == '__main__':
    main(sys.argv[1])
