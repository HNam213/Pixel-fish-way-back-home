"""Rebuild the four original, deterministic chip-music cues used by the overhaul.

No third-party samples. Runtime playback uses the generated WAVs, not Python.
"""
from pathlib import Path
import array
import math
import random
import wave

RATE = 22050
OUT = Path(__file__).resolve().parents[1] / "assets" / "audio" / "dynamic"


def hz(midi):
    return 440.0 * 2.0 ** ((midi - 69) / 12.0)


def note(data, start, duration, midi, gain, color=0.15):
    offset = int(start * RATE)
    count = int(duration * RATE)
    freq = hz(midi)
    for k in range(count):
        index = offset + k
        if index >= len(data):
            break
        t = k / RATE
        envelope = min(1.0, t / .008) * min(1.0, (duration - t) / .065)
        envelope *= math.exp(-t * 1.8)
        phase = 2 * math.pi * freq * t
        sound = math.sin(phase) + color * math.sin(3 * phase) + .06 * math.sin(5 * phase)
        data[index] += sound * envelope * gain


def drum(data, start, gain, seed):
    rng = random.Random(seed)
    offset = int(start * RATE)
    for k in range(int(.11 * RATE)):
        if offset + k >= len(data):
            break
        t = k / RATE
        data[offset + k] += gain * math.exp(-t * 50) * (
            .75 * math.sin(2 * math.pi * (75 * t - 110 * t * t))
            + .12 * (rng.random() * 2 - 1))


def save(name, data, loop=False):
    # Tiny edge ramps prevent discontinuities without an audible gap at a loop boundary.
    edge = int(.004 * RATE)
    for i in range(edge):
        data[i] *= i / edge
        data[-1 - i] *= i / edge
    peak = max(1.0, max(abs(x) for x in data) / .82)
    pcm = array.array("h", (int(max(-1, min(1, x / peak)) * 32767) for x in data))
    import sys
    if sys.byteorder != "little":
        pcm.byteswap()
    with wave.open(str(OUT / name), "wb") as stream:
        stream.setnchannels(1)
        stream.setsampwidth(2)
        stream.setframerate(RATE)
        stream.writeframes(pcm.tobytes())
    print(name, len(data) / RATE, "seconds")


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    danger = [0.0] * (RATE * 8)
    dark = [45, 52, 46, 52, 45, 55, 52, 46]
    for i in range(32):
        note(danger, i * .25, .225, dark[i % 8], .26, .35)
        if i % 2 == 0:
            drum(danger, i * .25, .28, 4800 + i)
        if i % 4 == 3:
            note(danger, i * .25, .20, dark[i % 8] + 24, .065, .4)
    save("danger_loop.wav", danger, True)

    combo = [0.0] * (RATE * 8)
    melody = [69, 72, 76, 79, 76, 72, 74, 76, 69, 72, 76, 81, 79, 76, 74, 72]
    for i in range(32):
        note(combo, i * .25, .22, melody[i % 16], .19, .28)
        if i % 2 == 0:
            note(combo, i * .25, .43, [45, 48, 43, 40][(i // 8) % 4], .16)
        drum(combo, i * .25, .10 if i % 2 else .17, 9200 + i)
    save("combo_loop.wav", combo, True)

    win = [0.0] * int(RATE * 3.2)
    for i, pitch in enumerate([69, 72, 76, 81]):
        note(win, i * .16, .55 if i < 3 else 2.2, pitch, .23, .22)
    for pitch in [57, 64, 69, 72]:
        note(win, .64, 2.2, pitch, .11)
    save("victory.wav", win)

    lose = [0.0] * int(RATE * 2.8)
    for i, pitch in enumerate([64, 62, 60, 57]):
        note(lose, i * .26, 1.4, pitch, .19, .1)
    note(lose, .78, 1.7, 45, .17)
    save("defeat.wav", lose)


if __name__ == "__main__":
    main()
