"""전설의 현상수배 좀비가 가까이 있을 때 도는 곡. python3 art/sounds/bounty_legend.py (numpy, scipy, ffmpeg가 있어야 한다)"""
import os
import subprocess

import numpy as np
from scipy.signal import butter, sosfilt

RATE = 44100
BEAT = 60 / 104
BARS = 16
LENGTH = int(BARS * 4 * BEAT * RATE)
HOME = os.path.join(os.path.dirname(__file__), '../..')
dice = np.random.default_rng(25)
# 끝과 처음이 이어지도록, 끝을 넘은 소리는 처음으로 돌려보낸다.
mix = np.zeros((2, LENGTH))


def put(sound, beat, pan=0.0, loud=1.0):
    at = (int(beat * BEAT * RATE) + np.arange(len(sound))) % LENGTH
    np.add.at(mix[0], at, sound * loud * np.cos((pan + 1) * np.pi / 4))
    np.add.at(mix[1], at, sound * loud * np.sin((pan + 1) * np.pi / 4))


def clock(beats):
    return np.arange(int(beats * BEAT * RATE)) / RATE


def low(sound, edge, order=2):
    return sosfilt(butter(order, edge, 'low', fs=RATE, output='sos'), sound)


def band(sound, a, b):
    return sosfilt(butter(2, [a, b], 'band', fs=RATE, output='sos'), sound)


def pitch(note):
    return 440 * 2 ** ((note - 69) / 12)


def shape(t, rise, fall):
    return np.clip(t / rise, 0, 1) * np.clip((t[-1] - t) / fall, 0, 1)


def brass(note, beats, edge=1400):
    """조금씩 어긋난 톱니 셋. 세게 불수록 밝다."""
    t = clock(beats)
    f = pitch(note)
    saw = sum(2 * ((f * d * t + p) % 1) - 1 for d, p in ((1, 0), (1.004, 0.3), (0.996, 0.7)))
    return low(saw, edge) * shape(t, 0.05, 0.12) * (0.75 + 0.25 * np.exp(-t * 4))


def choir(note, beats):
    t = clock(beats)
    f = pitch(note) * (1 + 0.004 * np.sin(2 * np.pi * 5.1 * t))
    saw = 2 * ((np.cumsum(f) / RATE) % 1) - 1
    return (band(saw, 500, 900) + 0.6 * band(saw, 900, 1300) + 0.25 * band(saw, 2300, 3000)) * shape(t, 0.35, 0.5)


def drum(deep, seconds=0.9):
    t = np.arange(int(seconds * RATE)) / RATE
    body = np.sin(2 * np.pi * (deep * t + 18 * (1 - np.exp(-t * 26)) / 26 * deep / 50)) * np.exp(-t * 5.5)
    return body + 0.35 * low(dice.standard_normal(len(t)), 900) * np.exp(-t * 34)


def tick():
    t = np.arange(int(0.09 * RATE)) / RATE
    return band(dice.standard_normal(len(t)), 3500, 8000) * np.exp(-t * 60)


def bell(note):
    t = np.arange(int(2.6 * RATE)) / RATE
    f = pitch(note)
    return sum(a * np.sin(2 * np.pi * f * k * t) * np.exp(-t * d) for k, a, d in ((1, 1, 1.6), (2.76, 0.5, 2.6), (5.4, 0.25, 4.5)))


# 라단조. 마디마다의 화음
CHORDS = [(50, 57, 62, 65), (50, 57, 62, 65), (46, 53, 58, 62), (45, 52, 57, 61)] * 2 + [(43, 50, 58, 62), (50, 57, 62, 65), (46, 53, 58, 65), (45, 52, 61, 64)] * 2
TUNE = {4: [(0, 74, 1.5), (1.5, 77, .5), (2, 76, 1), (3, 74, 1)], 5: [(0, 69, 3), (3, 72, 1)], 6: [(0, 74, 1.5), (1.5, 70, .5), (2, 77, 2)], 7: [(0, 76, 2), (2, 73, 2)],
        8: [(0, 79, 1.5), (1.5, 77, .5), (2, 74, 2)], 9: [(0, 77, 1), (1, 76, 1), (2, 74, 2)], 10: [(0, 77, 1.5), (1.5, 74, .5), (2, 70, 1), (3, 74, 1)], 11: [(0, 76, 3), (3, 73, 1)],
        12: [(0, 79, 1), (1, 82, 1), (2, 81, 1), (3, 79, 1)], 13: [(0, 77, 1.5), (1.5, 79, .5), (2, 81, 2)], 14: [(0, 82, 2), (2, 81, 1), (3, 77, 1)], 15: [(0, 76, 2), (2, 73, 1), (3, 69, 1)]}

for bar, chord in enumerate(CHORDS):
    start = bar * 4
    for beat in (0, .75, 1.5, 2, 2.75, 3.5):
        put(brass(chord[0] - 12, .42, 700), start + beat, 0, 0.34 if beat in (0, 2) else 0.24)
    if bar >= 2:
        for i, note in enumerate(chord[1:]):
            put(choir(note, 4.2), start, (-0.5, 0.5, 0)[i], 0.42)
    for beat, note, long in TUNE.get(bar, []):
        put(brass(note - 12, long, 2100), start + beat, -0.2, 0.2)
        if bar >= 8:
            put(brass(note, long, 3000), start + beat, 0.25, 0.12)
    for beat, loud in ((0, 1), (1.5, .55), (2, .85), (3, .4), (3.5, .6)):
        put(drum(48), start + beat, 0, 0.8 * loud)
    if bar % 4 == 3:
        for i in range(6):
            put(drum(74 + i * 4, .4), start + 2.5 + i * .25, -0.5 + i * .2, 0.25 + i * .06)
    if bar >= 4:
        for i in range(16):
            put(tick(), start + i * .25, 0.4, 0.1 if i % 4 else 0.2)
    if bar % 4 == 0:
        put(bell(62), start, 0.1, 0.22)
        put(bell(50), start, -0.1, 0.3)

# 넓은 곳의 울림도 처음으로 이어진다.
tail = dice.standard_normal((2, LENGTH)) * np.exp(-np.arange(LENGTH) / RATE * 3.2)
wet = np.fft.irfft(np.fft.rfft(mix, axis=1) * np.fft.rfft(np.array([low(one, 3800) for one in tail]), axis=1), LENGTH, axis=1)
mix += 0.3 * wet / np.abs(wet).max() * np.abs(mix).max()
mix = np.tanh(mix / np.abs(mix).max() * 1.6)
data = (mix / np.abs(mix).max() * 0.85 * 32767).T.astype('<i2').tobytes()
for version in ('1.18.2', '1.20.1'):
    to = os.path.join(HOME, version, 'src/main/resources/assets/levelzombies/sounds/bounty_legend.ogg')
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(RATE), '-ac', '2', '-i', '-', '-map_metadata', '-1', '-c:a', 'libvorbis', '-q:a', '2', to], input=data, check=True)
print(LENGTH / RATE)
