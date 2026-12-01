"""Ana's alert sounds, version 2: bell, beep, marimba (tick, start, end).

Changes from version 1:
  - every sound rings out to silence (about -60 dB) instead of being cut while still ringing;
  - the three sets are matched by loudness as heard on a phone speaker, not by peak;
  - the bell has a soft strike and beating partial pairs, like a struck bowl; the marimba has a mallet tap,
    bar overtones at 4x and 10x and a resonator swell.
All sounds are synthesized here, so they carry the same license as the repository.
Usage: python3 generate.py OUTPUT_DIR
"""
import os
import sys
import wave

import numpy as np

SR = 44100
A4, CS5, E5, A5, E6 = 440.0, 554.37, 659.26, 880.0, 1318.51
rng = np.random.default_rng(7)   # fixed: the same files every time


def t(dur):
    return np.arange(int(SR * dur)) / SR


def fade(x, attack=0.002, release=0.4):
    """A short attack, and a gentle cosine release at the very end (the sound is already near silence there)."""
    n = len(x); e = np.ones(n)
    a = min(int(SR * attack), n); r = min(int(SR * release), n)
    if a: e[:a] = np.linspace(0, 1, a)
    if r: e[-r:] *= 0.5 * (1 + np.cos(np.linspace(0, np.pi, r)))
    return x * e


def ring_time(tau, db=60):
    """Seconds for an exp(-t/tau) partial to fall by `db` dB."""
    return tau * db / 20 * np.log(10)


def noise_tap(dur, lo, hi, level):
    """A short band-limited noise burst: the strike of a stick or mallet."""
    n = int(SR * dur)
    spec = np.fft.rfft(rng.standard_normal(n))
    f = np.fft.rfftfreq(n, 1 / SR)
    spec[(f < lo) | (f > hi)] = 0
    x = np.fft.irfft(spec, n)
    x /= np.max(np.abs(x)) or 1
    return level * x * np.exp(-np.arange(n) / (SR * dur / 5))


def place(parts, total):
    out = np.zeros(int(SR * total))
    for start, sig in parts:
        i = int(SR * start); j = min(i + len(sig), len(out))
        out[i:j] += sig[: j - i]
    return out


# ---------- loudness: as heard on a phone speaker ----------
def speaker_weight(x):
    """Phone speakers give little below ~400 Hz; the ear is most sensitive at 1-4 kHz. Weight the spectrum alike."""
    spec = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR)
    w = np.clip((f - 300) / 500, 0, 1) * (1 + 0.6 * np.exp(-((np.log2(np.maximum(f, 1) / 2500)) ** 2)))
    return np.fft.irfft(spec * w, len(x))


def loudness_db(x):
    """Loudest 400 ms of the speaker-weighted signal, in dB RMS."""
    y = speaker_weight(x) ** 2
    win = int(SR * 0.4)
    c = np.convolve(y, np.ones(win) / win, mode="valid") if len(y) > win else np.array([y.mean()])
    return 10 * np.log10(c.max() + 1e-12)


def level(x, target_db, ceiling_db=-1.0):
    """Sets the loudness to `target_db`; a soft limiter keeps peaks under `ceiling_db`."""
    x = x * 10 ** ((target_db - loudness_db(x)) / 20)
    c = 10 ** (ceiling_db / 20)
    return c * np.tanh(x / c) if np.max(np.abs(x)) > c * 0.8 else x


LOUD, TICK = -10.5, -25.0   # start and end sounds; the countdown tick (dB, speaker-weighted)


# ---------- bell: a struck bowl ----------
# (ratio, amplitude, decay factor): partial pairs a fraction of a hertz apart beat slowly, as real bells do.
BOWL = [(1.0, 1.0, 1.0), (2.71, 0.5, 0.55), (5.15, 0.22, 0.32), (8.43, 0.08, 0.2)]


