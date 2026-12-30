"""특수 좀비 일곱과 해골 말의 도안(art/mobs/specials)을 게임 리소스로 옮긴다.
쓰는 법: for f in killer necro commander healer horseman trident storm extras; do python3 art/mobs/specials/$f.py; done
         python3 art/mobs/export_specials.py /tmp/specials
날아가는 삼지창과 돌진하는 보통 좀비도 함께 옮기고, 왕좌에 앉은 네크로맨서와 달아나는 제물의 동작을 여기서 만든다."""
import base64, json, math, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, '1.20.1/src/main/resources/assets/levelzombies')
NAMES = {'killer': 'killer', 'necromancer': 'necromancer', 'commander': 'commander', 'healer': 'healer', 'horseman': 'horseman', 'skeleton_horse': 'skeleton_horse',
         'trident': 'trident', 'storm_trident': 'storm_trident', 'spear_teal': 'trident_projectile', 'spear_storm': 'storm_trident_projectile'}
TAU = math.tau


def step(a, b, x):
    k = max(0, min(1, (x - a) / (b - a)))
    return k * k * (3 - 2 * k)


def at(keys, time):
    """곧게 잇는 키의 값"""
    if len(keys) < 2 or time <= keys[0][0]: return keys[0][1:]
    for a, b in zip(keys, keys[1:]):
        if time <= b[0]:
            k = (time - a[0]) / (b[0] - a[0])
            return [p + (q - p) * k for p, q in zip(a[1:], b[1:])]
    return keys[-1][1:]


def seated(model):
    """허리 아래는 왕좌에 앉고 윗몸은 있던 동작을 그대로 한다."""
    anim = model['anim']
    legs = {'right_leg': (84, -10, 0), 'left_leg': (84, 10, 0), 'right_shin': (-78, 0, 0), 'left_shin': (-78, 0, 0), 'right_foot': (-4, 0, 0), 'left_foot': (-4, 0, 0)}
    # 앞자락은 무릎을 덮고 늘어지고, 뒷자락은 앉은 자리에 눌린다.
    for i, (top, mid) in enumerate([(66, -48), (62, -44), (12, 0), (-2, 0), (-10, 0), (-10, 0), (-2, 0), (12, 0), (62, -44)]):
        legs.update({f'rb{i}_0': (top, 0, 0), f'rb{i}_1': (mid, 0, 0), f'rb{i}_2': (-14 if mid else 0, 0, 0)})

    def sit(length, source, change=lambda bone, time, now: now):
        count = round(length * 22)
        tracks = {bone: {'rotation': [[0, *turn]]} for bone, turn in legs.items()}
        for bone, old in source['tracks'].items():
            if bone in tracks or bone == 'root': continue
            tracks[bone] = {}
            for channel, keys in old.items():
                moved = [[round(length * i / count, 4), *(round(v, 2) for v in change((bone, channel), length * i / count, at(keys, length * i / count % (source['length'] + 1e-6))))] for i in range(count + 1)]
                tracks[bone][channel] = moved
        return {'length': length, 'linear': True, 'tracks': tracks}

    # 지팡이를 곧게 뻗어 가리킨다.
    aim = {('right_arm', 'rotation'): (92, -4, 6), ('right_fore', 'rotation'): (6, 0, 0), ('right_hand', 'rotation'): (-92, 0, -10), ('body', 'rotation'): (-5, 6, 0),
           ('chest', 'rotation'): (-6, 6, 0), ('head', 'rotation'): (2, -10, 0), ('jaw', 'rotation'): (24, 0, 0)}

    def point(key, time, now):
        k = step(0, .6, time) * (1 - step(2.6, 3.6, time))
        return [a + (b - a) * k for a, b in zip(now, aim[key])] if key in aim else now

    calm = anim['idle']
    anim['sit'] = sit(calm['length'], calm)
    anim['sit_cast'] = sit(anim['summon']['length'], anim['summon'])
    anim['sit_point'] = sit(calm['length'], calm, point)


