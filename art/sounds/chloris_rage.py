"""클로리스 광폭화의 소리를 만든다. python3 art/sounds/chloris_rage.py (numpy, scipy, ffmpeg가 있어야 한다)"""
import os
import subprocess

import numpy as np
from scipy.signal import butter, sosfilt

RATE = 44100
OUT = os.path.join(os.path.dirname(__file__), '../../1.20.1/src/main/resources/assets/levelzombies/sounds')
dice = np.random.default_rng(11)


def clock(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def band(sound, low, high, order=2):
    return sosfilt(butter(order, [low, high], 'band', fs=RATE, output='sos'), sound)


def ramp(a, b, t):
    k = np.clip((t - a) / (b - a), 0, 1)
    return k * k * (3 - 2 * k)


def room(sound, seconds, much):
    """넓은 곳에서 울리는 꼬리"""
    tail = dice.standard_normal(int(seconds * RATE)) * np.exp(-clock(seconds) * 5 / seconds)
    tail = band(tail, 200, 5000)
    size = len(sound) + len(tail)
    wet = np.fft.irfft(np.fft.rfft(sound, size) * np.fft.rfft(tail, size), size)[:len(sound)]
    return sound + much * wet / (np.abs(wet).max() + 1e-9) * np.abs(sound).max()


def save(name, sound, loud=0.85):
    sound = sound / np.abs(sound).max() * loud
    sound[-RATE // 20:] *= np.linspace(1, 0, RATE // 20)
    data = (sound * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 's16le', '-ar', str(RATE), '-ac', '1', '-i', '-', '-map_metadata', '-1', '-c:a', 'libvorbis', '-q:a', '3',
                    os.path.join(OUT, name + '.ogg')], input=data, check=True)


def voice(pitch, formants, rough):
    """목청의 떨림을 입 모양의 울림에 통과시킨 목소리"""
    phase = np.cumsum(pitch) / RATE
    source = 2 * (phase % 1) - 1 + rough * dice.standard_normal(len(pitch))
    return sum(gain * band(source, middle * 0.86, middle * 1.16) for middle, gain in formants)


def breath():
    """떨리며 들이쉬었다가 거칠게 내쉰다."""
    t = clock(2.4)
    noise = dice.standard_normal(len(t))
    drawn = band(noise, 1400, 4200) * ramp(0.05, 0.8, t) * (1 - ramp(0.95, 1.1, t))
    let = band(noise, 500, 2200) * ramp(1.15, 1.35, t) * (1 - ramp(1.6, 2.35, t)) * 1.3
    shake = 1 + 0.45 * np.sin(2 * np.pi * 9.5 * t + 1.5 * np.sin(5 * t))
    hum = voice(230 + 12 * np.sin(2 * np.pi * 8 * t), [(700, 1), (1200, 0.5)], 0.1) * ramp(1.2, 1.5, t) * (1 - ramp(1.6, 2.2, t))
    save('chloris_breath', room((drawn + let) * shake + 0.3 * hum * shake, 0.6, 0.25), 0.7)


def scream():
    """찢어지는 외침 뒤로 심장 소리가 남는다."""
    t = clock(4.6)
    rise = 430 + 420 * ramp(0, 0.35, t) - 60 * ramp(0.5, 1.6, t) - 300 * ramp(1.5, 2.3, t)
    shake = 1 + 0.022 * np.sin(2 * np.pi * 7 * t) + 0.012 * band(dice.standard_normal(len(t)), 20, 90) * 6
    shape = ramp(0, 0.06, t) * (1 - ramp(1.4, 2.3, t))
    mouth = [(980, 1), (1500, 0.8), (3000, 0.7), (4200, 0.35)]
    cry = voice(rise * shake, mouth, 0.35) + 0.6 * voice(rise * shake * 1.06, mouth, 0.3) + 0.5 * voice(rise * shake * 0.5, mouth, 0.5)
    cry = np.tanh(3.2 * cry / np.abs(cry).max()) * shape
    boom = np.sin(2 * np.pi * np.cumsum(38 + 60 * np.exp(-t * 7)) / RATE) * np.exp(-t * 2.4)
    heart = np.zeros(len(t))
    for beat in (2.2, 2.45, 3.05, 3.3, 3.85, 4.08):
        after = np.clip(t - beat, 0, None)
        heart += np.where(t >= beat, np.sin(2 * np.pi * (46 + 40 * np.exp(-after * 30)) * after) * np.exp(-after * 13), 0)
    save('chloris_scream', room(cry + 0.7 * boom, 1.6, 0.4) + 0.75 * heart, 0.92)


def music_box():
    """낡은 오르골의 느린 자장가"""
    notes = [(0, 76), (0.42, 79), (0.84, 84), (1.45, 83), (1.87, 79), (2.48, 81), (2.9, 76), (3.32, 79), (3.95, 74), (4.37, 76), (4.8, 72)]
    low = [(0, 60), (1.45, 55), (2.48, 57), (3.95, 55), (4.8, 48)]
    t = clock(8)
    out = np.zeros(len(t))
    for start, key in notes + low:
        pitch, after = 440 * 2 ** ((key - 69) / 12) * (1 + 0.0015 * dice.standard_normal()), np.clip(t - start, 0, None)
        out += np.where(t >= start, sum(g * np.sin(2 * np.pi * pitch * m * after) * np.exp(-after * d) for m, g, d in ((1, 1, 2.1), (2.01, 0.35, 3.2), (5.42, 0.18, 9))), 0) * (0.5 if key < 65 else 1)
        out += np.where(t >= start, dice.standard_normal(len(t)) * np.exp(-after * 260) * 0.12, 0)
    save('chloris_music_box', room(out, 1.8, 0.3), 0.7)


breath()
scream()
music_box()
