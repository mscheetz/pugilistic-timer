#!/usr/bin/env python3
"""Synthesises five wooden bang candidates for the warning cue.

Outputs 44.1 kHz mono WAV files to artifacts/wood-bang-samples/:
  wood-bang-1.wav  Dry woodblock
  wood-bang-2.wav  Hollow box knock
  wood-bang-3.wav  Deep thock
  wood-bang-4.wav  Tight bamboo clack
  wood-bang-5.wav  Warm double-wood knock

Usage: python3 scripts/generate_wood_bang_samples.py
"""

from __future__ import annotations

import math
import random
import struct
import wave
from pathlib import Path

SAMPLE_RATE = 44_100
PROJECT_ROOT = Path(__file__).resolve().parent.parent
OUTPUT_DIR = PROJECT_ROOT / "artifacts" / "wood-bang-samples"


def _fade(samples: list[float], fade_in_s: float, fade_out_s: float) -> None:
    fade_in = max(1, int(fade_in_s * SAMPLE_RATE))
    fade_out = max(1, int(fade_out_s * SAMPLE_RATE))
    for i in range(min(fade_in, len(samples))):
        samples[i] *= i / fade_in
    for i in range(min(fade_out, len(samples))):
        samples[-1 - i] *= i / fade_out


def _normalise(samples: list[float], peak: float = 0.88) -> list[float]:
    highest = max(abs(sample) for sample in samples) or 1.0
    scale = peak / highest
    return [sample * scale for sample in samples]


def _write_wave(path: Path, samples: list[float]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as handle:
        handle.setnchannels(1)
        handle.setsampwidth(2)
        handle.setframerate(SAMPLE_RATE)
        frames = b"".join(
            struct.pack("<h", int(max(-1.0, min(1.0, sample)) * 32_767))
            for sample in samples
        )
        handle.writeframes(frames)


def _synth(
    modes: list[tuple[float, float, float, float]],
    *,
    duration: float,
    noise: float,
    noise_cutoff: float,
    noise_decay: float,
    attack: float,
    seed: int,
    pitch_drop: float = 0.0,
) -> list[float]:
    frame_count = int(duration * SAMPLE_RATE)
    rng = random.Random(seed)
    samples: list[float] = []
    previous_noise = 0.0

    for i in range(frame_count):
        t = i / SAMPLE_RATE
        # A tiny downward pitch slip makes the knock feel struck, not synthesised.
        drift = 1.0 - pitch_drop * t
        value = 0.0
        for frequency, amplitude, decay, phase in modes:
            f = frequency * drift
            value += amplitude * math.sin(2.0 * math.pi * f * t + phase) * math.exp(-t / decay)

        white = rng.uniform(-1.0, 1.0)
        low_passed = noise_cutoff * white + (1.0 - noise_cutoff) * previous_noise
        previous_noise = low_passed
        value += noise * low_passed * math.exp(-t / noise_decay)
        samples.append(value)

    attack = max(1, int(attack * SAMPLE_RATE))
    for i in range(attack):
        samples[i] *= i / attack
    _fade(samples, 0.0, min(0.02, duration * 0.1))
    return _normalise(samples)


SAMPLES = {
    "wood-bang-1.wav": _synth(
        [
            (640.0, 0.62, 0.028, 0.0),
            (320.0, 0.20, 0.040, 0.2),
            (1180.0, 0.32, 0.018, 0.7),
            (2050.0, 0.12, 0.010, 1.3),
        ],
        duration=0.16,
        noise=0.35,
        noise_cutoff=0.45,
        noise_decay=0.005,
        attack=0.0007,
        seed=101,
    ),
    "wood-bang-2.wav": _synth(
        [
            (430.0, 0.62, 0.045, 0.0),
            (205.0, 0.42, 0.060, 0.3),
            (770.0, 0.32, 0.028, 0.8),
            (1350.0, 0.16, 0.016, 1.5),
        ],
        duration=0.22,
        noise=0.30,
        noise_cutoff=0.35,
        noise_decay=0.006,
        attack=0.0009,
        seed=202,
    ),
    "wood-bang-3.wav": _synth(
        [
            (270.0, 0.55, 0.060, 0.0),
            (410.0, 0.60, 0.050, 0.4),
            (690.0, 0.30, 0.030, 0.9),
            (1120.0, 0.14, 0.017, 1.6),
        ],
        duration=0.26,
        noise=0.25,
        noise_cutoff=0.25,
        noise_decay=0.006,
        attack=0.0010,
        seed=303,
        pitch_drop=0.08,
    ),
    "wood-bang-4.wav": _synth(
        [
            (820.0, 0.60, 0.020, 0.0),
            (500.0, 0.24, 0.028, 0.3),
            (1420.0, 0.38, 0.014, 0.7),
            (2350.0, 0.16, 0.008, 1.4),
        ],
        duration=0.13,
        noise=0.55,
        noise_cutoff=0.55,
        noise_decay=0.0035,
        attack=0.0005,
        seed=404,
    ),
    "wood-bang-5.wav": _synth(
        [
            (480.0, 0.64, 0.050, 0.0),
            (555.0, 0.35, 0.046, 0.6),
            (230.0, 0.28, 0.065, 0.2),
            (930.0, 0.28, 0.025, 1.0),
            (1600.0, 0.14, 0.014, 1.8),
        ],
        duration=0.24,
        noise=0.30,
        noise_cutoff=0.38,
        noise_decay=0.006,
        attack=0.0008,
        seed=505,
        pitch_drop=0.05,
    ),
}


def main() -> None:
    for name, samples in SAMPLES.items():
        path = OUTPUT_DIR / name
        _write_wave(path, samples)
        print(f"Wrote {path} ({len(samples) / SAMPLE_RATE:.2f}s)")


if __name__ == "__main__":
    main()