def write(name, model):
    for key, end in ('tex', ''), ('glow', '_glow'):
        with open(f'{ASSETS}/textures/entity/{name}{end}.png', 'wb') as out: out.write(base64.b64decode(model.pop(key).split(',', 1)[1]))
    for clip in model['anim'].values():
        for track in clip['tracks'].values():
            for channel, keys in track.items():
                if all(key[1:] == keys[0][1:] for key in keys): track[channel] = keys[:1]
                else: track[channel] = [[round(key[0], 3), *(round(v, 3 if channel == 'scale' else 2) for v in key[1:])] for key in keys]
    with open(f'{ASSETS}/mob_models/{name}.json', 'w') as out: json.dump(model, out, separators=(',', ':'))


def offering():
    """제물이 된 주민: 비틀거리며 달아나기(flee)와 갈고리에 끌려가기(drag). 자세는 도 단위다."""
    path = f'{ASSETS}/mob_models/captive_villager.json'
    with open(path) as file: model = json.load(file)
    sn = math.sin

    def clip(name, length, bones, count=24):
        # 두 배 촘촘한 모델이라서 옮기는 거리는 도안에서 이미 두 배다.
        model['anim'][name] = {'length': length, 'linear': True, 'tracks': {bone: {channel: [[round(length * i / count, 3), *(round(v, 2) for v in turn(TAU * i / count))] for i in range(count + 1)]
                               for channel, turn in channels.items()} for bone, channels in bones.items()}}

    turn = lambda way: {'rotation': way}
    clip('flee', 1.0, {'body': {'rotation': lambda a: (-17 + 4 * sn(2 * a), 9 * sn(a), 7 * sn(a + .5)), 'position': lambda a: (0, -1.6 + 1.5 * sn(2 * a + .8), 0)},
                       'head': turn(lambda a: (14 + 4 * sn(2 * a), 12 + 20 * sn(a + .6), -5 * sn(a))),
                       'right_leg': turn(lambda a: (34 * sn(a), 0, 3)), 'right_shin': turn(lambda a: (-22 - 24 * sn(a + 1.4), 0, 0)),
                       'left_leg': turn(lambda a: (-34 * sn(a), 0, -3)), 'left_shin': turn(lambda a: (-22 + 24 * sn(a + 1.4), 0, 0)),
                       'right_arm': turn(lambda a: (72 - 34 * sn(a), 0, 14 + 8 * sn(2 * a))), 'right_fore': turn(lambda a: (34 + 18 * sn(2 * a + 1), 0, 0)),
                       'left_arm': turn(lambda a: (72 + 34 * sn(a), 0, -14 + 8 * sn(2 * a))), 'left_fore': turn(lambda a: (34 + 18 * sn(2 * a + 2.4), 0, 0))})
    clip('drag', .5, {'body': turn(lambda a: (4 * sn(a), 0, 9 * sn(a))), 'head': turn(lambda a: (42 + 7 * sn(a), 24 * sn(a), 0)),
                      'right_arm': turn(lambda a: (150 + 30 * sn(a), 0, 14)), 'right_fore': turn(lambda a: (24 - 22 * sn(a), 0, 0)),
                      'left_arm': turn(lambda a: (150 - 30 * sn(a), 0, -14)), 'left_fore': turn(lambda a: (24 + 22 * sn(a), 0, 0)),
                      'right_leg': turn(lambda a: (-4 + 12 * sn(a), 0, 4)), 'right_shin': turn(lambda a: (-24 - 20 * sn(a), 0, 0)),
                      'left_leg': turn(lambda a: (-4 - 12 * sn(a), 0, -4)), 'left_shin': turn(lambda a: (-24 + 20 * sn(a), 0, 0))}, 12)
    with open(path, 'w') as out: json.dump(model, out, separators=(',', ':'), ensure_ascii=False)


def main(folder):
    for name, given in NAMES.items():
        with open(f'{folder}/new_{name}.json') as file: model = json.load(file)
        if name == 'necromancer': seated(model)
        write(given, model)
    offering()


if __name__ == '__main__': main(sys.argv[1])