def bell(f, tau, dur=None):
    dur = dur or ring_time(tau) + 0.5
    x = t(dur); s = np.zeros_like(x)
    for r, a, d in BOWL:
        beat = 0.35 + 0.5 * r ** 0.5   # Hz between the two halves of the pair
        ph = rng.uniform(0, 2 * np.pi, 2)
        s += a * 0.5 * (np.sin(2 * np.pi * (f * r - beat / 2) * x + ph[0]) + np.sin(2 * np.pi * (f * r + beat / 2) * x + ph[1])) * np.exp(-x / (tau * d))
    s += place([(0, noise_tap(0.012, 2500, 7000, 0.25))], dur)
    return fade(s, 0.001, 0.3)


def bell_set():
    tick = level(bell(A5, 0.05, 0.3), TICK)
    start = level(bell(A5, 1.1) + 0.55 * bell(E6, 0.85, ring_time(1.1) + 0.5), LOUD)
    strike = bell(A5, 0.3) + 0.45 * bell(E6, 0.25, ring_time(0.3) + 0.5)
    last = bell(A5, 1.2) + 0.5 * bell(E6, 0.9, ring_time(1.2) + 0.5)
    end = level(place([(i * 1.0, strike) for i in range(4)] + [(4.0, last)], 4.0 + len(last) / SR), LOUD)
    return tick, start, end


# ---------- beep: soft sine beeps (unchanged in sound, matched in loudness) ----------
def beep(f, dur):
    x = t(dur)
    s = np.sin(2 * np.pi * f * x) + 0.15 * np.sin(2 * np.pi * 2 * f * x)
    return fade(s, 0.006, 0.03)


def beep_set():
    tick = level(beep(A5, 0.08), TICK)
    start = level(place([(0, beep(A5, 0.12)), (0.16, beep(E6, 0.5))], 0.7), LOUD)
    pair = place([(0, beep(E6, 0.1)), (0.18, beep(E6, 0.1))], 0.3)
    end = level(place([(i * 1.0, pair) for i in range(5)], 4.3), LOUD)
    return tick, start, end


# ---------- marimba: a rosewood bar over a tuned tube ----------
def marimba(f, tau, dur=None):
    dur = dur or ring_time(tau) + 0.3
    x = t(dur)
    swell = 1 - 0.35 * np.exp(-x / 0.03)   # the resonator tube takes a moment to speak
    s = (np.sin(2 * np.pi * f * x) * np.exp(-x / tau) * swell
         + 0.3 * np.sin(2 * np.pi * f * 4.0 * x) * np.exp(-x / (tau * 0.2))
         + 0.08 * np.sin(2 * np.pi * f * 9.9 * x) * np.exp(-x / (tau * 0.06)))
    s += place([(0, noise_tap(0.006, 1500, 5000, 0.18))], dur)
    return fade(s, 0.001, 0.2)


def marimba_set():
    tick = level(marimba(A5, 0.07, 0.35), TICK)
    start = level(place([(0, marimba(A5, 0.6)), (0.12, marimba(E6, 0.55))], 0.12 + ring_time(0.6) + 0.3), LOUD)
    parts = [(i * 1.0, marimba(n, 0.35)) for i, n in enumerate([A4, CS5, E5, A5])]
    last = [(4.0, marimba(A5, 0.65)), (4.06, marimba(E6, 0.6))]
    end = level(place(parts + last, 4.06 + ring_time(0.65) + 0.3), LOUD)
    return tick, start, end


def write(path, x):
    pcm = (np.clip(x, -1, 1) * 32767).astype(np.int16)
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())


def main(out):
    for name, fn in [("bell", bell_set), ("beep", beep_set), ("marimba", marimba_set)]:
        tick, start, end = fn()
        d = os.path.join(out, name); os.makedirs(d, exist_ok=True)
        write(os.path.join(d, "tick.wav"), tick); write(os.path.join(d, "start.wav"), start); write(os.path.join(d, "end.wav"), end)


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else os.path.dirname(os.path.abspath(__file__)))
