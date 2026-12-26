#!/usr/bin/env python3
"""Synthesises the two audio cues used by Pugilistic Timer.

No third-party packages are required. The generated WAV files are checked in
for both platforms so normal Android and Xcode builds do not need Python:

  Android: app/src/main/res/raw/            (bell.wav, clapper.wav)
  iPhone:  ios/PugilisticTimer/Resources/Sounds/
           (bell.wav, clapper.wav, plus silence.wav used to keep the iOS
            AVAudioSession alive between cues in the background)

  bell.wav    - one metallic ring-bell strike (strikes are layered by the app)
  clapper.wav - one wooden clapper strike (two are played by the app)

Usage: python3 scripts/generate_sounds.py
"""

from __future__ import annotations

import math
import random
import struct
import wave
from pathlib import Path

SAMPLE_RATE = 44_100
PROJECT_ROOT = Path(__file__).resolve().parent.parent
OUTPUT_DIR = PROJECT_ROOT / "app" / "src" / "main" / "res" / "raw"
IOS_OUTPUT_DIR = PROJECT_ROOT / "ios" / "PugilisticTimer" / "Resources" / "Sounds"


def _fade(samples: list[float], fade_in_s: float, fade_out_s: float) -> None:
    """Applies short linear fades so the clips start and end without clicks."""
    fade_in = max(1, int(fade_in_s * SAMPLE_RATE))
    fade_out = max(1, int(fade_out_s * SAMPLE_RATE))
    for i in range(min(fade_in, len(samples))):
        samples[i] *= i / fade_in
    for i in range(min(fade_out, len(samples))):
        samples[-1 - i] *= i / fade_out


def _normalise(samples: list[float], peak: float = 0.9) -> list[float]:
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


def make_bell() -> list[float]:
    """A brass ring-bell strike built from slightly inharmonic partials.

    Two near-unison partials create the slow beating that makes a bell sound
    alive. Higher partials decay faster, like a real struck metal bell.
    """
    duration = 1.9
    frame_count = int(duration * SAMPLE_RATE)
    # (frequency Hz, amplitude, decay time constant s, phase offset rad)
    partials = [
        (880.0, 0.95, 0.75, 0.0),
        (884.0, 0.35, 0.65, 0.4),
        (1760.0, 0.45, 0.55, 0.9),
        (2428.8, 0.28, 0.40, 1.7),
        (2640.0, 0.20, 0.35, 0.2),
        (3700.0, 0.12, 0.22, 2.1),
        (4752.0, 0.08, 0.15, 0.6),
        (176.0, 0.10, 0.10, 0.0),  # low body thump underneath the strike
    ]
    rng = random.Random(1919)
    samples: list[float] = []
    previous_noise = 0.0

    for i in range(frame_count):
        t = i / SAMPLE_RATE
        value = 0.0
        for frequency, amplitude, decay, phase in partials:
            value += amplitude * math.sin(2.0 * math.pi * frequency * t + phase) * math.exp(-t / decay)

        # Short filtered-noise transient for the hammer/metal contact.
        if t < 0.05:
            white = rng.uniform(-1.0, 1.0)
            high_passed = white - 0.85 * previous_noise
            previous_noise = white
            value += 0.14 * high_passed * math.exp(-t / 0.006)

        samples.append(value)

    # 1.5 ms attack prevents a click at the start.
    attack = max(1, int(0.0015 * SAMPLE_RATE))
    for i in range(attack):
        samples[i] *= i / attack
    _fade(samples, 0.0, 0.12)
    return _normalise(samples, peak=0.88)


def _whip_slap(
    modes: list[tuple[float, float, float, float]],
    *,
    duration: float,
    noise: float,
    noise_decay: float,
    noise_highpass: float,
    attack: float,
    seed: int,
    detune: float,
) -> list[float]:
    frame_count = int(duration * SAMPLE_RATE)
    rng = random.Random(seed)
    samples: list[float] = []
    previous_noise = 0.0
    for i in range(frame_count):
        t = i / SAMPLE_RATE
        value = 0.0
        for frequency, amplitude, decay, phase in modes:
            f = frequency * detune
            value += amplitude * math.sin(2.0 * math.pi * f * t + phase) * math.exp(-t / decay)
        white = rng.uniform(-1.0, 1.0)
        high = white - noise_highpass * previous_noise
        previous_noise = white
        value += noise * high * math.exp(-t / noise_decay)
        samples.append(value)
    attack_frames = max(1, int(attack * SAMPLE_RATE))
    for i in range(min(attack_frames, frame_count)):
        samples[i] *= i / attack_frames
    return samples


def make_clapper() -> list[float]:
    """The selected warning cue: whip-crack-04, two sharp hardwood blocks.

    Matches artifacts/whip-crack-samples/whip-crack-04.wav so regeneration
    keeps the chosen two-strike warning sound.
    """
    modes = [
        (1050.0, 0.34, 0.018, 0.0),
        (1820.0, 0.48, 0.013, 0.5),
        (3050.0, 0.56, 0.009, 1.0),
        (4600.0, 0.44, 0.006, 1.6),
        (6100.0, 0.22, 0.004, 2.2),
    ]
    duration = 0.095
    first = _whip_slap(
        modes,
        duration=duration,
        noise=1.0,
        noise_decay=0.0021,
        noise_highpass=0.95,
        attack=0.00028,
        seed=1404,
        detune=1.0,
    )
    second = _whip_slap(
        modes,
        duration=duration,
        noise=0.9,
        noise_decay=0.0021,
        noise_highpass=0.95,
        attack=0.00028,
        seed=2404,
        detune=1.03,
    )
    frame_count = int(duration * SAMPLE_RATE)
    mix = [0.0] * frame_count
    for i, value in enumerate(first[:frame_count]):
        mix[i] += value
    offset = max(1, int(0.0009 * SAMPLE_RATE))
    for i, value in enumerate(second[: max(0, frame_count - offset)]):
        mix[offset + i] += value * 0.45
    _fade(mix, 0.0, min(0.015, duration * 0.12))
    return _normalise(mix, peak=0.9)

def main() -> None:
    bell = make_bell()
    clapper = make_clapper()
    silence = [0.0] * SAMPLE_RATE  # one second of PCM silence for the iOS audio keeper

    for output_dir in (OUTPUT_DIR, IOS_OUTPUT_DIR):
        _write_wave(output_dir / "bell.wav", bell)
        _write_wave(output_dir / "clapper.wav", clapper)
        print(f"Wrote {output_dir / 'bell.wav'} ({len(bell) / SAMPLE_RATE:.2f}s)")
        print(f"Wrote {output_dir / 'clapper.wav'} ({len(clapper) / SAMPLE_RATE:.2f}s)")
    _write_wave(IOS_OUTPUT_DIR / "silence.wav", silence)
    print(f"Wrote {IOS_OUTPUT_DIR / 'silence.wav'} ({len(silence) / SAMPLE_RATE:.2f}s)")


if __name__ == "__main__":
    main()
