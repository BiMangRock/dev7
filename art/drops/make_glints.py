"""새긴 무기의 반짝임 그림을 만든다. 이어 붙여도 티가 나지 않는 64x64 빛줄기. 사용법: python3 art/drops/make_glints.py"""
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path(__file__).parents[2] / '1.20.1/src/main/resources/assets/levelzombies/textures/misc'
# 보스마다 빛줄기 두 가지의 색. 광기는 보라와 빨강이 번갈아 나온다.
COLORS = {'holy': ('#c89030', '#fff0b0'), 'fallen': ('#a01818', '#ff5038'), 'stone': ('#2e8040', '#90f090'), 'bloom': ('#c04880', '#ffb0d8'),
          'jest': ('#8030d8', '#f03860'), 'wraith': ('#1880b0', '#80f0ff'), 'blood': ('#80081c', '#f02840')}


def rgb(text):
    return np.array([int(text[i:i + 2], 16) for i in (1, 3, 5)], float)


y, x = np.mgrid[0:64, 0:64] / 64
rng = np.random.default_rng(7)
streaks = []
for _ in range(2):
    light = np.zeros((64, 64))
    for _ in range(6):
        a, b, offset, sharp = rng.integers(1, 5), rng.integers(1, 5), rng.random(), rng.choice([4, 8, 14])
        bend = 0.05 * np.sin(2 * np.pi * (x + rng.random()))
        light += (0.5 + 0.5 * np.cos(2 * np.pi * (a * x + b * y + offset + bend))) ** sharp
    streaks.append(np.clip(light / light.max(), 0, 1)[..., None])
OUT.mkdir(parents=True, exist_ok=True)
for name, (first, second) in COLORS.items():
    image = np.clip(rgb(first) * (0.45 + 0.45 * streaks[0]) + rgb(second) * 0.75 * streaks[1], 0, 255).astype('uint8')
    Image.fromarray(image).save(OUT / f'glint_{name}.png')
