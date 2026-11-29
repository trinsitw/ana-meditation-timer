"""Generate Ana's alert sound sets: bell, beep, marimba.

Each set has three sounds that share one pitch plan:
  tick.wav   countdown tick, once per second (A5, short and quiet)
  start.wav  second 0, the sit begins (A5 + E6, fuller)
  end.wav    time is up, about 5 seconds, last note rings out

All sounds are synthesized here, so they carry the same license as this repository.

Usage: python3 generate.py OUTPUT_DIR
"""
import os
import sys
import wave

import numpy as np

SR = 44100
A4, CS5, E5, A5, E6 = 440.0, 554.37, 659.26, 880.0, 1318.51


def t(dur):
    return np.arange(int(SR * dur)) / SR


def env(x, attack=0.004, release=0.02):
    n = len(x)
    a = min(int(SR * attack), n)
    r = min(int(SR * release), n)
    e = np.ones(n)
    if a:
        e[:a] = np.linspace(0, 1, a)
    if r:
        e[-r:] *= np.linspace(1, 0, r)
    return x * e


def norm(x, db):
    peak = np.max(np.abs(x)) or 1.0
    return x / peak * (10 ** (db / 20))


def place(parts, total):
    out = np.zeros(int(SR * total))
    for start, sig in parts:
        i = int(SR * start)
        j = min(i + len(sig), len(out))
        out[i:j] += sig[: j - i]
    return out


# ---------- bell: inharmonic partials, long decays ----------
BELL_PARTIALS = [(1.0, 1.0, 1.0), (2.0, 0.45, 0.7), (2.76, 0.35, 0.5), (4.07, 0.2, 0.35), (5.40, 0.12, 0.25)]


def bell(f, dur, decay):
    x = t(dur)
    s = sum(a * np.sin(2 * np.pi * f * r * x) * np.exp(-x / (decay * d)) for r, a, d in BELL_PARTIALS)
    return env(s, 0.002, 0.05)


def bell_set():
    tick = norm(bell(A5, 0.25, 0.06), -14)
    start = norm(bell(A5, 3.0, 1.2) + 0.6 * bell(E6, 3.0, 0.9), -3)
    strike = bell(A5, 1.0, 0.35) + 0.5 * bell(E6, 1.0, 0.3)
    last = bell(A5, 3.0, 1.2) + 0.5 * bell(E6, 3.0, 0.9)
    end = norm(place([(i * 1.0, strike) for i in range(4)] + [(4.0, last)], 7.0), -3)
    return tick, start, end


# ---------- beep: soft sine beeps ----------
def beep(f, dur):
    x = t(dur)
    s = np.sin(2 * np.pi * f * x) + 0.15 * np.sin(2 * np.pi * 2 * f * x)
    return env(s, 0.006, 0.03)


def beep_set():
    tick = norm(beep(A5, 0.08), -14)
    start = norm(place([(0, beep(A5, 0.12)), (0.16, beep(E6, 0.5))], 0.7), -4)
    pair = place([(0, beep(E6, 0.1)), (0.18, beep(E6, 0.1))], 0.3)
    end = norm(place([(i * 1.0, pair) for i in range(5)], 5.1), -4)
    return tick, start, end


# ---------- marimba: tuned wooden bar ----------
def marimba(f, dur, decay=0.55):
    x = t(dur)
    s = (np.sin(2 * np.pi * f * x) * np.exp(-x / decay)
         + 0.35 * np.sin(2 * np.pi * f * 3.93 * x) * np.exp(-x / (decay * 0.18))
         + 0.1 * np.sin(2 * np.pi * f * 9.2 * x) * np.exp(-x / (decay * 0.05)))
    return env(s, 0.002, 0.05)


def marimba_set():
    tick = norm(marimba(A5, 0.4, 0.08), -14)
    start = norm(place([(0, marimba(A5, 3.0, 0.7)), (0.12, marimba(E6, 3.0, 0.7))], 3.2), -3)
    # end phrase climbs low -> high, then A5 + E6 rings out (same pair as start)
    parts = [(i * 1.0, marimba(n, 1.4, 0.4)) for i, n in enumerate([A4, CS5, E5, A5])]
    parts += [(4.0, marimba(A5, 3.0, 0.7)), (4.06, marimba(E6, 3.0, 0.7))]
    end = norm(place(parts, 7.0), -3)
    return tick, start, end


def write(path, x):
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(pcm.tobytes())


def main(out):
    for name, fn in [("bell", bell_set), ("beep", beep_set), ("marimba", marimba_set)]:
        tick, start, end = fn()
        d = os.path.join(out, name)
        os.makedirs(d, exist_ok=True)
        write(os.path.join(d, "tick.wav"), tick)
        write(os.path.join(d, "start.wav"), start)
        write(os.path.join(d, "end.wav"), end)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.abspath(__file__)))
